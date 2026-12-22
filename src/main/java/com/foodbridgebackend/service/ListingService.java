package com.foodbridgebackend.service;

import com.foodbridgebackend.model.CreateRequest;
import com.foodbridgebackend.model.Donation;
import com.foodbridgebackend.model.DonationStatus;
import com.foodbridgebackend.model.RequestStatus;
import com.foodbridgebackend.repository.DonationRepository;
import com.foodbridgebackend.repository.DonationRequestRepository;
import com.foodbridgebackend.repository.UserRepository;
import java.util.List;
import java.util.NoSuchElementException;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ListingService {

    private static final double LAT_THRESHOLD = 0.02;
    private static final double LON_THRESHOLD = 0.02;
    private static final double EARTH_RADIUS_KM = 6371.0;

    private final UserRepository userRepository;
    private final DonationRepository donationRepository;
    private final DonationRequestRepository requestRepository;
    private final MongoTemplate mongoTemplate;

    public ListingService(
            UserRepository userRepository,
            DonationRepository donationRepository,
            DonationRequestRepository requestRepository,
            MongoTemplate mongoTemplate
    ) {
        this.userRepository = userRepository;
        this.donationRepository = donationRepository;
        this.requestRepository = requestRepository;
        this.mongoTemplate = mongoTemplate;
    }

    public Donation createDonation(
            String title,
            String description,
            double quantity,
            double latitude,
            double longitude,
            String donorIdStr,
            String contactDetails
    ) {
        ObjectId donorObjectId = parseObjectId(donorIdStr, "donorId");
        userRepository.findById(donorObjectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Donor user not found"));

        String trimmedTitle = title.trim();
        checkDuplicateDonation(trimmedTitle, quantity, latitude, longitude, donorObjectId);

        Donation donation = new Donation();
        donation.setTitle(trimmedTitle);
        donation.setDescription(description.trim());
        donation.setQuantity(quantity);
        donation.setLatitude(latitude);
        donation.setLongitude(longitude);
        donation.setDonorId(donorObjectId);
        donation.setContactDetails(contactDetails.trim());
        donation.setStatus(DonationStatus.AVAILABLE);

        return donationRepository.save(donation);
    }

    public Donation updateDonation(
            String donationIdStr,
            String requesterUserIdStr,
            String title,
            String description,
            Double quantity,
            Double latitude,
            Double longitude,
            String contactDetails
    ) {
        ObjectId donationId = parseObjectId(donationIdStr, "donationId");
        ObjectId requesterId = parseObjectId(requesterUserIdStr, "userId");

        Donation existing = donationRepository.findById(donationId)
                .orElseThrow(() -> new NoSuchElementException("Donation not found"));

        if (!existing.getDonorId().equals(requesterId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the donor can update this listing");
        }
        if (existing.getStatus() == DonationStatus.PICKED_UP || existing.getStatus() == DonationStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cannot modify a completed or cancelled donation");
        }

        if (title != null && !title.isBlank()) {
            existing.setTitle(title.trim());
        }
        if (description != null && !description.isBlank()) {
            existing.setDescription(description.trim());
        }
        if (quantity != null && quantity > 0) {
            existing.setQuantity(quantity);
        }
        if (latitude != null) {
            existing.setLatitude(latitude);
        }
        if (longitude != null) {
            existing.setLongitude(longitude);
        }
        if (contactDetails != null && !contactDetails.isBlank()) {
            existing.setContactDetails(contactDetails.trim());
        }

        return donationRepository.save(existing);
    }

    public boolean deleteDonation(String donationIdStr, String requesterUserIdStr) {
        ObjectId donationId = parseObjectId(donationIdStr, "donationId");
        ObjectId requesterId = parseObjectId(requesterUserIdStr, "userId");

        Donation existing = donationRepository.findById(donationId)
                .orElseThrow(() -> new NoSuchElementException("Donation not found"));

        if (!existing.getDonorId().equals(requesterId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the donor can remove this listing");
        }
        if (existing.getStatus() == DonationStatus.CANCELLED) {
            return false;
        }

        existing.setStatus(DonationStatus.CANCELLED);
        donationRepository.save(existing);

        List<CreateRequest> pending = requestRepository.findByDonationIdAndStatus(donationId, RequestStatus.PENDING);
        for (CreateRequest req : pending) {
            req.setStatus(RequestStatus.REJECTED);
        }
        if (!pending.isEmpty()) {
            requestRepository.saveAll(pending);
        }
        return true;
    }

    public CreateRequest createRequest(
            String donationIdStr,
            String requesterUserIdStr,
            String name,
            String contact,
            String reason
    ) {
        ObjectId donationId = parseObjectId(donationIdStr, "donationId");
        ObjectId requesterId = parseObjectId(requesterUserIdStr, "userId");

        Donation donation = donationRepository.findById(donationId)
                .orElseThrow(() -> new NoSuchElementException("Donation not found"));

        if (donation.getStatus() != DonationStatus.AVAILABLE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Donation is not currently available");
        }

        CreateRequest request = new CreateRequest();
        request.setDonationId(donation.getId());
        request.setRequesterId(requesterId);
        request.setCreatedBy(name.trim());
        request.setContactDetails(contact.trim());
        request.setReason(reason.trim());
        request.setStatus(RequestStatus.PENDING);

        return requestRepository.save(request);
    }

    public CreateRequest acceptRequest(String requestIdStr, String donorUserIdStr) {
        ObjectId requestId = parseObjectId(requestIdStr, "requestId");
        ObjectId donorId = parseObjectId(donorUserIdStr, "userId");

        CreateRequest targetRequest = requestRepository.findById(requestId)
                .orElseThrow(() -> new NoSuchElementException("Request not found"));

        Donation donation = donationRepository.findById(targetRequest.getDonationId())
                .orElseThrow(() -> new NoSuchElementException("Donation not found"));

        if (!donation.getDonorId().equals(donorId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the donor can accept requests for this listing");
        }
        if (targetRequest.getStatus() != RequestStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Request is no longer pending");
        }

        Query claimQuery = new Query(
                Criteria.where("_id").is(donation.getId()).and("status").is(DonationStatus.AVAILABLE)
        );
        Update claimUpdate = new Update().set("status", DonationStatus.CLAIMED);
        Donation claimedDonation = mongoTemplate.findAndModify(
                claimQuery,
                claimUpdate,
                FindAndModifyOptions.options().returnNew(true),
                Donation.class
        );
        if (claimedDonation == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Donation has already been claimed");
        }

        targetRequest.setStatus(RequestStatus.ACCEPTED);
        CreateRequest savedAccepted = requestRepository.save(targetRequest);

        List<CreateRequest> siblings = requestRepository.findByDonationIdAndStatus(
                donation.getId(), RequestStatus.PENDING
        );
        for (CreateRequest sibling : siblings) {
            if (!sibling.getId().equals(targetRequest.getId())) {
                sibling.setStatus(RequestStatus.REJECTED);
            }
        }
        if (!siblings.isEmpty()) {
            requestRepository.saveAll(siblings);
        }

        return savedAccepted;
    }

    public CreateRequest rejectRequest(String requestIdStr, String donorUserIdStr) {
        ObjectId requestId = parseObjectId(requestIdStr, "requestId");
        ObjectId donorId = parseObjectId(donorUserIdStr, "userId");

        CreateRequest targetRequest = requestRepository.findById(requestId)
                .orElseThrow(() -> new NoSuchElementException("Request not found"));

        Donation donation = donationRepository.findById(targetRequest.getDonationId())
                .orElseThrow(() -> new NoSuchElementException("Donation not found"));

        if (!donation.getDonorId().equals(donorId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the donor can reject requests for this listing");
        }
        if (targetRequest.getStatus() != RequestStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Request is no longer pending");
        }

        targetRequest.setStatus(RequestStatus.REJECTED);
        return requestRepository.save(targetRequest);
    }

    public Donation markPickedUp(String donationIdStr, String donorUserIdStr) {
        ObjectId donationId = parseObjectId(donationIdStr, "donationId");
        ObjectId donorId = parseObjectId(donorUserIdStr, "userId");

        Donation donation = donationRepository.findById(donationId)
                .orElseThrow(() -> new NoSuchElementException("Donation not found"));

        if (!donation.getDonorId().equals(donorId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the donor can mark this donation as picked up");
        }
        if (donation.getStatus() != DonationStatus.CLAIMED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only a claimed donation can be marked picked up");
        }

        donation.setStatus(DonationStatus.PICKED_UP);
        return donationRepository.save(donation);
    }

    public List<CreateRequest> getRequestsForDonation(String donationIdStr, String donorUserIdStr) {
        ObjectId donationId = parseObjectId(donationIdStr, "donationId");
        ObjectId donorId = parseObjectId(donorUserIdStr, "userId");

        Donation donation = donationRepository.findById(donationId)
                .orElseThrow(() -> new NoSuchElementException("Donation not found"));

        if (!donation.getDonorId().equals(donorId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the donor can view requests for this listing");
        }
        return requestRepository.findByDonationId(donationId);
    }

    public List<Donation> getAllDonations() {
        return donationRepository.findAllByStatus(DonationStatus.AVAILABLE);
    }

    public List<Donation> getDonationsByDonor(String donorIdStr) {
        ObjectId donorObjectId = parseObjectId(donorIdStr, "donorId");
        return donationRepository.findByDonorId(donorObjectId).stream()
                .filter(d -> d.getStatus() == DonationStatus.AVAILABLE || d.getStatus() == DonationStatus.CLAIMED)
                .toList();
    }

    public Donation getDonationById(String donationIdStr) {
        ObjectId donationId = parseObjectId(donationIdStr, "donationId");
        return donationRepository.findById(donationId)
                .orElseThrow(() -> new NoSuchElementException("Donation not found for id " + donationIdStr));
    }

    public List<Donation> getDonationsNear(double latitude, double longitude, double radiusKm) {
        return donationRepository.findAllByStatus(DonationStatus.AVAILABLE).stream()
                .filter(d -> haversineKm(latitude, longitude, d.getLatitude(), d.getLongitude()) <= radiusKm)
                .toList();
    }

    private void checkDuplicateDonation(
            String title,
            double quantity,
            double latitude,
            double longitude,
            ObjectId donorObjectId
    ) {
        donationRepository.findByTitleIgnoreCaseAndDonorId(title, donorObjectId)
                .filter(d -> d.getStatus() == DonationStatus.AVAILABLE)
                .ifPresent(d -> {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Duplicate donation: same title already listed by this donor"
                    );
                });

        double quantityTolerance = 0.2 * quantity;
        List<Donation> candidates = donationRepository.findByDonorId(donorObjectId);
        for (Donation candidate : candidates) {
            if (candidate.getStatus() != DonationStatus.AVAILABLE) {
                continue;
            }
            if (Math.abs(candidate.getLatitude() - latitude) <= LAT_THRESHOLD
                    && Math.abs(candidate.getLongitude() - longitude) <= LON_THRESHOLD
                    && Math.abs(candidate.getQuantity() - quantity) <= quantityTolerance) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Potential duplicate donation: similar donation already listed nearby"
                );
            }
        }
    }

    private ObjectId parseObjectId(String rawId, String fieldName) {
        try {
            return new ObjectId(rawId);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid " + fieldName + " format: must be 24-hex characters");
        }
    }

    private double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2))
                * Math.pow(Math.sin(dLon / 2), 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_KM * c;
    }
}