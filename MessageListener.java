package client;

import java.awt.image.BufferedImage;

/**
 * Interface that any GUI class must implement to receive
 * asynchronous events from the ChatClient network layer.
 * OOP concept : Interface
 */
public interface MessageListener {
    void onLoginSuccess(String username);
    void onLoginFail(String reason);
    void onRegisterSuccess();
    void onRegisterFail(String reason);
    void onMessageReceived(String sender, String content, String time);
    void onMessageSent(String receiver, String content);
    void onUsersUpdated(String[] users);
    void onHistoryLine(String sender, String content, String time);
    void onHistoryEnd();
    void onConnectionError(String errorMsg);

    /**
     * Called when an image is received from another user.
     *
     * @param sender   username of the sender
     * @param image    decoded image ready to display
     * @param fileName original filename (e.g. "photo.jpg")
     */
    void onImageReceived(String sender, BufferedImage image, String fileName);
}