package com.foodbridgebackend.controller;

import com.foodbridgebackend.dto.DonationRequestResponse;
import com.foodbridgebackend.dto.DonationResponse;
import com.foodbridgebackend.service.ListingService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/donations")
public class ListingController {

    private final ListingService listingService;

    public ListingController(ListingService listingService) {
        this.listingService = listingService;
    }

    public record AddDonationRequest(
            @NotBlank String title,
            @NotBlank String description,
            @Positive double quantity,
            @DecimalMin("-90.0") @DecimalMax("90.0") double latitude,
            @DecimalMin("-180.0") @DecimalMax("180.0") double longitude,
            @NotBlank String contactDetails
    ) {}

    public record AddRequestPayload(
            @NotBlank String donationId,
            @NotBlank String name,
            @NotBlank String contact,
            @NotBlank String reason
    ) {}

    public record UpdateDonationRequest(
            String title,
            String description,
            Double quantity,
            Double latitude,
            Double longitude,
            String contactDetails
    ) {}

    @PostMapping("/add")
    public ResponseEntity<DonationResponse> createDonation(
            @Valid @RequestBody AddDonationRequest body,
            Authentication authentication
    ) {
        String donorId = requireAuthenticatedUserId(authentication);
        DonationResponse created = DonationResponse.from(
                listingService.createDonation(
                        body.title(),
                        body.description(),
                        body.quantity(),
                        body.latitude(),
                        body.longitude(),
                        donorId,
                        body.contactDetails()
                )
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping("/requests")
    public ResponseEntity<DonationRequestResponse> createRequest(
            @Valid @RequestBody AddRequestPayload body,
            Authentication authentication
    ) {
        String requesterId = requireAuthenticatedUserId(authentication);
        DonationRequestResponse created = DonationRequestResponse.from(
                listingService.createRequest(
                        body.donationId(),
                        requesterId,
                        body.name(),
                        body.contact(),
                        body.reason()
                )
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/{id}/requests")
    public ResponseEntity<List<DonationRequestResponse>> getRequestsForDonation(
            @PathVariable String id,
            Authentication authentication
    ) {
        String userId = requireAuthenticatedUserId(authentication);
        List<DonationRequestResponse> list = listingService.getRequestsForDonation(id, userId)
                .stream()
                .map(DonationRequestResponse::from)
                .toList();
        return ResponseEntity.ok(list);
    }

    @PostMapping("/requests/{requestId}/accept")
    public ResponseEntity<DonationRequestResponse> acceptRequest(
            @PathVariable String requestId,
            Authentication authentication
    ) {
        String userId = requireAuthenticatedUserId(authentication);
        return ResponseEntity.ok(
                DonationRequestResponse.from(listingService.acceptRequest(requestId, userId))
        );
    }

    @PostMapping("/requests/{requestId}/reject")
    public ResponseEntity<DonationRequestResponse> rejectRequest(
            @PathVariable String requestId,
            Authentication authentication
    ) {
        String userId = requireAuthenticatedUserId(authentication);
        return ResponseEntity.ok(
                DonationRequestResponse.from(listingService.rejectRequest(requestId, userId))
        );
    }

    @PostMapping("/{id}/picked-up")
    public ResponseEntity<DonationResponse> markPickedUp(
            @PathVariable String id,
            Authentication authentication
    ) {
        String userId = requireAuthenticatedUserId(authentication);
        return ResponseEntity.ok(
                DonationResponse.from(listingService.markPickedUp(id, userId))
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<DonationResponse> updateDonation(
            @PathVariable String id,
            @RequestBody UpdateDonationRequest body,
            Authentication authentication
    ) {
        String userId = requireAuthenticatedUserId(authentication);
        return ResponseEntity.ok(
                DonationResponse.from(listingService.updateDonation(
                        id,
                        userId,
                        body.title(),
                        body.description(),
                        body.quantity(),
                        body.latitude(),
                        body.longitude(),
                        body.contactDetails()
                ))
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteDonation(
            @PathVariable String id,
            Authentication authentication
    ) {
        String userId = requireAuthenticatedUserId(authentication);
        boolean removed = listingService.deleteDonation(id, userId);
        if (removed) {
            return ResponseEntity.ok(Map.of("deleted", true));
        }
        return ResponseEntity.ok(Map.of("deleted", false, "message", "already cancelled"));
    }

    @GetMapping
    public ResponseEntity<List<DonationResponse>> getAll() {
        return ResponseEntity.ok(
                listingService.getAllDonations().stream().map(DonationResponse::from).toList()
        );
    }

    @GetMapping("/donor/{donorId}")
    public ResponseEntity<List<DonationResponse>> getByDonor(@PathVariable String donorId) {
        return ResponseEntity.ok(
                listingService.getDonationsByDonor(donorId).stream().map(DonationResponse::from).toList()
        );
    }

    @GetMapping("/single/{id}")
    public ResponseEntity<DonationResponse> getById(@PathVariable String id) {
        return ResponseEntity.ok(DonationResponse.from(listingService.getDonationById(id)));
    }

    @GetMapping("/near")
    public ResponseEntity<List<DonationResponse>> getNear(
            @RequestParam double lat,
            @RequestParam double lon,
            @RequestParam(required = false, defaultValue = "15.0") double radiusKm
    ) {
        return ResponseEntity.ok(
                listingService.getDonationsNear(lat, lon, radiusKm).stream().map(DonationResponse::from).toList()
        );
    }

    private String requireAuthenticatedUserId(Authentication authentication) {
        if (authentication == null || authentication.getPrincipal() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        return authentication.getPrincipal().toString();
    }
}