package model;

import java.sql.Timestamp;

/**
 * Model class representing a chat Message.
 */
public class Message {

    private final int       id;
    private final String    sender;
    private final String    receiver;
    private final String    content;
    private final Timestamp sentAt;

    public Message(String sender, String receiver, String content) {
        this(0, sender, receiver, content, null);
    }

    public Message(int id, String sender, String receiver,
                   String content, Timestamp sentAt) {
        this.id       = id;
        this.sender   = sender;
        this.receiver = receiver;
        this.content  = content;
        this.sentAt   = sentAt;
    }

    public int       getId()       { return id; }
    public String    getSender()   { return sender; }
    public String    getReceiver() { return receiver; }
    public String    getContent()  { return content; }
    public Timestamp getSentAt()   { return sentAt; }

    @Override
    public String toString() {
        return "[" + sentAt + "] " + sender + " -> " + receiver + ": " + content;
    }
}
