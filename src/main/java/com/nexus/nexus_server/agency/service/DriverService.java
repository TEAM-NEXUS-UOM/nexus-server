package com.nexus.nexus_server.agency.service;

import com.nexus.nexus_server.agency.dto.CreateDriverRequest;
import com.nexus.nexus_server.agency.dto.DriverResponse;
import com.nexus.nexus_server.agency.dto.UpdateDriverRequest;
import com.nexus.nexus_server.agency.entity.Driver;
import com.nexus.nexus_server.agency.mapper.FleetMapper;
import com.nexus.nexus_server.agency.repository.DriverRepository;
import com.nexus.nexus_server.common.exception.BadRequestException;
import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.common.exception.ResourceNotFoundException;
import com.nexus.nexus_server.common.util.AppTime;
import com.nexus.nexus_server.security.CustomUserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** The agency's drivers. Drivers have no login; they are staff records only. */
@Service
public class DriverService {

    private final DriverRepository driverRepository;
    private final AgencyContextService agencyContextService;

    public DriverService(DriverRepository driverRepository, AgencyContextService agencyContextService) {
        this.driverRepository = driverRepository;
        this.agencyContextService = agencyContextService;
    }

    /** All drivers of the manager's agency, or only active / inactive ones when {@code active} is given. */
    @Transactional(readOnly = true)
    public List<DriverResponse> listDrivers(Boolean active, CustomUserDetails user) {
        UUID agencyId = agencyContextService.getManagerAgencyId(user);
        List<Driver> drivers = (active == null)
                ? driverRepository.findByAgencyIdOrderByFullNameAsc(agencyId)
                : driverRepository.findByAgencyIdAndActive(agencyId, active);
        return drivers.stream().map(FleetMapper::toResponse).toList();
    }

    /** Adds a driver to the manager's agency. NIC and licence number must be unique. */
    @Transactional
    public DriverResponse createDriver(CreateDriverRequest request, CustomUserDetails user) {
        UUID agencyId = agencyContextService.getManagerAgencyId(user);
        String nic = request.nic().trim().toUpperCase();
        String licenceNumber = request.licenceNumber().trim();

        if (driverRepository.existsDriverByNic(nic)) {
            throw new ConflictException("A driver with NIC " + nic + " already exists");
        }
        requireLicenceNumberFree(licenceNumber);

        Driver driver = new Driver();
        driver.setAgencyId(agencyId);
        driver.setFullName(request.fullName().trim());
        driver.setNic(nic);
        driver.setContactNumber(request.contactNumber().trim());
        driver.setAddress(request.address());
        driver.setLicenceNumber(licenceNumber);
        driver.setLicenceExpiryDate(request.licenceExpiryDate());
        driver.setActive(true);

        return FleetMapper.toResponse(driverRepository.save(driver));
    }

    /** Changes only the fields that were sent. Sending active=false deactivates the driver. */
    @Transactional
    public DriverResponse updateDriver(UUID driverId, UpdateDriverRequest request, CustomUserDetails user) {
        UUID agencyId = agencyContextService.getManagerAgencyId(user);
        Driver driver = driverRepository.findById(driverId)
                .orElseThrow(() -> new ResourceNotFoundException("Driver not found"));
        agencyContextService.requireSameAgency(driver.getAgencyId(), agencyId, "Driver");

        if (request.fullName() != null) {
            driver.setFullName(requireText(request.fullName(), "fullName"));
        }
        if (request.contactNumber() != null) {
            driver.setContactNumber(request.contactNumber().trim());
        }
        if (request.address() != null) {
            driver.setAddress(request.address());
        }
        if (request.licenceNumber() != null) {
            String licenceNumber = requireText(request.licenceNumber(), "licenceNumber");
            if (!licenceNumber.equals(driver.getLicenceNumber())) {
                requireLicenceNumberFree(licenceNumber);
                driver.setLicenceNumber(licenceNumber);
            }
        }
        if (request.licenceExpiryDate() != null) {
            requireNotExpired(request.licenceExpiryDate());
            driver.setLicenceExpiryDate(request.licenceExpiryDate());
        }
        if (request.active() != null) {
            driver.setActive(request.active());
        }
        // Saved automatically at the end of the transaction (dirty checking)
        return FleetMapper.toResponse(driver);
    }

    private void requireLicenceNumberFree(String licenceNumber) {
        if (driverRepository.existsDriverByLicenceNumber(licenceNumber)) {
            throw new ConflictException("A driver with licence number " + licenceNumber + " already exists");
        }
    }

    private void requireNotExpired(LocalDate licenceExpiryDate) {
        if (!licenceExpiryDate.isAfter(AppTime.today())) {
            throw new BadRequestException("licenceExpiryDate must be in the future");
        }
    }

    /** A sent text field cannot be blank. */
    private String requireText(String value, String fieldName) {
        if (value.isBlank()) {
            throw new BadRequestException(fieldName + " cannot be blank");
        }
        return value.trim();
    }
}
