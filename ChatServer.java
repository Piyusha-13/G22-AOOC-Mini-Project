package server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.sql.SQLException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * ChatServer - entry point for the server process.
 * Run this FIRST before starting any clients.
 * OOP concepts : Encapsulation, Multithreading, Exception Handling
 */
public class ChatServer {

    private static final int PORT = 12345;

    private static final Map<String, ClientHandler> onlineClients =
            Collections.synchronizedMap(new HashMap<>());

    public static void main(String[] args) {
        System.out.println("==================================");
        System.out.println("     ChatApp Server v1.0          ");
        System.out.println("==================================");
        System.out.println("[Server] Starting on port " + PORT + " ...");

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("[Server] Ready. Waiting for clients...\n");
            while (true) {
                Socket clientSocket = serverSocket.accept();
                try {
                    ClientHandler handler = new ClientHandler(clientSocket, onlineClients);
                    handler.start();
                } catch (IOException | SQLException e) {
                    System.err.println("[Server] Could not create handler: " + e.getMessage());
                    try { clientSocket.close(); } catch (IOException ignored) {}
                }
            }
        } catch (IOException e) {
            System.err.println("[Server] Fatal error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
