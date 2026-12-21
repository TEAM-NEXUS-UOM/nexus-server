package com.nexus.nexus_server.agency.service;

import com.nexus.nexus_server.agency.dto.AllocationReviewResponse;
import com.nexus.nexus_server.agency.dto.ReviewAllocationRequest;
import com.nexus.nexus_server.agency.entity.AgencyManager;
import com.nexus.nexus_server.agency.entity.DispatchReview;
import com.nexus.nexus_server.agency.enums.ReviewOutcome;
import com.nexus.nexus_server.agency.repository.AgencyManagerRepository;
import com.nexus.nexus_server.agency.repository.DispatchReviewRepository;
import com.nexus.nexus_server.auth.entity.AppUser;
import com.nexus.nexus_server.common.enums.Role;
import com.nexus.nexus_server.common.exception.BadRequestException;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderItemRepository;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.shipment.repository.ShipmentTripRepository;
import com.nexus.nexus_server.warehouse.entity.DispatchAllocation;
import com.nexus.nexus_server.warehouse.enums.DispatchAllocationStatus;
import com.nexus.nexus_server.warehouse.repository.DispatchAllocationItemRepository;
import com.nexus.nexus_server.warehouse.repository.DispatchAllocationRepository;
import com.nexus.nexus_server.warehouse.repository.DispatchScheduleRepository;
import com.nexus.nexus_server.warehouse.service.DispatchAllocationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AgencyAllocationServiceTest {

    private static final UUID MANAGER_ID = UUID.randomUUID();
    private static final UUID MY_AGENCY = UUID.randomUUID();
    private static final UUID ALLOCATION_ID = UUID.randomUUID();

    @Mock private DispatchAllocationRepository dispatchAllocationRepository;
    @Mock private DispatchAllocationItemRepository dispatchAllocationItemRepository;
    @Mock private DispatchScheduleRepository dispatchScheduleRepository;
    @Mock private AgencyOrderItemRepository agencyOrderItemRepository;
    @Mock private ShipmentTripRepository shipmentTripRepository;
    @Mock private DispatchReviewRepository dispatchReviewRepository;
    @Mock private DispatchAllocationService dispatchAllocationService;
    @Mock private AgencyManagerRepository agencyManagerRepository;

    private AgencyAllocationService service;

    @BeforeEach
    void setUp() {
        service = new AgencyAllocationService(dispatchAllocationRepository, dispatchAllocationItemRepository,
                dispatchScheduleRepository, agencyOrderItemRepository, shipmentTripRepository,
                dispatchReviewRepository, dispatchAllocationService, new AgencyContextService(agencyManagerRepository));
        AgencyManager manager = new AgencyManager();
        manager.setUserId(MANAGER_ID);
        manager.setAgencyId(MY_AGENCY);
        when(agencyManagerRepository.findById(MANAGER_ID)).thenReturn(Optional.of(manager));
    }

    @Test
    void reviewAllocation_accepted_asksWarehouseToAcceptAndSavesReview() {
        when(dispatchAllocationRepository.findById(ALLOCATION_ID)).thenReturn(Optional.of(allocation(MY_AGENCY)));

        AllocationReviewResponse response = service.reviewAllocation(ALLOCATION_ID,
                new ReviewAllocationRequest(ReviewOutcome.ACCEPTED, null), manager());

        verify(dispatchAllocationService).applyAgencyReview(ALLOCATION_ID, DispatchAllocationStatus.ACCEPTED);
        verify(dispatchReviewRepository).save(any(DispatchReview.class));
        assertEquals(ReviewOutcome.ACCEPTED, response.outcome());
    }

    @Test
    void reviewAllocation_rejectedWithoutComments_throwsBadRequest() {
        when(dispatchAllocationRepository.findById(ALLOCATION_ID)).thenReturn(Optional.of(allocation(MY_AGENCY)));

        assertThrows(BadRequestException.class, () -> service.reviewAllocation(ALLOCATION_ID,
                new ReviewAllocationRequest(ReviewOutcome.REJECTED, " "), manager()));
        verifyNoInteractions(dispatchAllocationService, dispatchReviewRepository);
    }

    @Test
    void reviewAllocation_allocationOfAnotherAgency_throwsAccessDenied() {
        when(dispatchAllocationRepository.findById(ALLOCATION_ID))
                .thenReturn(Optional.of(allocation(UUID.randomUUID())));

        assertThrows(AccessDeniedException.class, () -> service.reviewAllocation(ALLOCATION_ID,
                new ReviewAllocationRequest(ReviewOutcome.ACCEPTED, null), manager()));
    }

    private DispatchAllocation allocation(UUID agencyId) {
        DispatchAllocation allocation = new DispatchAllocation();
        allocation.setDispatchAllocationId(ALLOCATION_ID);
        allocation.setAgencyId(agencyId);
        allocation.setStatus(DispatchAllocationStatus.PENDING);
        return allocation;
    }

    private CustomUserDetails manager() {
        AppUser user = new AppUser();
        user.setUserId(MANAGER_ID);
        user.setRole(Role.AGENCY_MANAGER);
        return new CustomUserDetails(user);
    }
}
