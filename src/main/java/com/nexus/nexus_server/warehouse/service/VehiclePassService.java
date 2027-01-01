package com.nexus.nexus_server.shipment.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.common.BitMatrix;
import com.nexus.nexus_server.agency.entity.Driver;
import com.nexus.nexus_server.agency.entity.Vehicle;
import com.nexus.nexus_server.agency.repository.DriverRepository;
import com.nexus.nexus_server.agency.repository.VehicleRepository;
import com.nexus.nexus_server.common.exception.BadRequestException;
import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.common.exception.ResourceNotFoundException;
import com.nexus.nexus_server.common.util.AppTime;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.shipment.dto.VehiclePassResponse;
import com.nexus.nexus_server.shipment.entity.ShipmentTrip;
import com.nexus.nexus_server.shipment.entity.VehiclePass;
import com.nexus.nexus_server.shipment.enums.VehiclePassStatus;
import com.nexus.nexus_server.shipment.repository.ShipmentTripRepository;
import com.nexus.nexus_server.shipment.repository.VehiclePassRepository;
import com.nexus.nexus_server.warehouse.entity.DispatchAllocation;
import com.nexus.nexus_server.warehouse.entity.WarehouseAdmin;
import com.nexus.nexus_server.warehouse.entity.WarehouseSupervisor;
import com.nexus.nexus_server.warehouse.repository.DispatchAllocationRepository;
import com.nexus.nexus_server.warehouse.repository.DispatchScheduleRepository;
import com.nexus.nexus_server.warehouse.repository.WarehouseAdminRepository;
import com.nexus.nexus_server.warehouse.repository.WarehouseSupervisorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class VehiclePassService {

private static final String PASS_NUMBER_PREFIX = "VP-";
private static final DateTimeFormatter PASS_NUMBER_DATE =
        DateTimeFormatter.ofPattern("yyyyMMdd");
private static final int PASS_NUMBER_SUFFIX_LENGTH = 6;

private final VehiclePassRepository vehiclePassRepository;
private final ShipmentTripRepository shipmentTripRepository;
private final DispatchAllocationRepository dispatchAllocationRepository;
private final DispatchScheduleRepository dispatchScheduleRepository;
private final VehicleRepository vehicleRepository;
private final DriverRepository driverRepository;
private final WarehouseAdminRepository warehouseAdminRepository;
private final WarehouseSupervisorRepository warehouseSupervisorRepository;

public VehiclePassService(
        VehiclePassRepository vehiclePassRepository,
        ShipmentTripRepository shipmentTripRepository,
        DispatchAllocationRepository dispatchAllocationRepository,
        DispatchScheduleRepository dispatchScheduleRepository,
        VehicleRepository vehicleRepository,
        DriverRepository driverRepository,
        WarehouseAdminRepository warehouseAdminRepository,
        WarehouseSupervisorRepository warehouseSupervisorRepository) {

    this.vehiclePassRepository = vehiclePassRepository;
    this.shipmentTripRepository = shipmentTripRepository;
    this.dispatchAllocationRepository = dispatchAllocationRepository;
    this.dispatchScheduleRepository = dispatchScheduleRepository;
    this.vehicleRepository = vehicleRepository;
    this.driverRepository = driverRepository;
    this.warehouseAdminRepository = warehouseAdminRepository;
    this.warehouseSupervisorRepository = warehouseSupervisorRepository;
}

// Create a vehicle pass request using the agency shipment trip.
@Transactional
public VehiclePass requestPass(
        ShipmentTrip trip,
        DispatchAllocation allocation) {

    VehiclePass pass = new VehiclePass();

    pass.setShipmentTripId(trip.getShipmentTripId());
    pass.setAgentId(trip.getAgentId());
    pass.setStatus(VehiclePassStatus.REQUESTED);
    pass.setPassNumber(newPassNumber());
    pass.setValidOn(resolveValidOn(trip, allocation));

    return vehiclePassRepository.save(pass);
}

// Get vehicle passes belonging to the logged-in warehouse.
@Transactional(readOnly = true)
public List<VehiclePassResponse> listPasses(CustomUserDetails user) {

    UUID warehouseId = warehouseIdFor(user);

    boolean includeQr =
            warehouseAdminRepository.existsById(user.getUserId());

    return vehiclePassRepository.findAllByOrderByCreatedAtDesc()
            .stream()
            .filter(pass -> belongsToWarehouse(pass, warehouseId))
            .map(pass -> toResponse(
                    pass,
                    includeQr && pass.getStatus() == VehiclePassStatus.ISSUED))
            .toList();
}

// Warehouse Admin approves the request and issues the vehicle pass.
@Transactional
public VehiclePassResponse issue(UUID passId, CustomUserDetails user) {

    WarehouseAdmin admin = warehouseAdminRepository.findById(user.getUserId())
            .orElseThrow(() ->
                    new BadRequestException("Warehouse admin profile not found"));

    VehiclePass pass = getPass(passId);

    requireWarehouse(pass, admin.getWarehouseId());

    if (pass.getStatus() != VehiclePassStatus.REQUESTED) {
        throw new ConflictException(
                "Only REQUESTED passes can be issued");
    }

    if (pass.getAgentId() == null) {
        throw new ConflictException(
                "Shipment trip has no assigned agent");
    }

    pass.setIssuedBy(admin.getUserId());
    pass.setIssuedAt(AppTime.now());

    // Generate a secure random QR token.
    pass.setQrToken(
            UUID.randomUUID().toString().replace("-", "")
                    + UUID.randomUUID().toString().replace("-", "")
    );

    pass.setStatus(VehiclePassStatus.ISSUED);

    return toResponse(vehiclePassRepository.save(pass), true);
}

/**
 * Marks the issued pass as USED when a warehouse supervisor checks it.
 * Rechecking an already-used pass is safe and idempotent.
 */
@Transactional
public VehiclePass verifyPass(UUID shipmentTripId, UUID supervisorId) {

    WarehouseSupervisor supervisor =
            warehouseSupervisorRepository.findById(supervisorId)
                    .orElseThrow(() ->
                            new BadRequestException(
                                    "Warehouse supervisor profile not found"));

    VehiclePass pass = vehiclePassRepository.findByShipmentTripId(shipmentTripId)
            .orElseThrow(() ->
                    new ConflictException("This lorry has no vehicle pass"));

    requireWarehouse(pass, supervisor.getWarehouseId());

    requireValidToday(pass);
    if (pass.getStatus() == VehiclePassStatus.USED) {
        return pass;
    }

    if (pass.getStatus() != VehiclePassStatus.ISSUED) {
        throw new ConflictException(
                "Only an issued vehicle pass can be checked");
    }

    pass.setStatus(VehiclePassStatus.USED);
    pass.setVerifiedBy(supervisorId);
    pass.setVerifiedAt(AppTime.now());

    return vehiclePassRepository.save(pass);
}

/**
 * Prevents pickup confirmation until the supervisor has checked the vehicle pass.
 */
@Transactional(readOnly = true)
public void requireVerifiedPass(UUID shipmentTripId) {

    VehiclePass pass = vehiclePassRepository
            .findByShipmentTripId(shipmentTripId)
            .orElseThrow(() ->
                    new ConflictException("This lorry has no vehicle pass"));

    if (pass.getStatus() != VehiclePassStatus.USED) {
        throw new ConflictException(
                "Check the vehicle pass before confirming pickup");
    }
}

// Warehouse Admin rejects the request with a mandatory reason.
@Transactional
public VehiclePassResponse reject(
        UUID passId,
        String reason,
        CustomUserDetails user) {

    WarehouseAdmin admin = warehouseAdminRepository.findById(user.getUserId())
            .orElseThrow(() ->new BadRequestException("Warehouse admin profile not found"));

    VehiclePass pass = getPass(passId);

    requireWarehouse(pass, admin.getWarehouseId());

    if (pass.getStatus() != VehiclePassStatus.REQUESTED) {
        throw new ConflictException(
                "Only REQUESTED passes can be rejected");
    }

    if (reason == null || reason.isBlank()) {
        throw new BadRequestException(
                "A rejection reason is required");
    }

    pass.setRejectionReason(reason.trim());
    pass.setQrToken(null);
    pass.setStatus(VehiclePassStatus.REJECTED);

    return toResponse(vehiclePassRepository.save(pass), false);
}

// Warehouse Supervisor scans the QR code to retrieve pass details.
@Transactional(readOnly = true)
public VehiclePassResponse scan(
        String token,
        CustomUserDetails user) {

    WarehouseSupervisor supervisor =
            warehouseSupervisorRepository.findById(user.getUserId())
                    .orElseThrow(() ->
                            new BadRequestException(
                                    "Warehouse supervisor profile not found"));

    VehiclePass pass = vehiclePassRepository.findByQrToken(token)
            .orElseThrow(() ->
                    new ResourceNotFoundException(
                            "Vehicle pass QR code is invalid"));

    requireWarehouse(pass, supervisor.getWarehouseId());

    if (pass.getStatus() != VehiclePassStatus.ISSUED) {
        throw new ConflictException(
                "Vehicle pass is not valid for gate verification");
    }

    return toResponse(pass, false);
}

// Warehouse Supervisor verifies the vehicle pass at the gate.
@Transactional
public VehiclePassResponse verify(
        UUID passId,
        CustomUserDetails user) {

    WarehouseSupervisor supervisor =
            warehouseSupervisorRepository.findById(user.getUserId())
                    .orElseThrow(() ->
                            new BadRequestException(
                                    "Warehouse supervisor profile not found"));

    VehiclePass pass = getPass(passId);

    requireWarehouse(pass, supervisor.getWarehouseId());

    if (pass.getStatus() != VehiclePassStatus.ISSUED) {
        throw new ConflictException(
                "Only ISSUED passes can be verified");
    }
    requireValidToday(pass);

    pass.setVerifiedBy(supervisor.getUserId());
    pass.setVerifiedAt(AppTime.now());
    pass.setStatus(VehiclePassStatus.USED);

    return toResponse(vehiclePassRepository.save(pass), false);
}

// Warehouse Admin cancels a pass with a reason.
@Transactional
public VehiclePassResponse cancel(
        UUID passId,
        String reason,
        CustomUserDetails user) {

    WarehouseAdmin admin = warehouseAdminRepository.findById(user.getUserId())
            .orElseThrow(() ->
                    new BadRequestException("Warehouse admin profile not found"));

    VehiclePass pass = getPass(passId);

    requireWarehouse(pass, admin.getWarehouseId());

    if (pass.getStatus() == VehiclePassStatus.USED) {
        throw new ConflictException(
                "A verified pass cannot be cancelled");
    }

    if (pass.getStatus() == VehiclePassStatus.CANCELLED) {
        throw new ConflictException(
                "Pass is already cancelled");
    }

    if (reason == null || reason.isBlank()) {
        throw new BadRequestException(
                "A cancellation reason is required");
    }

    pass.setCancelReason(reason.trim());
    pass.setQrToken(null);
    pass.setStatus(VehiclePassStatus.CANCELLED);

    return toResponse(vehiclePassRepository.save(pass), false);
}

private void requireValidToday(VehiclePass pass) {
    if (!AppTime.today().equals(pass.getValidOn())) {
        throw new ConflictException("Vehicle pass is valid on " + pass.getValidOn() + ", not today");
    }
}

// Find the warehouse ID of the logged-in user.
private UUID warehouseIdFor(CustomUserDetails user) {

    return warehouseAdminRepository.findById(user.getUserId())
            .map(WarehouseAdmin::getWarehouseId)
            .or(() -> warehouseSupervisorRepository.findById(user.getUserId())
                    .map(WarehouseSupervisor::getWarehouseId))
            .orElseThrow(() ->
                    new BadRequestException("Warehouse profile not found"));
}
// Check whether the vehicle pass belongs to the given warehouse.
private boolean belongsToWarehouse(
        VehiclePass pass,
        UUID warehouseId) {

    ShipmentTrip trip = shipmentTripRepository
            .findById(pass.getShipmentTripId())
            .orElse(null);

    if (trip == null) {
        return false;
    }

    DispatchAllocation allocation = dispatchAllocationRepository
            .findById(trip.getDispatchAllocationId())
            .orElse(null);

    return allocation != null
            && allocation.getScheduleId() != null
            && dispatchScheduleRepository.findById(allocation.getScheduleId())
            .map(schedule ->
                    warehouseId.equals(schedule.getWarehouseId()))
            .orElse(false);
}

// Ensure the pass belongs to the logged-in user's warehouse.
private void requireWarehouse(
        VehiclePass pass,
        UUID warehouseId) {

    if (!belongsToWarehouse(pass, warehouseId)) {
        throw new ResourceNotFoundException(
                "Vehicle pass not found for this warehouse");
    }
}

// Find a vehicle pass by its ID.
private VehiclePass getPass(UUID id) {

    return vehiclePassRepository.findById(id)
            .orElseThrow(() ->
                    new ResourceNotFoundException(
                            "Vehicle pass not found"));
}

// Convert the vehicle pass and its related trip details into a response.
private VehiclePassResponse toResponse(
        VehiclePass pass,
        boolean includeQr) {

    ShipmentTrip trip = shipmentTripRepository
            .findById(pass.getShipmentTripId())
            .orElseThrow(() ->
                    new ResourceNotFoundException(
                            "Shipment trip not found"));

    DispatchAllocation allocation = dispatchAllocationRepository
            .findById(trip.getDispatchAllocationId())
            .orElseThrow(() ->
                    new ResourceNotFoundException(
                            "Dispatch allocation not found"));

    Vehicle vehicle = vehicleRepository
            .findById(trip.getVehicleId())
            .orElseThrow(() ->
                    new ResourceNotFoundException(
                            "Vehicle not found"));

    Driver driver = driverRepository
            .findById(trip.getDriverId())
            .orElseThrow(() ->
                    new ResourceNotFoundException(
                            "Driver not found"));

    String qr = includeQr && pass.getQrToken() != null
            ? qrDataUri("VPASS:" + pass.getQrToken())
            : null;

    return new VehiclePassResponse(
            pass.getPassId(),
            pass.getPassNumber(),
            trip.getShipmentTripId(),
            trip.getDispatchAllocationId(),
            allocation.getAgencyId(),
            trip.getVehicleId(),
            vehicle.getRegistrationNumber(),
            trip.getDriverId(),
            driver.getFullName(),
            driver.getContactNumber(),
            pass.getAgentId(),
            pass.getValidOn(),
            pass.getStatus(),
            pass.getIssuedBy(),
            pass.getIssuedAt(),
            pass.getVerifiedBy(),
            pass.getVerifiedAt(),
            qr,
            pass.getRejectionReason()
    );
}

// Generate a QR code image containing the secure vehicle pass token.
public static String qrDataUri(String content) {

    try {
        Map<EncodeHintType, Object> hints = new HashMap<>();
        hints.put(EncodeHintType.MARGIN, 1);

        BitMatrix matrix = new MultiFormatWriter().encode(
                content,
                BarcodeFormat.QR_CODE,
                280,
                280,
                hints
        );

        BufferedImage image = new BufferedImage(
                280,
                280,
                BufferedImage.TYPE_INT_RGB
        );

        for (int y = 0; y < 280; y++) {
            for (int x = 0; x < 280; x++) {
                image.setRGB(
                        x,
                        y,
                        matrix.get(x, y) ? 0xFF000000 : 0xFFFFFFFF
                );
                }
        }

        ByteArrayOutputStream output = new ByteArrayOutputStream();

        ImageIO.write(image, "PNG", output);

        return "data:image/png;base64,"
                + Base64.getEncoder().encodeToString(output.toByteArray());

    } catch (Exception ex) {
        throw new IllegalStateException(
                "Unable to generate vehicle pass QR code", ex);
    }
}

// Generate a unique readable vehicle pass number.
private String newPassNumber() {

    String suffix = UUID.randomUUID()
            .toString()
            .replace("-", "")
            .substring(0, PASS_NUMBER_SUFFIX_LENGTH)
            .toUpperCase();

    return PASS_NUMBER_PREFIX
            + AppTime.today().format(PASS_NUMBER_DATE)
            + "-"
            + suffix;
}

// Resolve the pickup date using trip time, warehouse slot, or today's date.
// The date is never allowed to be in the past.
private LocalDate resolveValidOn(
        ShipmentTrip trip,
        DispatchAllocation allocation) {

    OffsetDateTime pickupAt = trip.getExpectedPickupAt() != null
            ? trip.getExpectedPickupAt()
            : allocation.getPickupScheduledAt();

    LocalDate today = AppTime.today();

    if (pickupAt == null) {
        return today;
    }

    LocalDate pickupDate = AppTime.toBusinessDate(pickupAt);

    return pickupDate.isBefore(today) ? today : pickupDate;
}
}