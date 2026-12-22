package com.foodbridgebackend.repository;

import com.foodbridgebackend.model.Donation;
import com.foodbridgebackend.model.DonationStatus;
import java.util.List;
import java.util.Optional;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface DonationRepository extends MongoRepository<Donation, ObjectId> {

    Optional<Donation> findByTitleIgnoreCaseAndDonorId(String title, ObjectId donorId);

    List<Donation> findByDonorId(ObjectId donorId);

    List<Donation> findAllByStatus(DonationStatus status);
}