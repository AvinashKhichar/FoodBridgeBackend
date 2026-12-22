package com.foodbridgebackend.model;

import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "users")
public class User {

    @Id
    private ObjectId id;
    private String name;
    @Indexed(unique = true)
    private String username;
    @Indexed(unique = true)
    private String email;
    private String hashedPassword;

    public User() {
        this.id = ObjectId.get();
    }

    public User(ObjectId id, String name, String username, String email, String hashedPassword) {
        this.id = id != null ? id : ObjectId.get();
        this.name = name;
        this.username = username;
        this.email = email;
        this.hashedPassword = hashedPassword;
    }

    public ObjectId getId() { return id; }
    public void setId(ObjectId id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getHashedPassword() { return hashedPassword; }
    public void setHashedPassword(String hashedPassword) { this.hashedPassword = hashedPassword; }
}