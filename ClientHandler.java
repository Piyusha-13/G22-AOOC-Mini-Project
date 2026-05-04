package server;

import database.DatabaseManager;
import model.Message;
import util.ChatLogger;

import java.io.*;
import java.net.Socket;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * Handles one connected client on its own thread.
 * OOP concepts : Inheritance (extends Thread), Encapsulation, Exception Handling
 */
public class ClientHandler extends Thread {

    private final Map<String, ClientHandler> onlineClients;
    private final Socket         socket;
    private       BufferedReader in;
    private       PrintWriter    out;
    private       String         username;
    private       DatabaseManager db;
    private final ChatLogger      logger;

    public ClientHandler(Socket socket, Map<String, ClientHandler> onlineClients)
            throws IOException, SQLException {
        this.socket        = socket;
        this.onlineClients = onlineClients;
        this.in  = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        this.out = new PrintWriter(new BufferedWriter(
                       new OutputStreamWriter(socket.getOutputStream())), true);
        this.db     = DatabaseManager.getInstance();
        this.logger = new ChatLogger();
        setDaemon(true);
    }

    @Override
    public void run() {
        System.out.println("[Server] New connection: " + socket.getInetAddress());
        try {
            String line;
            while ((line = in.readLine()) != null) {
                handleCommand(line.trim());
            }
        } catch (IOException e) {
            System.out.println("[Server] Client disconnected: " +
                               (username != null ? username : socket.getInetAddress()));
        } finally {
            cleanup();
        }
    }

    // Traditional switch-case (compatible with Java 8+)
    private void handleCommand(String line) {
        String[] parts = line.split(":", 3);
        String   cmd   = parts[0].toUpperCase();

        switch (cmd) {
            case "REGISTER":
                handleRegister(parts);
                break;
            case "LOGIN":
                handleLogin(parts);
                break;
            case "MSG":
                handleMessage(parts);
                break;
            case "HISTORY":
                handleHistory(parts);
                break;
            case "USERS":
                handleUsers();
                break;
            default:
                send("ERROR:Unknown command: " + cmd);
                break;
        }
    }

    private void handleRegister(String[] parts) {
        if (parts.length < 3) { send("REGISTER_FAIL:Invalid format"); return; }
        String uname = parts[1].trim();
        String pass  = parts[2].trim();
        if (uname.isEmpty() || pass.isEmpty()) {
            send("REGISTER_FAIL:Fields cannot be empty"); return;
        }
        if (db.registerUser(uname, pass)) {
            send("REGISTER_SUCCESS");
        } else {
            send("REGISTER_FAIL:Username '" + uname + "' is already taken");
        }
    }

    private void handleLogin(String[] parts) {
        if (parts.length < 3) { send("LOGIN_FAIL:Invalid format"); return; }
        String uname = parts[1].trim();
        String pass  = parts[2].trim();
        if (onlineClients.containsKey(uname)) {
            send("LOGIN_FAIL:User already logged in"); return;
        }
        model.User user = db.loginUser(uname, pass);
        if (user != null) {
            this.username = uname;
            onlineClients.put(uname, this);
            send("LOGIN_SUCCESS:" + uname);
            System.out.println("[Server] Logged in: " + uname + " (online=" + onlineClients.size() + ")");
            broadcastUserList();
        } else {
            send("LOGIN_FAIL:Invalid username or password");
        }
    }

    private void handleMessage(String[] parts) {
        if (username == null) { send("ERROR:Not logged in"); return; }
        if (parts.length < 3) { send("ERROR:Invalid MSG format"); return; }
        String receiver = parts[1].trim();
        String content  = parts[2];
        if (content.isEmpty()) return;

        db.saveMessage(username, receiver, content);
        logger.logMessage(username, receiver, content);

        ClientHandler recipientHandler = onlineClients.get(receiver);
        if (recipientHandler != null) {
            recipientHandler.send("MSG:" + username + ":" + content);
        }
        send("MSG_SENT:" + receiver + ":" + content);
        System.out.println("[Server] MSG " + username + " -> " + receiver + ": " + content);
    }

    private void handleHistory(String[] parts) {
        if (username == null) { send("ERROR:Not logged in"); return; }
        if (parts.length < 2) { send("ERROR:Invalid HISTORY format"); return; }
        String otherUser = parts[1].trim();
        List<Message> history = db.getChatHistory(username, otherUser);
        for (Message m : history) {
            send("HISTORY_LINE:" + m.getSender() + ":" + m.getContent() + ":" + m.getSentAt());
        }
        send("HISTORY_END");
        System.out.println("[Server] Sent " + history.size() + " history msgs to " + username);
    }

    private void handleUsers() {
        List<String> users = db.getAllUsers();
        send("USERS:" + String.join(",", users));
    }

    private void broadcastUserList() {
        List<String> users  = db.getAllUsers();
        String       packet = "USERS:" + String.join(",", users);
        synchronized (onlineClients) {
            for (ClientHandler ch : onlineClients.values()) ch.send(packet);
        }
    }

    public void send(String message) {
        if (out != null) out.println(message);
    }

    private void cleanup() {
        if (username != null) {
            onlineClients.remove(username);
            System.out.println("[Server] Removed: " + username);
            broadcastUserList();
        }
        try { if (!socket.isClosed()) socket.close(); }
        catch (IOException e) { /* ignore */ }
    }
}
