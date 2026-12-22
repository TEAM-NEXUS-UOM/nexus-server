package com.nexus.nexus_server.agency.entity;

import com.nexus.nexus_server.agency.enums.ReviewOutcome;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

/** The agency manager's review of one dispatch allocation. Table: dispatch_review. */
@Entity
@Table(name = "dispatch_review")
@Getter
@Setter
public class DispatchReview {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "review_id", nullable = false)
    private UUID reviewId;

    @Column(name = "dispatch_allocation_id", nullable = false)
    private UUID dispatchAllocationId;

    @Column(name = "reviewed_by", nullable = false)
    private UUID reviewedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "outcome", nullable = false, length = 20)
    private ReviewOutcome outcome;

    // Required unless the outcome is ACCEPTED (ck_dispatch_review_comment)
    @Column(name = "comments", columnDefinition = "TEXT")
    private String comments;

    @Column(name = "reviewed_at", nullable = false)
    private OffsetDateTime reviewedAt;
}
