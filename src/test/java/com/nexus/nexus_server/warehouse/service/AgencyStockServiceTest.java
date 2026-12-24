package com.nexus.nexus_server.warehouse.service;

import com.nexus.nexus_server.common.exception.BadRequestException;
import com.nexus.nexus_server.warehouse.entity.AgencyInventory;
import com.nexus.nexus_server.warehouse.entity.AgencyStockMovement;
import com.nexus.nexus_server.warehouse.enums.StockMovementType;
import com.nexus.nexus_server.warehouse.repository.AgencyInventoryRepository;
import com.nexus.nexus_server.warehouse.repository.AgencyStockMovementRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AgencyStockServiceTest {

    private static final UUID AGENCY_ID = UUID.randomUUID();
    private static final UUID PRODUCT_ID = UUID.randomUUID();
    private static final UUID ALLOCATION_ID = UUID.randomUUID();
    private static final UUID USER_ID = UUID.randomUUID();

    @Mock private AgencyInventoryRepository agencyInventoryRepository;
    @Mock private AgencyStockMovementRepository agencyStockMovementRepository;

    @InjectMocks private AgencyStockService service;

    @Test
    void addStock_existingRow_increasesQuantityAndRecordsMovement() {
        AgencyInventory inventory = inventory(100);
        when(agencyInventoryRepository.findByAgencyIdAndProductId(AGENCY_ID, PRODUCT_ID))
                .thenReturn(Optional.of(inventory));

        int onHand = addFifty();

        assertEquals(150, onHand);
        ArgumentCaptor<AgencyStockMovement> movement = ArgumentCaptor.forClass(AgencyStockMovement.class);
        verify(agencyStockMovementRepository).save(movement.capture());
        assertEquals(StockMovementType.RECEIVED, movement.getValue().getMovementType());
        assertEquals(50, movement.getValue().getQuantity());
        assertEquals(ALLOCATION_ID, movement.getValue().getReferenceId());
    }

    @Test
    void addStock_firstDelivery_createsStockRow() {
        when(agencyInventoryRepository.findByAgencyIdAndProductId(AGENCY_ID, PRODUCT_ID))
                .thenReturn(Optional.empty());

        int onHand = addFifty();

        assertEquals(50, onHand);
        verify(agencyInventoryRepository).save(any(AgencyInventory.class));
    }

    @Test
    void addStock_zeroQuantity_throwsBadRequest() {
        assertThrows(BadRequestException.class, () -> service.addStock(
                AGENCY_ID, PRODUCT_ID, 0, AgencyStockService.REFERENCE_DISPATCH_ALLOCATION, ALLOCATION_ID, USER_ID));
        verifyNoInteractions(agencyStockMovementRepository);
    }

    private int addFifty() {
        return service.addStock(
                AGENCY_ID, PRODUCT_ID, 50, AgencyStockService.REFERENCE_DISPATCH_ALLOCATION, ALLOCATION_ID, USER_ID);
    }

    private AgencyInventory inventory(int onHand) {
        AgencyInventory inventory = new AgencyInventory();
        inventory.setAgencyId(AGENCY_ID);
        inventory.setProductId(PRODUCT_ID);
        inventory.setQuantityOnHand(onHand);
        inventory.setQuantityReserved(0);
        inventory.setReorderLevel(0);
        return inventory;
    }
}
