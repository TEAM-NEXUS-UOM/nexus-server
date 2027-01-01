package com.nexus.nexus_server.warehouse.service;
import com.nexus.nexus_server.common.exception.ResourceNotFoundException;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.shipment.repository.ShipmentTripRepository;
import com.nexus.nexus_server.warehouse.dto.WarehouseIssueRequest;
import com.nexus.nexus_server.warehouse.dto.WarehouseIssueResponse;
import com.nexus.nexus_server.warehouse.entity.DispatchAllocation;
import com.nexus.nexus_server.warehouse.entity.DispatchDiscrepancy;
import com.nexus.nexus_server.warehouse.enums.DispatchDiscrepancyType;
import com.nexus.nexus_server.warehouse.repository.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;
@Service public class WarehouseIssueService {
 private final ShipmentTripRepository tripRepository; private final DispatchAllocationRepository allocationRepository;
 private final DispatchScheduleRepository scheduleRepository; private final WarehouseContextService contextService;
 private final WarehouseSupervisorRepository supervisorRepository; private final DispatchDiscrepancyRepository issueRepository;
 public WarehouseIssueService(ShipmentTripRepository tripRepository,DispatchAllocationRepository allocationRepository,
  DispatchScheduleRepository scheduleRepository,WarehouseContextService contextService,WarehouseSupervisorRepository supervisorRepository,
  DispatchDiscrepancyRepository issueRepository){this.tripRepository=tripRepository;this.allocationRepository=allocationRepository;this.scheduleRepository=scheduleRepository;this.contextService=contextService;this.supervisorRepository=supervisorRepository;this.issueRepository=issueRepository;}
 @Transactional(readOnly=true) public List<WarehouseIssueResponse> list(UUID tripId,CustomUserDetails user){requireAssignedTrip(tripId,user);return issueRepository.findByShipmentTripIdOrderByReportedAtDesc(tripId).stream().map(this::dto).toList();}
 @Transactional public WarehouseIssueResponse report(UUID tripId,WarehouseIssueRequest request,CustomUserDetails user){requireAssignedTrip(tripId,user);DispatchDiscrepancy issue=new DispatchDiscrepancy();issue.setShipmentTripId(tripId);issue.setReportedBy(user.getUserId());issue.setIssueType(DispatchDiscrepancyType.OTHER);issue.setDescription(request.description().trim());return dto(issueRepository.save(issue));}
 private void requireAssignedTrip(UUID tripId,CustomUserDetails user){var trip=tripRepository.findById(tripId).orElseThrow(()->new ResourceNotFoundException("Shipment trip not found"));DispatchAllocation allocation=allocationRepository.findById(trip.getDispatchAllocationId()).orElseThrow(()->new ResourceNotFoundException("Allocation not found"));var schedule=scheduleRepository.findById(allocation.getScheduleId()).orElseThrow(()->new ResourceNotFoundException("Schedule not found"));if(!schedule.getWarehouseId().equals(contextService.getWarehouseId(user)))throw new AccessDeniedException("Trip belongs to another warehouse");if(user.getAuthorities().stream().anyMatch(a->a.getAuthority().equals("ROLE_WAREHOUSE_SUPERVISOR"))&&!user.getUserId().equals(schedule.getSupervisorId()))throw new AccessDeniedException("Trip is not assigned to this supervisor");}
 private WarehouseIssueResponse dto(DispatchDiscrepancy i){return new WarehouseIssueResponse(i.getDiscrepancyId(),i.getShipmentTripId(),i.getReportedBy(),i.getIssueType(),i.getQuantityAffected(),i.getDescription(),i.getStatus(),i.getReportedAt());}
}
