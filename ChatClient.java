package client;

import java.awt.image.BufferedImage;
import java.io.*;
import java.net.Socket;
import java.util.Base64;
import javax.imageio.ImageIO;

/**
 * Manages the TCP connection from the client side.
 * Runs a background thread to receive server messages without blocking the GUI.
 * OOP concepts : Encapsulation, Interface usage, Multithreading
 *
 * Image protocol (same text socket, no extra connection):
 *   Client → Server:  IMG:<receiver>:<filename>:<base64data>
 *   Server → Client:  IMG:<sender>:<filename>:<base64data>
 *   Server → Client:  IMG_SENT:<receiver>:<filename>:<base64data>
 */
public class ChatClient {

    public static final String SERVER_HOST = "localhost";
    public static final int    SERVER_PORT = 12345;

    private Socket           socket;
    private PrintWriter      out;
    private BufferedReader   in;
    private volatile boolean connected = false;
    private volatile MessageListener listener;
    private String           username;

    public ChatClient() {}

    public boolean connect() {
        try {
            socket    = new Socket(SERVER_HOST, SERVER_PORT);
            out       = new PrintWriter(new BufferedWriter(
                            new OutputStreamWriter(socket.getOutputStream())), true);
            in        = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            connected = true;

            Thread t = new Thread(this::receiveLoop, "ClientReceiver");
            t.setDaemon(true);
            t.start();

            System.out.println("[Client] Connected to " + SERVER_HOST + ":" + SERVER_PORT);
            return true;
        } catch (IOException e) {
            System.err.println("[Client] Connection failed: " + e.getMessage());
            if (listener != null) listener.onConnectionError("Cannot connect to server: " + e.getMessage());
            return false;
        }
    }

    public void setListener(MessageListener listener) {
        this.listener = listener;
    }

    private void receiveLoop() {
        try {
            String line;
            while (connected && (line = in.readLine()) != null) {
                parseLine(line);
            }
        } catch (IOException e) {
            if (connected && listener != null) {
                listener.onConnectionError("Connection to server lost.");
            }
        }
    }

    private void parseLine(String line) {
        if (listener == null) return;

        if (line.startsWith("LOGIN_SUCCESS:")) {
            username = line.substring("LOGIN_SUCCESS:".length());
            listener.onLoginSuccess(username);

        } else if (line.startsWith("LOGIN_FAIL:")) {
            listener.onLoginFail(line.substring("LOGIN_FAIL:".length()));

        } else if (line.equals("REGISTER_SUCCESS")) {
            listener.onRegisterSuccess();

        } else if (line.startsWith("REGISTER_FAIL:")) {
            listener.onRegisterFail(line.substring("REGISTER_FAIL:".length()));

        } else if (line.startsWith("MSG:")) {
            String[] p = line.split(":", 3);
            if (p.length == 3) listener.onMessageReceived(p[1], p[2], "");

        } else if (line.startsWith("MSG_SENT:")) {
            String[] p = line.split(":", 3);
            if (p.length == 3) listener.onMessageSent(p[1], p[2]);

        } else if (line.startsWith("USERS:")) {
            String csv = line.substring("USERS:".length());
            String[] users = csv.isEmpty() ? new String[0] : csv.split(",");
            listener.onUsersUpdated(users);

        } else if (line.startsWith("HISTORY_LINE:")) {
            String rest = line.substring("HISTORY_LINE:".length());
            String[] p  = rest.split(":", 3);
            if (p.length == 3) listener.onHistoryLine(p[0], p[1], p[2]);

        } else if (line.equals("HISTORY_END")) {
            listener.onHistoryEnd();

        } else if (line.startsWith("IMG:") || line.startsWith("IMG_SENT:")) {
            // IMG:<sender>:<filename>:<base64>   (incoming from another user)
            // IMG_SENT:<receiver>:<filename>:<base64>  (echo back to sender)
            boolean isSent = line.startsWith("IMG_SENT:");
            String  payload = line.substring(isSent ? "IMG_SENT:".length() : "IMG:".length());

            // Split into exactly 3 parts: peer, filename, base64data
            String[] p = payload.split(":", 3);
            if (p.length == 3) {
                String peer     = p[0];
                String fileName = p[1];
                String b64      = p[2];
                BufferedImage img = decodeBase64Image(b64);
                if (img != null) {
                    if (isSent) {
                        // Confirm our own sent image (show in chat as "You")
                        listener.onImageReceived("You", img, fileName);
                    } else {
                        listener.onImageReceived(peer, img, fileName);
                    }
                } else {
                    System.err.println("[Client] Failed to decode received image: " + fileName);
                }
            }
        }
    }

    // ── Public API ───────────────────────────────────────────────────────────

    public void register(String username, String password) { send("REGISTER:" + username + ":" + password); }
    public void login(String username, String password)    { send("LOGIN:" + username + ":" + password); }
    public void sendMessage(String receiver, String msg)   { send("MSG:" + receiver + ":" + msg); }
    public void requestHistory(String otherUser)           { send("HISTORY:" + otherUser); }
    public void requestUsers()                             { send("USERS"); }

    /**
     * Encodes the image file as Base64 and sends it over the existing text socket.
     * Protocol line: IMG:<receiver>:<filename>:<base64data>
     *
     * @param receiver  username of the recipient
     * @param imageFile the image file chosen by the user
     */
    public void sendImage(String receiver, File imageFile) {
        if (!connected || out == null) return;

        try {
            // Read raw bytes (preserves original format — JPG, PNG, etc.)
            byte[] bytes = readFileBytes(imageFile);
            String b64   = Base64.getEncoder().encodeToString(bytes);

            // Sanitise the filename so it cannot break the colon-delimited protocol
            String safeName = imageFile.getName().replace(":", "_");

            send("IMG:" + receiver + ":" + safeName + ":" + b64);
            System.out.println("[Client] Image sent to " + receiver
                    + " (" + bytes.length + " bytes, " + b64.length() + " base64 chars)");
        } catch (IOException e) {
            System.err.println("[Client] Failed to send image: " + e.getMessage());
            if (listener != null)
                listener.onConnectionError("Failed to send image: " + e.getMessage());
        }
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private void send(String line) {
        if (out != null && connected) out.println(line);
    }

    private static byte[] readFileBytes(File f) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream((int) f.length());
        try (FileInputStream fis = new FileInputStream(f)) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = fis.read(buf)) != -1) bos.write(buf, 0, n);
        }
        return bos.toByteArray();
    }

    /**
     * Decodes a Base64 string back into a BufferedImage.
     * Returns null if decoding fails (corrupted data, unsupported format, etc.).
     */
    private static BufferedImage decodeBase64Image(String b64) {
        try {
            byte[] bytes = Base64.getDecoder().decode(b64);
            return ImageIO.read(new ByteArrayInputStream(bytes));
        } catch (Exception e) {
            System.err.println("[Client] Image decode error: " + e.getMessage());
            return null;
        }
    }

    public void disconnect() {
        connected = false;
        try { if (socket != null && !socket.isClosed()) socket.close(); }
        catch (IOException e) { System.err.println("[Client] Disconnect error: " + e.getMessage()); }
    }

    public String  getUsername() { return username; }
    public boolean isConnected() { return connected; }
}