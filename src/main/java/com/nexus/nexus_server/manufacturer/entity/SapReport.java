
package com.nexus.nexus_server.manufacturer.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(
        name = "sap_report",
        indexes = {
                @Index(
                        name = "idx_sap_report_uploader",
                        columnList = "uploaded_by"
                )
        }
)
@Getter
@Setter
public class SapReport {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "report_id", nullable = false, updatable = false)
    private UUID reportId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "uploaded_by", nullable = false)
    private ManufacturingAdmin uploadedBy;

    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;

    @Column(name = "file_path", nullable = false, columnDefinition = "TEXT")
    private String filePath;

    @Column(name = "report_date", nullable = false)
    private LocalDate reportDate;

    @Column(name = "status", nullable = false, length = 30)
    private String status = "PENDING";

    @Column(
            name = "uploaded_at",
            nullable = false,
            insertable = false,
            updatable = false
    )
    private OffsetDateTime uploadedAt;

    @Column(
            name = "updated_at",
            nullable = false,
            insertable = false,
            updatable = false
    )
    private OffsetDateTime updatedAt;

    @OneToMany(
            mappedBy = "sapReport",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<SapReportItem> items = new ArrayList<>();
}
