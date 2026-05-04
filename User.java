package model;

import java.sql.Timestamp;

/**
 * Model class representing a registered User.
 * Demonstrates OOP – Encapsulation with private fields and public getters.
 */
public class User {

    private final int       id;
    private final String    username;
    private final String    password;
    private final Timestamp createdAt;

    public User(String username, String password) {
        this(0, username, password, null);
    }

    public User(int id, String username, String password, Timestamp createdAt) {
        this.id        = id;
        this.username  = username;
        this.password  = password;
        this.createdAt = createdAt;
    }

    public int       getId()        { return id; }
    public String    getUsername()  { return username; }
    public String    getPassword()  { return password; }
    public Timestamp getCreatedAt() { return createdAt; }

    @Override
    public String toString() {
        return "User{id=" + id + ", username='" + username + "'}";
    }
}
