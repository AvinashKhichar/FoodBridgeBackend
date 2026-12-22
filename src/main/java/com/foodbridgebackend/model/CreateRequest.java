package com.foodbridgebackend.model;

import java.time.Instant;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "requests")
public class CreateRequest {

    @Id
    private ObjectId id;
    private ObjectId requesterId;
    private String createdBy;
    private String contactDetails;
    private String reason;
    private ObjectId donationId;
    private RequestStatus status;
    private Instant createdAt;

    public CreateRequest() {
        this.id = ObjectId.get();
        this.status = RequestStatus.PENDING;
        this.createdAt = Instant.now();
    }

    public CreateRequest(
            ObjectId id,
            ObjectId requesterId,
            String createdBy,
            String contactDetails,
            String reason,
            ObjectId donationId,
            RequestStatus status,
            Instant createdAt
    ) {
        this.id = id != null ? id : ObjectId.get();
        this.requesterId = requesterId;
        this.createdBy = createdBy;
        this.contactDetails = contactDetails;
        this.reason = reason;
        this.donationId = donationId;
        this.status = status != null ? status : RequestStatus.PENDING;
        this.createdAt = createdAt != null ? createdAt : Instant.now();
    }

    public ObjectId getId() { return id; }
    public void setId(ObjectId id) { this.id = id; }

    public ObjectId getRequesterId() { return requesterId; }
    public void setRequesterId(ObjectId requesterId) { this.requesterId = requesterId; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public String getContactDetails() { return contactDetails; }
    public void setContactDetails(String contactDetails) { this.contactDetails = contactDetails; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public ObjectId getDonationId() { return donationId; }
    public void setDonationId(ObjectId donationId) { this.donationId = donationId; }

    public RequestStatus getStatus() { return status; }
    public void setStatus(RequestStatus status) { this.status = status; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}