package com.nexus.nexus_server.agency.service;

import com.nexus.nexus_server.agency.dto.AgentSummaryResponse;
import com.nexus.nexus_server.agency.dto.OutletSummaryResponse;
import com.nexus.nexus_server.agency.dto.StockItemResponse;
import com.nexus.nexus_server.agency.entity.AgencyManager;
import com.nexus.nexus_server.agency.repository.AgencyManagerRepository;
import com.nexus.nexus_server.agent.entity.Agent;
import com.nexus.nexus_server.agent.entity.OperationalArea;
import com.nexus.nexus_server.agent.entity.RetailOutlet;
import com.nexus.nexus_server.agent.repository.AgentRepository;
import com.nexus.nexus_server.agent.repository.OperationalAreaRepository;
import com.nexus.nexus_server.agent.repository.RetailOutletRepository;
import com.nexus.nexus_server.auth.entity.AppUser;
import com.nexus.nexus_server.common.enums.AccountStatus;
import com.nexus.nexus_server.common.enums.Role;
import com.nexus.nexus_server.product.entity.Product;
import com.nexus.nexus_server.product.repository.ProductRepository;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.warehouse.entity.AgencyInventory;
import com.nexus.nexus_server.warehouse.repository.AgencyInventoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AgencyLookupServiceTest {

    private static final UUID MANAGER_ID = UUID.randomUUID();
    private static final UUID MY_AGENCY = UUID.randomUUID();
    private static final UUID AREA_ID = UUID.randomUUID();

    @Mock private AgentRepository agentRepository;
    @Mock private OperationalAreaRepository operationalAreaRepository;
    @Mock private RetailOutletRepository retailOutletRepository;
    @Mock private AgencyInventoryRepository agencyInventoryRepository;
    @Mock private ProductRepository productRepository;
    @Mock private AgencyManagerRepository agencyManagerRepository;

    private AgencyLookupService service;

    @BeforeEach
    void setUp() {
        // Real AgencyContextService on a mocked repository, so "which agency am I" really runs
        service = new AgencyLookupService(agentRepository, operationalAreaRepository, retailOutletRepository,
                agencyInventoryRepository, productRepository, new AgencyContextService(agencyManagerRepository));
    }

    @Test
    void listAgents_activeOnly_dropsInactiveAndSortsByName() {
        givenManagerOfMyAgency();
        when(agentRepository.findByAgencyId(MY_AGENCY)).thenReturn(List.of(
                agent("Nimal", AccountStatus.ACTIVE),
                agent("Kamal", AccountStatus.INACTIVE),
                agent("Amal", AccountStatus.ACTIVE)));

        List<AgentSummaryResponse> agents = service.listAgents(true, manager());

        assertEquals(List.of("Amal", "Nimal"), agents.stream().map(AgentSummaryResponse::fullName).toList());
    }

    @Test
    void listOutlets_returnsShopsOfMyAreasWithAreaName() {
        givenManagerOfMyAgency();
        OperationalArea area = new OperationalArea();
        area.setAreaId(AREA_ID);
        area.setAgencyId(MY_AGENCY);
        area.setAreaName("Moratuwa");
        when(operationalAreaRepository.findByAgencyId(MY_AGENCY)).thenReturn(List.of(area));
        when(retailOutletRepository.findByAreaIdInOrderByOutletNameAsc(Set.of(AREA_ID)))
                .thenReturn(List.of(outlet("Lanka Stores", true), outlet("Closed Mart", false)));

        List<OutletSummaryResponse> all = service.listOutlets(false, manager());
        List<OutletSummaryResponse> activeOnly = service.listOutlets(true, manager());

        assertEquals(2, all.size());
        assertEquals("Moratuwa", all.get(0).areaName());
        assertEquals(List.of("Lanka Stores"), activeOnly.stream().map(OutletSummaryResponse::outletName).toList());
    }

    @Test
    void listOutlets_agencyWithoutAreas_returnsEmptyWithoutLoadingShops() {
        givenManagerOfMyAgency();
        when(operationalAreaRepository.findByAgencyId(MY_AGENCY)).thenReturn(List.of());

        assertTrue(service.listOutlets(false, manager()).isEmpty());
        verify(retailOutletRepository, never()).findByAreaIdInOrderByOutletNameAsc(any());
    }

    @Test
    void listStock_availableIsOnHandMinusReserved_andInStockOnlyFilters() {
        givenManagerOfMyAgency();
        Product soap = product("Soap");
        Product rice = product("Rice");
        when(agencyInventoryRepository.findByAgencyId(MY_AGENCY)).thenReturn(List.of(
                inventory(soap, 50, 10),
                inventory(rice, 20, 20)));   // nothing free
        when(productRepository.findAllById(any())).thenReturn(List.of(soap, rice));

        List<StockItemResponse> all = service.listStock(false, manager());
        List<StockItemResponse> inStock = service.listStock(true, manager());

        assertEquals(List.of("Rice", "Soap"), all.stream().map(StockItemResponse::productName).toList());
        assertEquals(40, all.get(1).availableQuantity());
        assertEquals(List.of("Soap"), inStock.stream().map(StockItemResponse::productName).toList());
    }

    @Test
    void listStock_userWithoutManagerProfile_throwsAccessDenied() {
        when(agencyManagerRepository.findById(MANAGER_ID)).thenReturn(Optional.empty());

        assertThrows(AccessDeniedException.class, () -> service.listStock(false, manager()));
        verifyNoInteractions(agencyInventoryRepository);
    }

    private void givenManagerOfMyAgency() {
        AgencyManager manager = new AgencyManager();
        manager.setUserId(MANAGER_ID);
        manager.setAgencyId(MY_AGENCY);
        when(agencyManagerRepository.findById(MANAGER_ID)).thenReturn(Optional.of(manager));
    }

    private CustomUserDetails manager() {
        AppUser user = new AppUser();
        user.setUserId(MANAGER_ID);
        user.setRole(Role.AGENCY_MANAGER);
        return new CustomUserDetails(user);
    }

    private Agent agent(String name, AccountStatus status) {
        AppUser user = new AppUser();
        user.setUserId(UUID.randomUUID());
        user.setFullName(name);
        user.setAccountStatus(status);
        Agent agent = new Agent();
        agent.setUserId(user.getUserId());
        agent.setUser(user);
        agent.setAgencyId(MY_AGENCY);
        agent.setEmployeeCode("AG-" + name);
        return agent;
    }

    private RetailOutlet outlet(String name, boolean active) {
        RetailOutlet outlet = new RetailOutlet();
        outlet.setOutletId(UUID.randomUUID());
        outlet.setAreaId(AREA_ID);
        outlet.setOutletName(name);
        outlet.setActive(active);
        return outlet;
    }

    private Product product(String name) {
        Product product = new Product();
        product.setProductId(UUID.randomUUID());
        product.setProductName(name);
        return product;
    }

    private AgencyInventory inventory(Product product, int onHand, int reserved) {
        AgencyInventory row = new AgencyInventory();
        row.setAgencyId(MY_AGENCY);
        row.setProductId(product.getProductId());
        row.setQuantityOnHand(onHand);
        row.setQuantityReserved(reserved);
        return row;
    }
}
