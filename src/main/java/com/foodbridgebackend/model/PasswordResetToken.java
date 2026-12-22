package com.foodbridgebackend.model;

import java.time.Instant;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "password_reset_tokens")
public class PasswordResetToken {

    @Id
    private ObjectId id;
    private ObjectId userId;
    private String hashedToken;
    private Instant expiresAt;
    private boolean used;

    public PasswordResetToken() {
        this.id = ObjectId.get();
    }

    public PasswordResetToken(ObjectId id, ObjectId userId, String hashedToken, Instant expiresAt, boolean used) {
        this.id = id != null ? id : ObjectId.get();
        this.userId = userId;
        this.hashedToken = hashedToken;
        this.expiresAt = expiresAt;
        this.used = used;
    }

    public ObjectId getId() { return id; }
    public void setId(ObjectId id) { this.id = id; }

    public ObjectId getUserId() { return userId; }
    public void setUserId(ObjectId userId) { this.userId = userId; }

    public String getHashedToken() { return hashedToken; }
    public void setHashedToken(String hashedToken) { this.hashedToken = hashedToken; }

    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }

    public boolean isUsed() { return used; }
    public void setUsed(boolean used) { this.used = used; }
}