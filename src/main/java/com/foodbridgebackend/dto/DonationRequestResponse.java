package com.foodbridgebackend.dto;

import com.foodbridgebackend.model.CreateRequest;
import com.foodbridgebackend.model.RequestStatus;
import java.time.Instant;

public record DonationRequestResponse(
        String id,
        String donationId,
        String requesterId,
        String createdBy,
        String contactDetails,
        String reason,
        RequestStatus status,
        Instant createdAt
) {
    public static DonationRequestResponse from(CreateRequest r) {
        return new DonationRequestResponse(
                r.getId().toHexString(),
                r.getDonationId().toHexString(),
                r.getRequesterId() != null ? r.getRequesterId().toHexString() : null,
                r.getCreatedBy(),
                r.getContactDetails(),
                r.getReason(),
                r.getStatus(),
                r.getCreatedAt()
        );
    }
}