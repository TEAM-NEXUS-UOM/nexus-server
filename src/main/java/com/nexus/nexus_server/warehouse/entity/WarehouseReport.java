package com.nexus.nexus_server.warehouse.entity;
import com.nexus.nexus_server.warehouse.enums.WarehouseReportType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.util.UUID;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "warehouse_report")
@Getter
@Setter
@NoArgsConstructor
public class WarehouseReport {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "report_id", nullable = false)
    private UUID reportId;

    @Column(name = "warehouse_id")
    private UUID warehouseId;

    @Column(name = "generated_by")
    private UUID generatedBy;

    @Column(name = "report_type", length = 30)
    @Enumerated(EnumType.STRING)
    private WarehouseReportType reportType;

    @Column(name = "title", length = 200)
    private String title;

    @Column(name = "period_start")
    private LocalDate periodStart;

    @Column(name = "period_end")
    private LocalDate periodEnd;

    @Column(name = "file_url", columnDefinition = "TEXT")
    private String fileUrl;

    @Column(name = "generated_at", insertable = false, updatable = false)
    private OffsetDateTime generatedAt;

}
