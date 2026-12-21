package com.nexus.nexus_server.agency.service;

import com.nexus.nexus_server.agency.dto.CreateVehicleRequest;
import com.nexus.nexus_server.agency.dto.UpdateVehicleRequest;
import com.nexus.nexus_server.agency.dto.VehicleResponse;
import com.nexus.nexus_server.agency.entity.Vehicle;
import com.nexus.nexus_server.agency.enums.VehicleStatus;
import com.nexus.nexus_server.agency.mapper.FleetMapper;
import com.nexus.nexus_server.agency.repository.VehicleRepository;
import com.nexus.nexus_server.common.exception.BadRequestException;
import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.common.exception.ResourceNotFoundException;
import com.nexus.nexus_server.security.CustomUserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** The agency's vehicles. */
@Service
public class VehicleService {

    /** Statuses a manager may set by hand. ON_TRIP is set only by shipment trips. */
    private static final Set<VehicleStatus> MANUAL_STATUSES = EnumSet.of(
            VehicleStatus.AVAILABLE,
            VehicleStatus.UNDER_MAINTENANCE,
            VehicleStatus.OUT_OF_SERVICE
    );

    private final VehicleRepository vehicleRepository;
    private final AgencyContextService agencyContextService;

    public VehicleService(VehicleRepository vehicleRepository, AgencyContextService agencyContextService) {
        this.vehicleRepository = vehicleRepository;
        this.agencyContextService = agencyContextService;
    }

    @Transactional(readOnly = true)
    public List<VehicleResponse> listVehicles(CustomUserDetails user) {
        UUID agencyId = agencyContextService.getManagerAgencyId(user);
        return vehicleRepository.findByAgencyIdOrderByRegistrationNumberAsc(agencyId).stream()
                .map(FleetMapper::toResponse)
                .toList();
    }

    /** Adds a vehicle to the manager's agency. It starts AVAILABLE and active. */
    @Transactional
    public VehicleResponse createVehicle(CreateVehicleRequest request, CustomUserDetails user) {
        UUID agencyId = agencyContextService.getManagerAgencyId(user);
        String registrationNumber = request.registrationNumber().trim().toUpperCase();

        if (vehicleRepository.existsByRegistrationNumber(registrationNumber)) {
            throw new ConflictException("A vehicle with registration " + registrationNumber + " already exists");
        }

        Vehicle vehicle = new Vehicle();
        vehicle.setAgencyId(agencyId);
        vehicle.setRegistrationNumber(registrationNumber);
        vehicle.setVehicleType(request.vehicleType());
        vehicle.setMaxLoadKg(request.maxLoadKg());
        vehicle.setOperationalStatus(VehicleStatus.AVAILABLE);
        vehicle.setActive(true);

        return FleetMapper.toResponse(vehicleRepository.save(vehicle));
    }

    /**
     * Changes only the fields that were sent. A vehicle on a trip cannot change status
     * or be deactivated until the trip ends.
     */
    @Transactional
    public VehicleResponse updateVehicle(UUID vehicleId, UpdateVehicleRequest request, CustomUserDetails user) {
        UUID agencyId = agencyContextService.getManagerAgencyId(user);
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found"));
        agencyContextService.requireSameAgency(vehicle.getAgencyId(), agencyId, "Vehicle");

        boolean changesAvailability = request.operationalStatus() != null || Boolean.FALSE.equals(request.active());
        if (changesAvailability && vehicle.getOperationalStatus() == VehicleStatus.ON_TRIP) {
            throw new ConflictException("Vehicle is on a trip; change it after the trip ends");
        }

        if (request.vehicleType() != null) {
            vehicle.setVehicleType(request.vehicleType());
        }
        if (request.maxLoadKg() != null) {
            vehicle.setMaxLoadKg(request.maxLoadKg());
        }
        if (request.operationalStatus() != null) {
            if (!MANUAL_STATUSES.contains(request.operationalStatus())) {
                throw new BadRequestException("operationalStatus can only be set to " + MANUAL_STATUSES);
            }
            vehicle.setOperationalStatus(request.operationalStatus());
        }
        if (request.active() != null) {
            vehicle.setActive(request.active());
        }
        // Saved automatically at the end of the transaction (dirty checking)
        return FleetMapper.toResponse(vehicle);
    }
}
