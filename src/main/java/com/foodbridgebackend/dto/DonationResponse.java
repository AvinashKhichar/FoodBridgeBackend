package com.foodbridgebackend.dto;

import com.foodbridgebackend.model.Donation;
import com.foodbridgebackend.model.DonationStatus;
import java.time.Instant;

public record DonationResponse(
        String id,
        String title,
        String description,
        double quantity,
        double latitude,
        double longitude,
        String donorId,
        String contactDetails,
        DonationStatus status,
        Instant createdAt,
        Instant expiresAt
) {
    public static DonationResponse from(Donation d) {
        return new DonationResponse(
                d.getId().toHexString(),
                d.getTitle(),
                d.getDescription(),
                d.getQuantity(),
                d.getLatitude(),
                d.getLongitude(),
                d.getDonorId().toHexString(),
                d.getContactDetails(),
                d.getStatus(),
                d.getCreatedAt(),
                d.getExpiresAt()
        );
    }
}