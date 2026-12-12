package com.nexus.nexus_server.warehouse.entity;
import com.nexus.nexus_server.warehouse.enums.AgencyFeedbackStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.util.UUID;
import java.time.OffsetDateTime;

@Entity
@Table(name = "agency_feedback")
@Getter
@Setter
@NoArgsConstructor
public class AgencyFeedback {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "feedback_id", nullable = false)
    private UUID feedbackId;

    @Column(name = "agency_id")
    private UUID agencyId;

    @Column(name = "submitted_by")
    private UUID submittedBy;

    @Column(name = "rating")
    private Short rating;

    @Column(name = "feedback_text", columnDefinition = "TEXT")
    private String feedbackText;

    @Column(name = "admin_response", columnDefinition = "TEXT")
    private String adminResponse;

    @Column(name = "responded_by")
    private UUID respondedBy;

    @Column(name = "status", length = 20)
    @Enumerated(EnumType.STRING)
    private AgencyFeedbackStatus status;

    @Column(name = "created_at", insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "responded_at")
    private OffsetDateTime respondedAt;

}
