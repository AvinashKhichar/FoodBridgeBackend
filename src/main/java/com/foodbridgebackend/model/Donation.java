package com.foodbridgebackend.model;

import java.time.Instant;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "donations")
@CompoundIndex(name = "donor_title_idx", def = "{'donorId': 1, 'title': 1}")
public class Donation {

    @Id
    private ObjectId id;
    private String title;
    private String description;
    private double quantity;
    private double latitude;
    private double longitude;
    private ObjectId donorId;
    private String contactDetails;
    private DonationStatus status;
    private Instant createdAt;
    private Instant expiresAt;

    public Donation() {
        this.id = ObjectId.get();
        this.status = DonationStatus.AVAILABLE;
        this.createdAt = Instant.now();
    }

    public Donation(
            ObjectId id,
            String title,
            String description,
            double quantity,
            double latitude,
            double longitude,
            ObjectId donorId,
            String contactDetails,
            DonationStatus status,
            Instant createdAt,
            Instant expiresAt
    ) {
        this.id = id != null ? id : ObjectId.get();
        this.title = title;
        this.description = description;
        this.quantity = quantity;
        this.latitude = latitude;
        this.longitude = longitude;
        this.donorId = donorId;
        this.contactDetails = contactDetails;
        this.status = status != null ? status : DonationStatus.AVAILABLE;
        this.createdAt = createdAt != null ? createdAt : Instant.now();
        this.expiresAt = expiresAt;
    }

    public ObjectId getId() { return id; }
    public void setId(ObjectId id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public double getQuantity() { return quantity; }
    public void setQuantity(double quantity) { this.quantity = quantity; }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }

    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }

    public ObjectId getDonorId() { return donorId; }
    public void setDonorId(ObjectId donorId) { this.donorId = donorId; }

    public String getContactDetails() { return contactDetails; }
    public void setContactDetails(String contactDetails) { this.contactDetails = contactDetails; }

    public DonationStatus getStatus() { return status; }
    public void setStatus(DonationStatus status) { this.status = status; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }
}