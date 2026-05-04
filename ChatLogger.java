package util;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Handles File I/O — writes and reads local chat log files.
 * Each chat pair gets its own log: chat_logs/alice_bob.txt
 */
public class ChatLogger {

    private static final String LOG_DIR = "chat_logs" + File.separator;
    private static final DateTimeFormatter TIMESTAMP_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public ChatLogger() {
        File dir = new File(LOG_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
            System.out.println("[Logger] Created log directory: " + LOG_DIR);
        }
    }

    public void logMessage(String sender, String receiver, String message) {
        String filename  = LOG_DIR + buildFilename(sender, receiver);
        String timestamp = LocalDateTime.now().format(TIMESTAMP_FMT);
        String entry     = String.format("[%s] %s -> %s: %s%n", timestamp, sender, receiver, message);

        try (FileWriter fw = new FileWriter(filename, true);
             BufferedWriter bw = new BufferedWriter(fw);
             PrintWriter pw = new PrintWriter(bw)) {
            pw.print(entry);
        } catch (IOException e) {
            System.err.println("[Logger] Failed to write log: " + e.getMessage());
        }
    }

    public String readLog(String user1, String user2) {
        Path path = Paths.get(LOG_DIR + buildFilename(user1, user2));
        if (!Files.exists(path)) return "";
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = Files.newBufferedReader(path)) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append(System.lineSeparator());
            }
        } catch (IOException e) {
            System.err.println("[Logger] Failed to read log: " + e.getMessage());
        }
        return sb.toString();
    }

    private String buildFilename(String a, String b) {
        return (a.compareTo(b) <= 0 ? a + "_" + b : b + "_" + a) + ".txt";
    }
}
