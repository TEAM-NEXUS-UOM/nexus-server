package com.nexus.nexus_server.trip.service;

import com.nexus.nexus_server.agency.entity.AgencyManager;
import com.nexus.nexus_server.agency.repository.AgencyManagerRepository;
import com.nexus.nexus_server.agency.repository.DriverRepository;
import com.nexus.nexus_server.agency.repository.VehicleRepository;
import com.nexus.nexus_server.agent.entity.RetailOutlet;
import com.nexus.nexus_server.agent.repository.RetailOutletRepository;
import com.nexus.nexus_server.common.enums.Role;
import com.nexus.nexus_server.common.exception.ResourceNotFoundException;
import com.nexus.nexus_server.common.util.AppTime;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.trip.dto.DeliveryIssueResponse;
import com.nexus.nexus_server.trip.dto.ReportDeliveryIssueRequest;
import com.nexus.nexus_server.trip.dto.TripDetailResponse;
import com.nexus.nexus_server.trip.dto.TripDriverDto;
import com.nexus.nexus_server.trip.dto.TripResponse;
import com.nexus.nexus_server.trip.dto.TripStopDetailResponse;
import com.nexus.nexus_server.trip.dto.TripStopResponse;
import com.nexus.nexus_server.trip.dto.TripVehicleDto;
import com.nexus.nexus_server.trip.dto.UpdateTripStatusRequest;
import com.nexus.nexus_server.trip.dto.UpdateTripStopStatusRequest;
import com.nexus.nexus_server.trip.entity.DeliveryIssue;
import com.nexus.nexus_server.trip.entity.DeliveryTrip;
import com.nexus.nexus_server.trip.entity.TripStop;
import com.nexus.nexus_server.trip.enums.DeliveryIssueStatus;
import com.nexus.nexus_server.trip.enums.DeliveryTripStatus;
import com.nexus.nexus_server.trip.enums.TripStopStatus;
import com.nexus.nexus_server.trip.repository.DeliveryIssueRepository;
import com.nexus.nexus_server.trip.repository.DeliveryTripRepository;
import com.nexus.nexus_server.trip.repository.TripStopRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.security.access.AccessDeniedException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class TripService {

        private final DeliveryTripRepository deliveryTripRepository;
        private final TripStopRepository tripStopRepository;
        private final DeliveryIssueRepository deliveryIssueRepository;
        private final AgencyManagerRepository agencyManagerRepository;
        private final DriverRepository driverRepository;
        private final VehicleRepository vehicleRepository;
        private final RetailOutletRepository retailOutletRepository;

        public TripService(

                        DeliveryTripRepository deliveryTripRepository,
                        TripStopRepository tripStopRepository,
                        DeliveryIssueRepository deliveryIssueRepository,
                        AgencyManagerRepository agencyManagerRepository,
                        DriverRepository driverRepository,
                        VehicleRepository vehicleRepository,
                        RetailOutletRepository retailOutletRepository

        ) {
                this.deliveryTripRepository = deliveryTripRepository;
                this.tripStopRepository = tripStopRepository;
                this.deliveryIssueRepository = deliveryIssueRepository;
                this.agencyManagerRepository = agencyManagerRepository;
                this.driverRepository = driverRepository;
                this.vehicleRepository = vehicleRepository;
                this.retailOutletRepository = retailOutletRepository;
        }

        public List<TripResponse> getTodayTrips(CustomUserDetails userDetails) {

                UUID userId = userDetails.getUserId();
                Role role = userDetails.getUser().getRole();

                LocalDate today = AppTime.today();

                List<DeliveryTrip> trips;

                if (role == Role.AGENT) {

                        trips = deliveryTripRepository.findByAgentIdAndTripDate(
                                        userId,
                                        today);

                } else if (role == Role.AGENCY_MANAGER) {

                        AgencyManager agencyManager = agencyManagerRepository.findById(userId)
                                        .orElseThrow(() -> new ResourceNotFoundException("Agency manager not found"));

                        UUID agencyId = agencyManager.getAgencyId();

                        trips = deliveryTripRepository.findByAgencyIdAndTripDateAndStatusIn(
                                        agencyId,
                                        today,
                                        Arrays.asList(DeliveryTripStatus.values()));
                } else {

                        throw new AccessDeniedException(
                                        "You are not authorized to access trips");
                }

                List<UUID> tripIds = trips.stream()
                                .map(DeliveryTrip::getTripId)
                                .toList();

                List<TripStop> stops = tripIds.isEmpty()
                                ? List.of()
                                : tripStopRepository.findByTripIdIn(tripIds);

                Map<UUID, List<TripStopResponse>> stopsByTrip = stops.stream()
                                .collect(Collectors.groupingBy(
                                                TripStop::getTripId,
                                                Collectors.mapping(
                                                                stop -> new TripStopResponse(
                                                                                stop.getTripStopId(),
                                                                                stop.getTripId(),
                                                                                stop.getOutletId(),
                                                                                stop.getStopSequence(),
                                                                                stop.getPlannedArrivalAt(),
                                                                                stop.getActualArrivalAt(),
                                                                                stop.getCompletedAt(),
                                                                                stop.getStatus(),
                                                                                stop.getFailureReason()),
                                                                Collectors.toList())));
                return trips.stream()
                                .map(
                                                trip -> new TripResponse(
                                                                trip.getTripId(),
                                                                trip.getAgencyId(),
                                                                trip.getAgentId(),
                                                                trip.getDriverId(),
                                                                trip.getVehicleId(),
                                                                trip.getScheduledBy(),
                                                                trip.getTripDate(),
                                                                trip.getStatus(),
                                                                trip.getStartedAt(),
                                                                trip.getEndedAt(),
                                                                stopsByTrip.getOrDefault(trip.getTripId(), List.of())))
                                .toList();
        }

        public TripDetailResponse getTripById(UUID tripId, CustomUserDetails userDetails) {

                UUID userId = userDetails.getUserId();
                Role role = userDetails.getUser().getRole();

                if (role != Role.AGENT && role != Role.AGENCY_MANAGER) {
                        throw new AccessDeniedException(
                                        "You are not authorized to access trips");
                }

                DeliveryTrip trip = deliveryTripRepository.findById(tripId)
                                .orElseThrow(() -> new ResourceNotFoundException("Trip not found with id: " + tripId));

                if (role == Role.AGENT) {
                        if (!trip.getAgentId().equals(userId)) {
                                throw new AccessDeniedException(
                                                "You are not authorized to access this trip");
                        }
                } else {
                        AgencyManager agencyManager = agencyManagerRepository.findById(userId)
                                        .orElseThrow(() -> new ResourceNotFoundException("Agency manager not found"));

                        if (!trip.getAgencyId().equals(agencyManager.getAgencyId())) {
                                throw new AccessDeniedException(
                                                "You are not authorized to access this trip");
                        }
                }

                TripDriverDto driverDto = trip.getDriverId() == null
                                ? null
                                : driverRepository.findById(trip.getDriverId())
                                                .map(d -> new TripDriverDto(
                                                                d.getDriverId(),
                                                                d.getFullName(),
                                                                d.getContactNumber(),
                                                                d.getLicenceNumber()))
                                                .orElse(null);

                TripVehicleDto vehicleDto = vehicleRepository.findById(trip.getVehicleId())
                                .map(v -> new TripVehicleDto(
                                                v.getVehicleId(),
                                                v.getRegistrationNumber(),
                                                v.getVehicleType(),
                                                v.getMaxLoadKg(),
                                                v.getOperationalStatus()))
                                .orElse(null);

                List<TripStop> tripStops = tripStopRepository.findByTripIdOrderByStopSequenceAsc(tripId);

                List<UUID> outletIds = tripStops.stream()
                                .map(TripStop::getOutletId)
                                .distinct()
                                .toList();

                Map<UUID, RetailOutlet> outletsById = outletIds.isEmpty()
                                ? Map.of()
                                : retailOutletRepository.findAllById(outletIds)
                                                .stream()
                                                .collect(Collectors.toMap(
                                                                RetailOutlet::getOutletId,
                                                                Function.identity()));

                List<TripStopDetailResponse> stops = tripStops.stream()
                                .map(stop -> {
                                        RetailOutlet outlet = outletsById.get(stop.getOutletId());
                                        return new TripStopDetailResponse(
                                                        stop.getTripStopId(),
                                                        stop.getTripId(),
                                                        stop.getOutletId(),
                                                        outlet != null ? outlet.getOutletCode() : null,
                                                        outlet != null ? outlet.getOutletName() : null,
                                                        outlet != null ? outlet.getOwnerName() : null,
                                                        outlet != null ? outlet.getContactNumber() : null,
                                                        outlet != null ? outlet.getAddress() : null,
                                                        outlet != null ? outlet.getLatitude() : null,
                                                        outlet != null ? outlet.getLongitude() : null,
                                                        stop.getStopSequence(),
                                                        stop.getPlannedArrivalAt(),
                                                        stop.getActualArrivalAt(),
                                                        stop.getCompletedAt(),
                                                        stop.getStatus(),
                                                        stop.getFailureReason());
                                })
                                .toList();

                return new TripDetailResponse(
                                trip.getTripId(),
                                trip.getAgencyId(),
                                trip.getAgentId(),
                                trip.getScheduledBy(),
                                trip.getTripDate(),
                                trip.getStatus(),
                                trip.getStartedAt(),
                                trip.getEndedAt(),
                                driverDto,
                                vehicleDto,
                                stops);
        }

        @Transactional
        public TripStopResponse updateTripStopStatus(
                        UUID tripId,
                        UUID stopId,
                        UpdateTripStopStatusRequest request,
                        CustomUserDetails userDetails) {
                UUID userId = userDetails.getUserId();
                Role role = userDetails.getUser().getRole();

                if (role != Role.AGENT && role != Role.AGENCY_MANAGER) {
                        throw new AccessDeniedException(
                                        "You are not authorized to update trip stops");
                }

                DeliveryTrip trip = deliveryTripRepository.findById(tripId)
                                .orElseThrow(() -> new ResourceNotFoundException("Trip not found with id: " + tripId));

                if (role == Role.AGENT) {
                        if (!trip.getAgentId().equals(userId)) {
                                throw new AccessDeniedException(
                                                "You are not authorized to update stops for this trip");
                        }
                } else {
                        AgencyManager agencyManager = agencyManagerRepository.findById(userId)
                                        .orElseThrow(() -> new ResourceNotFoundException("Agency manager not found"));

                        if (!trip.getAgencyId().equals(agencyManager.getAgencyId())) {
                                throw new AccessDeniedException(
                                                "You are not authorized to update stops for this trip");
                        }
                }

                if (trip.getStatus() == DeliveryTripStatus.CANCELLED) {
                        throw new IllegalStateException(
                                        "Cannot update stop status on a cancelled trip");
                }

                TripStop stop = tripStopRepository.findById(stopId)
                                .orElseThrow(() -> new ResourceNotFoundException(
                                                "Trip stop not found with id: " + stopId));

                if (!stop.getTripId().equals(tripId)) {
                        throw new ResourceNotFoundException(
                                        "Trip stop " + stopId + " does not belong to trip " + tripId);
                }

                TripStopStatus newStatus = request.status();
                OffsetDateTime now = AppTime.now();

                if (newStatus == TripStopStatus.FAILED) {
                        if (request.failureReason() == null || request.failureReason().isBlank()) {
                                throw new IllegalArgumentException(
                                                "failureReason is required when status is FAILED");
                        }
                        stop.setFailureReason(request.failureReason().trim());
                        if (request.actualArrivalAt() != null) {
                                stop.setActualArrivalAt(request.actualArrivalAt());
                        }
                        if (request.completedAt() != null) {
                                stop.setCompletedAt(request.completedAt());
                        }
                } else if (newStatus == TripStopStatus.SKIPPED) {
                        String reason = (request.failureReason() != null && !request.failureReason().isBlank())
                                        ? request.failureReason().trim()
                                        : null;
                        stop.setFailureReason(reason);
                        if (request.actualArrivalAt() != null) {
                                stop.setActualArrivalAt(request.actualArrivalAt());
                        }
                        if (request.completedAt() != null) {
                                stop.setCompletedAt(request.completedAt());
                        }
                } else if (newStatus == TripStopStatus.ARRIVED) {
                        OffsetDateTime arrival = request.actualArrivalAt() != null
                                        ? request.actualArrivalAt()
                                        : (stop.getActualArrivalAt() != null ? stop.getActualArrivalAt() : now);
                        stop.setActualArrivalAt(arrival);
                        stop.setFailureReason(null);
                } else if (newStatus == TripStopStatus.COMPLETED) {
                        OffsetDateTime arrival = request.actualArrivalAt() != null
                                        ? request.actualArrivalAt()
                                        : (stop.getActualArrivalAt() != null ? stop.getActualArrivalAt() : now);
                        OffsetDateTime completed = request.completedAt() != null
                                        ? request.completedAt()
                                        : now;

                        if (completed.isBefore(arrival)) {
                                throw new IllegalArgumentException(
                                                "completedAt cannot be before actualArrivalAt");
                        }

                        stop.setActualArrivalAt(arrival);
                        stop.setCompletedAt(completed);
                        stop.setFailureReason(null);
                } else if (newStatus == TripStopStatus.PENDING) {
                        stop.setActualArrivalAt(null);
                        stop.setCompletedAt(null);
                        stop.setFailureReason(null);
                }

                stop.setStatus(newStatus);
                TripStop saved = tripStopRepository.save(stop);

                return new TripStopResponse(
                                saved.getTripStopId(),
                                saved.getTripId(),
                                saved.getOutletId(),
                                saved.getStopSequence(),
                                saved.getPlannedArrivalAt(),
                                saved.getActualArrivalAt(),
                                saved.getCompletedAt(),
                                saved.getStatus(),
                                saved.getFailureReason());
        }

        @Transactional
        public TripResponse updateTripStatus(
                        UUID tripId,
                        UpdateTripStatusRequest request,
                        CustomUserDetails userDetails) {
                UUID userId = userDetails.getUserId();
                Role role = userDetails.getUser().getRole();

                if (role != Role.AGENT && role != Role.AGENCY_MANAGER) {
                        throw new AccessDeniedException(
                                        "You are not authorized to update trips");
                }

                DeliveryTrip trip = deliveryTripRepository.findById(tripId)
                                .orElseThrow(() -> new ResourceNotFoundException("Trip not found with id: " + tripId));

                if (role == Role.AGENT) {
                        if (!trip.getAgentId().equals(userId)) {
                                throw new AccessDeniedException(
                                                "You are not authorized to update this trip");
                        }
                } else {
                        AgencyManager agencyManager = agencyManagerRepository.findById(userId)
                                        .orElseThrow(() -> new ResourceNotFoundException("Agency manager not found"));

                        if (!trip.getAgencyId().equals(agencyManager.getAgencyId())) {
                                throw new AccessDeniedException(
                                                "You are not authorized to update this trip");
                        }
                }

                DeliveryTripStatus newStatus = request.status();
                OffsetDateTime now = AppTime.now();

                if (newStatus == DeliveryTripStatus.IN_PROGRESS) {
                        OffsetDateTime started = request.startedAt() != null
                                        ? request.startedAt()
                                        : (trip.getStartedAt() != null ? trip.getStartedAt() : now);
                        trip.setStartedAt(started);
                        trip.setEndedAt(null);
                } else if (newStatus == DeliveryTripStatus.COMPLETED) {
                        OffsetDateTime started = request.startedAt() != null
                                        ? request.startedAt()
                                        : (trip.getStartedAt() != null ? trip.getStartedAt() : now);
                        OffsetDateTime ended = request.endedAt() != null
                                        ? request.endedAt()
                                        : now;

                        if (ended.isBefore(started)) {
                                throw new IllegalArgumentException(
                                                "endedAt cannot be before startedAt");
                        }

                        trip.setStartedAt(started);
                        trip.setEndedAt(ended);
                } else if (newStatus == DeliveryTripStatus.PLANNED) {
                        trip.setStartedAt(null);
                        trip.setEndedAt(null);
                } else if (newStatus == DeliveryTripStatus.CANCELLED) {
                        if (request.startedAt() != null) {
                                trip.setStartedAt(request.startedAt());
                        }
                        if (request.endedAt() != null) {
                                if (trip.getStartedAt() != null && request.endedAt().isBefore(trip.getStartedAt())) {
                                        throw new IllegalArgumentException(
                                                        "endedAt cannot be before startedAt");
                                }
                                trip.setEndedAt(request.endedAt());
                        }
                }

                trip.setStatus(newStatus);
                DeliveryTrip saved = deliveryTripRepository.save(trip);

                List<TripStopResponse> stops = tripStopRepository
                                .findByTripIdOrderByStopSequenceAsc(tripId)
                                .stream()
                                .map(stop -> new TripStopResponse(
                                                stop.getTripStopId(),
                                                stop.getTripId(),
                                                stop.getOutletId(),
                                                stop.getStopSequence(),
                                                stop.getPlannedArrivalAt(),
                                                stop.getActualArrivalAt(),
                                                stop.getCompletedAt(),
                                                stop.getStatus(),
                                                stop.getFailureReason()))
                                .toList();

                return new TripResponse(
                                saved.getTripId(),
                                saved.getAgencyId(),
                                saved.getAgentId(),
                                saved.getDriverId(),
                                saved.getVehicleId(),
                                saved.getScheduledBy(),
                                saved.getTripDate(),
                                saved.getStatus(),
                                saved.getStartedAt(),
                                saved.getEndedAt(),
                                stops);
        }

        public List<TripStopDetailResponse> getSkippedStopsByTripId(
                        UUID tripId,
                        CustomUserDetails userDetails) {
                UUID userId = userDetails.getUserId();
                Role role = userDetails.getUser().getRole();

                if (role != Role.AGENT && role != Role.AGENCY_MANAGER) {
                        throw new AccessDeniedException(
                                        "You are not authorized to access trip stops");
                }

                DeliveryTrip trip = deliveryTripRepository.findById(tripId)
                                .orElseThrow(() -> new ResourceNotFoundException("Trip not found with id: " + tripId));

                if (role == Role.AGENT) {
                        if (!trip.getAgentId().equals(userId)) {
                                throw new AccessDeniedException(
                                                "You are not authorized to access stops for this trip");
                        }
                } else {
                        AgencyManager agencyManager = agencyManagerRepository.findById(userId)
                                        .orElseThrow(() -> new ResourceNotFoundException("Agency manager not found"));

                        if (!trip.getAgencyId().equals(agencyManager.getAgencyId())) {
                                throw new AccessDeniedException(
                                                "You are not authorized to access stops for this trip");
                        }
                }

                List<TripStop> skippedStops = tripStopRepository
                                .findByTripIdAndStatusOrderByStopSequenceAsc(tripId, TripStopStatus.SKIPPED);

                return mapToStopDetails(skippedStops);
        }

        public List<TripStopDetailResponse> getAllSkippedStops(CustomUserDetails userDetails) {
                UUID userId = userDetails.getUserId();
                Role role = userDetails.getUser().getRole();

                List<DeliveryTrip> trips;

                if (role == Role.AGENT) {
                        trips = deliveryTripRepository.findByAgentIdOrderByTripDateDesc(userId);
                } else if (role == Role.AGENCY_MANAGER) {
                        AgencyManager agencyManager = agencyManagerRepository.findById(userId)
                                        .orElseThrow(() -> new ResourceNotFoundException("Agency manager not found"));
                        trips = deliveryTripRepository.findByAgencyIdOrderByTripDateDesc(
                                        agencyManager.getAgencyId());
                } else {
                        throw new AccessDeniedException(
                                        "You are not authorized to access trip stops");
                }

                List<UUID> tripIds = trips.stream()
                                .map(DeliveryTrip::getTripId)
                                .toList();

                if (tripIds.isEmpty()) {
                        return List.of();
                }

                List<TripStop> skippedStops = tripStopRepository
                                .findByTripIdInAndStatusOrderByStopSequenceAsc(tripIds, TripStopStatus.SKIPPED);

                return mapToStopDetails(skippedStops);
        }

        private List<TripStopDetailResponse> mapToStopDetails(List<TripStop> tripStops) {
                if (tripStops.isEmpty()) {
                        return List.of();
                }

                List<UUID> outletIds = tripStops.stream()
                                .map(TripStop::getOutletId)
                                .distinct()
                                .toList();

                Map<UUID, RetailOutlet> outletsById = retailOutletRepository.findAllById(outletIds)
                                .stream()
                                .collect(Collectors.toMap(
                                                RetailOutlet::getOutletId,
                                                Function.identity()));

                return tripStops.stream()
                                .map(stop -> {
                                        RetailOutlet outlet = outletsById.get(stop.getOutletId());
                                        return new TripStopDetailResponse(
                                                        stop.getTripStopId(),
                                                        stop.getTripId(),
                                                        stop.getOutletId(),
                                                        outlet != null ? outlet.getOutletCode() : null,
                                                        outlet != null ? outlet.getOutletName() : null,
                                                        outlet != null ? outlet.getOwnerName() : null,
                                                        outlet != null ? outlet.getContactNumber() : null,
                                                        outlet != null ? outlet.getAddress() : null,
                                                        outlet != null ? outlet.getLatitude() : null,
                                                        outlet != null ? outlet.getLongitude() : null,
                                                        stop.getStopSequence(),
                                                        stop.getPlannedArrivalAt(),
                                                        stop.getActualArrivalAt(),
                                                        stop.getCompletedAt(),
                                                        stop.getStatus(),
                                                        stop.getFailureReason());
                                })
                                .toList();
        }

        @Transactional
        public DeliveryIssueResponse reportTripIssue(
                        UUID tripId,
                        ReportDeliveryIssueRequest request,
                        CustomUserDetails userDetails) {
                UUID userId = userDetails.getUserId();
                Role role = userDetails.getUser().getRole();

                if (role != Role.AGENT) {
                        throw new AccessDeniedException("Only agents can report trip issues");
                }

                DeliveryTrip trip = deliveryTripRepository.findById(tripId)
                                .orElseThrow(() -> new ResourceNotFoundException("Trip not found with id: " + tripId));

                if (!trip.getAgentId().equals(userId)) {
                        throw new AccessDeniedException(
                                        "You are not authorized to report issues for this trip");
                }

                UUID tripStopId = request.tripStopId();
                if (tripStopId != null) {
                        TripStop stop = tripStopRepository.findById(tripStopId)
                                        .orElseThrow(() -> new ResourceNotFoundException(
                                                        "Trip stop not found with id: " + tripStopId));
                        if (!stop.getTripId().equals(tripId)) {
                                throw new ResourceNotFoundException(
                                                "Trip stop " + tripStopId + " does not belong to trip " + tripId);
                        }
                }

                UUID reviewedBy = request.reviewedBy();
                if (reviewedBy != null) {
                        AgencyManager manager = agencyManagerRepository.findById(reviewedBy)
                                        .orElseThrow(() -> new ResourceNotFoundException(
                                                        "Agency manager not found with id: " + reviewedBy));
                        if (!manager.getAgencyId().equals(trip.getAgencyId())) {
                                throw new IllegalArgumentException(
                                                "Agency manager does not belong to this trip's agency");
                        }
                }

                if ((request.latitude() == null) != (request.longitude() == null)) {
                        throw new IllegalArgumentException(
                                        "Both latitude and longitude must be provided together");
                }

                DeliveryIssue issue = new DeliveryIssue();
                issue.setTripId(tripId);
                issue.setTripStopId(tripStopId);
                issue.setReportedBy(userId);
                issue.setIssueType(request.issueType());
                issue.setDescription(request.description().trim());
                issue.setStatus(DeliveryIssueStatus.OPEN);
                issue.setReviewedBy(reviewedBy);
                issue.setLatitude(request.latitude());
                issue.setLongitude(request.longitude());
                issue.setReportedAt(AppTime.now());

                DeliveryIssue saved = deliveryIssueRepository.save(issue);
                return toIssueResponse(saved);
        }

        public List<DeliveryIssueResponse> getTripIssues(
                        UUID tripId,
                        CustomUserDetails userDetails) {
                UUID userId = userDetails.getUserId();
                Role role = userDetails.getUser().getRole();

        if(role!=Role.AGENT&&role!=Role.AGENCY_MANAGER)
        {
                throw new AccessDeniedException(
                                "You are not authorized to view trip issues");
        }

        DeliveryTrip trip = deliveryTripRepository.findById(tripId)
                        .orElseThrow(() -> new ResourceNotFoundException("Trip not found with id: " + tripId));

        if(role==Role.AGENT)
        {
                if (!trip.getAgentId().equals(userId)) {
                        throw new AccessDeniedException(
                                        "You are not authorized to view issues for this trip");
                }
        }else
        {
                AgencyManager agencyManager = agencyManagerRepository.findById(userId)
                                .orElseThrow(() -> new ResourceNotFoundException("Agency manager not found"));

                if (!trip.getAgencyId().equals(agencyManager.getAgencyId())) {
                        throw new AccessDeniedException(
                                        "You are not authorized to view issues for this trip");
                }
        }

        return deliveryIssueRepository.findByTripIdOrderByReportedAtDesc(tripId).stream().map(this::toIssueResponse).toList();
        }

        private DeliveryIssueResponse toIssueResponse(DeliveryIssue issue) {
                return new DeliveryIssueResponse(
                                issue.getIssueId(),
                                issue.getTripId(),
                                issue.getTripStopId(),
                                issue.getReportedBy(),
                                issue.getIssueType(),
                                issue.getDescription(),
                                issue.getStatus(),
                                issue.getReviewedBy(),
                                issue.getLatitude(),
                                issue.getLongitude(),
                                issue.getReportedAt(),
                                issue.getResolvedAt());
        }
}
