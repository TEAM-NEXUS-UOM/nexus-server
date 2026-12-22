package com.nexus.nexus_server.agent.service;

import com.nexus.nexus_server.agent.dto.AgentDayShiftResponse;
import com.nexus.nexus_server.agent.dto.ShiftCheckInRequest;
import com.nexus.nexus_server.agent.dto.ShiftCheckOutRequest;
import com.nexus.nexus_server.agent.entity.AgentDayShift;
import com.nexus.nexus_server.agent.repository.AgentDayShiftRepository;
import com.nexus.nexus_server.auth.entity.AppUser;
import com.nexus.nexus_server.common.enums.Role;
import com.nexus.nexus_server.common.exception.BadRequestException;
import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.common.exception.ResourceNotFoundException;
import com.nexus.nexus_server.security.CustomUserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AgentDayShiftServiceTest {

    private static final UUID AGENT_ID = UUID.fromString("00000000-0000-0000-0000-000000000006");
    private static final LocalDate SHIFT_DATE = LocalDate.of(2026, 12, 20);
    // 08:00 in Sri Lanka
    private static final OffsetDateTime CHECK_IN_AT =
            OffsetDateTime.of(2026, 12, 20, 8, 0, 0, 0, ZoneOffset.ofHoursMinutes(5, 30));

    @Mock
    private AgentDayShiftRepository agentDayShiftRepository;

    private AgentDayShiftService service;

    @BeforeEach
    void setUp() {
        service = new AgentDayShiftService(agentDayShiftRepository);
    }

    // ---------- check-in ----------

    @Test
    void checkIn_createsShift() {
        when(agentDayShiftRepository.existsByAgentIdAndShiftDate(AGENT_ID, SHIFT_DATE)).thenReturn(false);
        when(agentDayShiftRepository.saveAndFlush(any(AgentDayShift.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ShiftCheckInRequest request = new ShiftCheckInRequest(
                SHIFT_DATE, CHECK_IN_AT, new BigDecimal("7.209400"), new BigDecimal("79.838400"));

        AgentDayShiftResponse response = service.checkIn(request, user(Role.AGENT));

        assertThat(response.agentId()).isEqualTo(AGENT_ID);
        assertThat(response.shiftDate()).isEqualTo(SHIFT_DATE);
        assertThat(response.checkInAt()).isEqualTo(CHECK_IN_AT);
        assertThat(response.checkOutAt()).isNull();
    }

    @Test
    void checkIn_usesSriLankaDate_whenClientSendsUtcTime() {
        // 2026-12-19 20:00 UTC is 2026-12-20 01:30 in Sri Lanka
        OffsetDateTime utcTime = OffsetDateTime.of(2026, 12, 19, 20, 0, 0, 0, ZoneOffset.UTC);
        when(agentDayShiftRepository.existsByAgentIdAndShiftDate(AGENT_ID, SHIFT_DATE)).thenReturn(false);
        when(agentDayShiftRepository.saveAndFlush(any(AgentDayShift.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AgentDayShiftResponse response = service.checkIn(
                new ShiftCheckInRequest(null, utcTime, null, null), user(Role.AGENT));

        assertThat(response.shiftDate()).isEqualTo(SHIFT_DATE);
    }

    @Test
    void checkIn_twice_throwsConflict() {
        when(agentDayShiftRepository.existsByAgentIdAndShiftDate(AGENT_ID, SHIFT_DATE)).thenReturn(true);

        assertThatThrownBy(() -> service.checkIn(
                new ShiftCheckInRequest(SHIFT_DATE, CHECK_IN_AT, null, null), user(Role.AGENT)))
                .isInstanceOf(ConflictException.class);

        verify(agentDayShiftRepository, never()).saveAndFlush(any());
    }

    @Test
    void checkIn_simultaneousRequests_throwsConflict() {
        when(agentDayShiftRepository.existsByAgentIdAndShiftDate(AGENT_ID, SHIFT_DATE)).thenReturn(false);
        when(agentDayShiftRepository.saveAndFlush(any(AgentDayShift.class)))
                .thenThrow(new DataIntegrityViolationException("uq_agent_day_shift_date"));

        assertThatThrownBy(() -> service.checkIn(
                new ShiftCheckInRequest(SHIFT_DATE, CHECK_IN_AT, null, null), user(Role.AGENT)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void checkIn_onlyLatitude_throwsBadRequest() {
        assertThatThrownBy(() -> service.checkIn(
                new ShiftCheckInRequest(SHIFT_DATE, CHECK_IN_AT, new BigDecimal("7.2"), null), user(Role.AGENT)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void checkIn_notAnAgent_throwsAccessDenied() {
        assertThatThrownBy(() -> service.checkIn(null, user(Role.AGENCY_MANAGER)))
                .isInstanceOf(AccessDeniedException.class);
    }

    // ---------- check-out ----------

    @Test
    void checkOut_withoutCheckIn_throwsNotFound() {
        when(agentDayShiftRepository.findByAgentIdAndShiftDate(AGENT_ID, SHIFT_DATE)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.checkOut(
                new ShiftCheckOutRequest(SHIFT_DATE, CHECK_IN_AT.plusHours(8), null, null), user(Role.AGENT)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void checkOut_beforeCheckIn_throwsBadRequest() {
        when(agentDayShiftRepository.findByAgentIdAndShiftDate(AGENT_ID, SHIFT_DATE))
                .thenReturn(Optional.of(existingShift(null)));

        assertThatThrownBy(() -> service.checkOut(
                new ShiftCheckOutRequest(SHIFT_DATE, CHECK_IN_AT.minusHours(1), null, null), user(Role.AGENT)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void checkOut_twice_throwsConflict() {
        when(agentDayShiftRepository.findByAgentIdAndShiftDate(AGENT_ID, SHIFT_DATE))
                .thenReturn(Optional.of(existingShift(CHECK_IN_AT.plusHours(8))));

        assertThatThrownBy(() -> service.checkOut(
                new ShiftCheckOutRequest(SHIFT_DATE, CHECK_IN_AT.plusHours(9), null, null), user(Role.AGENT)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void checkOut_setsCheckOutTime() {
        when(agentDayShiftRepository.findByAgentIdAndShiftDate(AGENT_ID, SHIFT_DATE))
                .thenReturn(Optional.of(existingShift(null)));
        when(agentDayShiftRepository.save(any(AgentDayShift.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        OffsetDateTime checkOutAt = CHECK_IN_AT.plusHours(8);
        AgentDayShiftResponse response = service.checkOut(
                new ShiftCheckOutRequest(SHIFT_DATE, checkOutAt, null, null), user(Role.AGENT));

        assertThat(response.checkOutAt()).isEqualTo(checkOutAt);
    }

    // ---------- helpers ----------

    private CustomUserDetails user(Role role) {
        AppUser appUser = new AppUser();
        appUser.setUserId(AGENT_ID);
        appUser.setRole(role);
        return new CustomUserDetails(appUser);
    }

    private AgentDayShift existingShift(OffsetDateTime checkOutAt) {
        AgentDayShift shift = new AgentDayShift();
        shift.setShiftId(UUID.randomUUID());
        shift.setAgentId(AGENT_ID);
        shift.setShiftDate(SHIFT_DATE);
        shift.setCheckInAt(CHECK_IN_AT);
        shift.setCheckOutAt(checkOutAt);
        return shift;
    }
}
