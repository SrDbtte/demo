package com.E2P.Exchange.backend.model;

import lombok.Getter; // Import Lombok's Getter annotation

@Getter // Lombok annotation to generate getters for the enum attributes
public enum OtcDealStatus {

    TRANSACTION_INITIATED( "TRANSACTION_INITIATED", true),
    PENDING_ACCEPTANCE("Pending Acceptance", false), // Proposal created, waiting for system/other side confirmation
    ACCEPTED("Accepted", false),        // Agreement accepted, transaction can proceed
    REJECTED("Rejected", true),         // Proposal rejected
    EXPIRED("Expired", true),           // OTC offer expired due to time
    COMPLETED("Completed", true),       // Associated OTC transaction has been completed
    CANCELLED("Cancelled", true);       // OTC agreement was cancelled before completion


    private final String displayName;
    private final boolean isTerminal;

    OtcDealStatus(String displayName, boolean isTerminal) {
        this.displayName = displayName;
        this.isTerminal = isTerminal;
    }

    // You can add more helper methods here if needed
}