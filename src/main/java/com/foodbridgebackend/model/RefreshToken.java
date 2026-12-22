package com.foodbridgebackend.model;

import java.time.Instant;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "refresh_tokens")
public class RefreshToken {

    @Id
    private ObjectId id;
    private ObjectId userId;
    @Indexed(expireAfter = "0s")
    private Instant expiresAt;
    private String hashedToken;
    private Instant createdAt;

    public RefreshToken() {
        this.id = ObjectId.get();
        this.createdAt = Instant.now();
    }

    public RefreshToken(ObjectId id, ObjectId userId, Instant expiresAt, String hashedToken, Instant createdAt) {
        this.id = id != null ? id : ObjectId.get();
        this.userId = userId;
        this.expiresAt = expiresAt;
        this.hashedToken = hashedToken;
        this.createdAt = createdAt != null ? createdAt : Instant.now();
    }

    public ObjectId getId() { return id; }
    public void setId(ObjectId id) { this.id = id; }

    public ObjectId getUserId() { return userId; }
    public void setUserId(ObjectId userId) { this.userId = userId; }

    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }

    public String getHashedToken() { return hashedToken; }
    public void setHashedToken(String hashedToken) { this.hashedToken = hashedToken; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}