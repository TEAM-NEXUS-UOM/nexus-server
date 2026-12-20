package com.nexus.nexus_server.agent.service;

import com.nexus.nexus_server.agent.dto.AgentDayShiftResponse;
import com.nexus.nexus_server.agent.dto.ShiftCheckInRequest;
import com.nexus.nexus_server.agent.dto.ShiftCheckOutRequest;
import com.nexus.nexus_server.agent.entity.AgentDayShift;
import com.nexus.nexus_server.agent.repository.AgentDayShiftRepository;
import com.nexus.nexus_server.common.enums.Role;
import com.nexus.nexus_server.common.exception.BadRequestException;
import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.common.exception.ResourceNotFoundException;
import com.nexus.nexus_server.common.util.AppTime;
import com.nexus.nexus_server.security.CustomUserDetails;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Service
public class AgentDayShiftService {

    private final AgentDayShiftRepository agentDayShiftRepository;

    public AgentDayShiftService(AgentDayShiftRepository agentDayShiftRepository) {
        this.agentDayShiftRepository = agentDayShiftRepository;
    }

    @Transactional
    public AgentDayShiftResponse checkIn(
            ShiftCheckInRequest request,
            CustomUserDetails userDetails
    ) {
        UUID agentId = requireAgentUserId(userDetails);

        OffsetDateTime checkInAt = (request != null && request.checkInAt() != null)
                ? request.checkInAt()
                : AppTime.now();

        LocalDate shiftDate = (request != null && request.shiftDate() != null)
                ? request.shiftDate()
                : AppTime.toBusinessDate(checkInAt);

        BigDecimal lat = request != null ? request.checkInLat() : null;
        BigDecimal lng = request != null ? request.checkInLng() : null;
        validateCoordinatesPair(lat, lng, "check-in");

        if (agentDayShiftRepository.existsByAgentIdAndShiftDate(agentId, shiftDate)) {
            throw new ConflictException(
                    "Agent has already checked in for " + shiftDate
            );
        }

        AgentDayShift shift = new AgentDayShift();
        shift.setAgentId(agentId);
        shift.setShiftDate(shiftDate);
        shift.setCheckInAt(checkInAt);
        shift.setCheckInLat(lat);
        shift.setCheckInLng(lng);

        // saveAndFlush so a duplicate check-in from two simultaneous requests
        // hits the (agent_id, shift_date) unique constraint here, not at commit.
        AgentDayShift saved;
        try {
            saved = agentDayShiftRepository.saveAndFlush(shift);
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException(
                    "Agent has already checked in for " + shiftDate
            );
        }
        return toResponse(saved);
    }

    @Transactional
    public AgentDayShiftResponse checkOut(
            ShiftCheckOutRequest request,
            CustomUserDetails userDetails
    ) {
        UUID agentId = requireAgentUserId(userDetails);

        OffsetDateTime checkOutAt = (request != null && request.checkOutAt() != null)
                ? request.checkOutAt()
                : AppTime.now();

        LocalDate shiftDate = (request != null && request.shiftDate() != null)
                ? request.shiftDate()
                : AppTime.toBusinessDate(checkOutAt);

        BigDecimal lat = request != null ? request.checkOutLat() : null;
        BigDecimal lng = request != null ? request.checkOutLng() : null;
        validateCoordinatesPair(lat, lng, "check-out");

        AgentDayShift shift = agentDayShiftRepository
                .findByAgentIdAndShiftDate(agentId, shiftDate)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No check-in shift found for " + shiftDate + ". Please check in first."
                ));

        if (shift.getCheckOutAt() != null) {
            throw new ConflictException(
                    "Agent has already checked out for " + shiftDate
            );
        }

        if (checkOutAt.isBefore(shift.getCheckInAt())) {
            throw new BadRequestException(
                    "Check-out time cannot be before check-in time"
            );
        }

        shift.setCheckOutAt(checkOutAt);
        shift.setCheckOutLat(lat);
        shift.setCheckOutLng(lng);

        AgentDayShift saved = agentDayShiftRepository.save(shift);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public AgentDayShiftResponse getTodayShift(CustomUserDetails userDetails) {
        UUID agentId = requireAgentUserId(userDetails);
        LocalDate today = AppTime.today();

        AgentDayShift shift = agentDayShiftRepository
                .findByAgentIdAndShiftDate(agentId, today)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No shift found for today (" + today + ")"
                ));

        return toResponse(shift);
    }

    private UUID requireAgentUserId(CustomUserDetails userDetails) {
        if (userDetails == null || userDetails.getUser().getRole() != Role.AGENT) {
            throw new AccessDeniedException("Only agents can manage day shifts");
        }
        return userDetails.getUserId();
    }

    private void validateCoordinatesPair(BigDecimal lat, BigDecimal lng, String phase) {
        if ((lat == null) != (lng == null)) {
            throw new BadRequestException(
                    "Both latitude and longitude must be provided together for " + phase
            );
        }
    }

    private AgentDayShiftResponse toResponse(AgentDayShift shift) {
        return new AgentDayShiftResponse(
                shift.getShiftId(),
                shift.getAgentId(),
                shift.getShiftDate(),
                shift.getCheckInAt(),
                shift.getCheckOutAt(),
                shift.getCheckInLat(),
                shift.getCheckInLng(),
                shift.getCheckOutLat(),
                shift.getCheckOutLng()
        );
    }
}
