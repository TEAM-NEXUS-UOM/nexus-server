
package com.nexus.nexus_server.manufacturer.service;

import com.nexus.nexus_server.agency.dto.AgencyResponse;
import com.nexus.nexus_server.agency.dto.CreateAgencyRequest;
import com.nexus.nexus_server.agency.dto.UpdateAgencyRequest;
import com.nexus.nexus_server.agency.entity.Agency;
import com.nexus.nexus_server.common.exception.BadRequestException;
import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.common.exception.ResourceNotFoundException;
import com.nexus.nexus_server.manufacturer.repository.AgencyRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AgencyManagementService {

    private final AgencyRepository agencyRepository;

    @Transactional(readOnly = true)
    public List<AgencyResponse> getAllAgencies() {
        return agencyRepository.findAll()
                .stream()
                .sorted(Comparator.comparing(
                        Agency::getAgencyName,
                        String.CASE_INSENSITIVE_ORDER
                ))
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public AgencyResponse getAgencyById(UUID agencyId) {
        return toResponse(findAgency(agencyId));
    }

    @Transactional
    public AgencyResponse createAgency(
            CreateAgencyRequest request,
            UUID actorId
    ) {
        validateFields(
                request.agencyCode(),
                request.agencyName(),
                request.email(),
                request.contactNumber(),
                request.address(),
                request.latitude(),
                request.longitude()
        );

        String agencyCode = normalize(request.agencyCode());
        String email = normalizeEmail(request.email());

        if (agencyRepository.existsByAgencyCodeIgnoreCase(agencyCode)) {
            throw new ConflictException("Agency code already exists.");
        }

        if (email != null && agencyRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Agency email already exists.");
        }

        Agency agency = new Agency();

        agency.setAgencyCode(agencyCode);
        agency.setAgencyName(normalize(request.agencyName()));
        agency.setEmail(email);
        agency.setContactNumber(normalize(request.contactNumber()));
        agency.setAddress(normalize(request.address()));
        agency.setLatitude(request.latitude());
        agency.setLongitude(request.longitude());
        agency.setActive(true);
        agency.setCreatedBy(actorId);

        return toResponse(agencyRepository.save(agency));
    }

    @Transactional
    public AgencyResponse updateAgency(
            UUID agencyId,
            UpdateAgencyRequest request
    ) {
        Agency agency = findAgency(agencyId);

        validateFields(
                request.agencyCode(),
                request.agencyName(),
                request.email(),
                request.contactNumber(),
                request.address(),
                request.latitude(),
                request.longitude()
        );

        String agencyCode = normalize(request.agencyCode());
        String email = normalizeEmail(request.email());

        if (agencyRepository.existsByAgencyCodeIgnoreCaseAndAgencyIdNot(
                agencyCode, agencyId
        )) {
            throw new ConflictException("Agency code already exists.");
        }

        if (email != null &&
                agencyRepository.existsByEmailIgnoreCaseAndAgencyIdNot(
                        email, agencyId
                )) {
            throw new ConflictException("Agency email already exists.");
        }

        agency.setAgencyCode(agencyCode);
        agency.setAgencyName(normalize(request.agencyName()));
        agency.setEmail(email);
        agency.setContactNumber(normalize(request.contactNumber()));
        agency.setAddress(normalize(request.address()));
        agency.setLatitude(request.latitude());
        agency.setLongitude(request.longitude());

        return toResponse(agencyRepository.save(agency));
    }

    @Transactional
    public AgencyResponse deactivateAgency(
            UUID agencyId,
            UUID actorId
    ) {
        Agency agency = findAgency(agencyId);

        if (!agency.isActive()) {
            throw new ConflictException("Agency is already inactive.");
        }

        agency.setActive(false);
        agency.setDeactivatedAt(OffsetDateTime.now());
        agency.setDeactivatedBy(actorId);

        return toResponse(agencyRepository.save(agency));
    }

    @Transactional
    public AgencyResponse reactivateAgency(UUID agencyId) {
        Agency agency = findAgency(agencyId);

        if (agency.isActive()) {
            throw new ConflictException("Agency is already active.");
        }

        agency.setActive(true);
        agency.setDeactivatedAt(null);
        agency.setDeactivatedBy(null);

        return toResponse(agencyRepository.save(agency));
    }

    private Agency findAgency(UUID agencyId) {
        return agencyRepository.findById(agencyId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Agency not found.")
                );
    }

    private void validateFields(
            String agencyCode,
            String agencyName,
            String email,
            String contactNumber,
            String address,
            BigDecimal latitude,
            BigDecimal longitude
    ) {
        if (agencyCode == null || agencyCode.isBlank()) {
            throw new BadRequestException("Agency code is required.");
        }

        if (agencyCode.trim().length() > 20) {
            throw new BadRequestException(
                    "Agency code cannot exceed 20 characters."
            );
        }

        if (agencyName == null || agencyName.isBlank()) {
            throw new BadRequestException("Agency name is required.");
        }

        if (agencyName.trim().length() > 150) {
            throw new BadRequestException(
                    "Agency name cannot exceed 150 characters."
            );
        }

        if (email != null && !email.isBlank()) {
            if (email.trim().length() > 150 ||
                    !email.trim().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
                throw new BadRequestException(
                        "Please provide a valid email address."
                );
            }
        }

        if (contactNumber == null || contactNumber.isBlank()) {
            throw new BadRequestException("Contact number is required.");
        }

        if (contactNumber.trim().length() > 20) {
            throw new BadRequestException(
                    "Contact number cannot exceed 20 characters."
            );
        }

        if (address == null || address.isBlank()) {
            throw new BadRequestException("Address is required.");
        }

        validateCoordinates(latitude, longitude);
    }

    private void validateCoordinates(
            BigDecimal latitude,
            BigDecimal longitude
    ) {
        if ((latitude == null) != (longitude == null)) {
            throw new BadRequestException(
                    "Latitude and longitude must both be provided."
            );
        }

        if (latitude != null) {
            if (latitude.compareTo(BigDecimal.valueOf(-90)) < 0 ||
                    latitude.compareTo(BigDecimal.valueOf(90)) > 0) {
                throw new BadRequestException("Invalid latitude.");
            }

            if (longitude.compareTo(BigDecimal.valueOf(-180)) < 0 ||
                    longitude.compareTo(BigDecimal.valueOf(180)) > 0) {
                throw new BadRequestException("Invalid longitude.");
            }
        }
    }

    private String normalize(String value) {
        return value.trim();
    }

    private String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }

        return email.trim().toLowerCase(Locale.ROOT);
    }

    private AgencyResponse toResponse(Agency agency) {
        return new AgencyResponse(
                agency.getAgencyId(),
                agency.getAgencyCode(),
                agency.getAgencyName(),
                agency.getEmail(),
                agency.getContactNumber(),
                agency.getAddress(),
                agency.getLatitude(),
                agency.getLongitude(),
                agency.isActive(),
                agency.getCreatedAt(),
                agency.getUpdatedAt(),
                agency.getCreatedBy(),
                agency.getDeactivatedAt(),
                agency.getDeactivatedBy()
        );
    }
}
