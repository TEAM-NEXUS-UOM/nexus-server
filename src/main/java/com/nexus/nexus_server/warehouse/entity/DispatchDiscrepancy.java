package com.nexus.nexus_server.warehouse.entity;
import com.nexus.nexus_server.warehouse.enums.DispatchDiscrepancyType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.OffsetDateTime;
import java.util.UUID;
@Entity @Table(name="dispatch_discrepancy") @Getter @Setter
public class DispatchDiscrepancy {
 @Id @GeneratedValue(strategy=GenerationType.UUID) @Column(name="discrepancy_id",nullable=false) private UUID discrepancyId;
 @Column(name="shipment_trip_id",nullable=false) private UUID shipmentTripId;
 @Column(name="allocation_item_id") private UUID allocationItemId;
 @Column(name="reported_by",nullable=false) private UUID reportedBy;
 @Enumerated(EnumType.STRING) @Column(name="issue_type",nullable=false,length=20) private DispatchDiscrepancyType issueType;
 @Column(name="quantity_affected") private Integer quantityAffected;
 @Column(name="description",nullable=false,columnDefinition="TEXT") private String description;
 @Column(name="status",nullable=false,length=20) private String status="OPEN";
 @Column(name="reported_at",insertable=false,updatable=false) private OffsetDateTime reportedAt;
}
