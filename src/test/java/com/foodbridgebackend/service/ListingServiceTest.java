package com.foodbridgebackend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.foodbridgebackend.model.CreateRequest;
import com.foodbridgebackend.model.Donation;
import com.foodbridgebackend.model.DonationStatus;
import com.foodbridgebackend.model.RequestStatus;
import com.foodbridgebackend.model.User;
import com.foodbridgebackend.repository.DonationRepository;
import com.foodbridgebackend.repository.DonationRequestRepository;
import com.foodbridgebackend.repository.UserRepository;
import java.util.List;
import java.util.Optional;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class ListingServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private DonationRepository donationRepository;
    @Mock private DonationRequestRepository requestRepository;
    @Mock private MongoTemplate mongoTemplate;

    private ListingService listingService;

    @BeforeEach
    void setUp() {
        listingService = new ListingService(
                userRepository,
                donationRepository,
                requestRepository,
                mongoTemplate
        );
    }

    @Test
    void createDonation_succeedsForExistingDonor() {
        ObjectId donorId = new ObjectId();
        User donor = new User(donorId, "Donor", "donor1", "donor@example.com", "hashed");
        when(userRepository.findById(donorId)).thenReturn(Optional.of(donor));
        when(donationRepository.findByTitleIgnoreCaseAndDonorId("Meals", donorId)).thenReturn(Optional.empty());
        when(donationRepository.findByDonorId(donorId)).thenReturn(List.of());
        when(donationRepository.save(any(Donation.class))).thenAnswer(inv -> inv.getArgument(0));

        Donation created = listingService.createDonation(
                "Meals", "Fresh boxes", 10.0, 18.52, 73.85, donorId.toHexString(), "9999999999"
        );

        assertEquals(DonationStatus.AVAILABLE, created.getStatus());
        assertEquals(10.0, created.getQuantity());
        assertEquals(donorId, created.getDonorId());
    }

    @Test
    void acceptRequest_rejectsWhenAlreadyClaimedAtomically() {
        ObjectId donorId = new ObjectId();
        ObjectId requesterId = new ObjectId();
        ObjectId donationId = new ObjectId();
        ObjectId requestId = new ObjectId();

        Donation donation = new Donation();
        donation.setId(donationId);
        donation.setDonorId(donorId);
        donation.setStatus(DonationStatus.AVAILABLE);

        CreateRequest req = new CreateRequest();
        req.setId(requestId);
        req.setDonationId(donationId);
        req.setRequesterId(requesterId);
        req.setStatus(RequestStatus.PENDING);

        when(requestRepository.findById(requestId)).thenReturn(Optional.of(req));
        when(donationRepository.findById(donationId)).thenReturn(Optional.of(donation));
        when(mongoTemplate.findAndModify(
                any(Query.class),
                any(Update.class),
                any(FindAndModifyOptions.class),
                eq(Donation.class)
        )).thenReturn(null);

        assertThrows(
                ResponseStatusException.class,
                () -> listingService.acceptRequest(requestId.toHexString(), donorId.toHexString())
        );
    }
}