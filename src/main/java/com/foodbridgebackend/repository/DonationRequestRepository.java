package com.foodbridgebackend.repository;

import com.foodbridgebackend.model.CreateRequest;
import com.foodbridgebackend.model.RequestStatus;
import java.util.List;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface DonationRequestRepository extends MongoRepository<CreateRequest, ObjectId> {

    List<CreateRequest> findByDonationId(ObjectId donationId);

    List<CreateRequest> findByDonationIdAndStatus(ObjectId donationId, RequestStatus status);
}