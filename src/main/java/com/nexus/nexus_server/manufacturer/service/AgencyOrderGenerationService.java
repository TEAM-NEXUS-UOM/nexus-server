package com.nexus.nexus_server.manufacturer.service;

import com.nexus.nexus_server.manufacturer.dto.response.GenerateAgencyOrdersResponse;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrder;
import com.nexus.nexus_server.manufacturer.entity.AgencyOrderItem;
import com.nexus.nexus_server.manufacturer.entity.SapReport;
import com.nexus.nexus_server.manufacturer.entity.SapReportItem;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderItemRepository;
import com.nexus.nexus_server.manufacturer.repository.AgencyOrderRepository;
import com.nexus.nexus_server.manufacturer.repository.SapReportRepository;
import com.nexus.nexus_server.security.CustomUserDetails;

import com.nexus.nexus_server.common.exception.ConflictException;
import com.nexus.nexus_server.common.exception.ResourceNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class AgencyOrderGenerationService {

    private final SapReportRepository sapReportRepository;
    private final AgencyOrderRepository agencyOrderRepository;
    private final AgencyOrderItemRepository agencyOrderItemRepository;

    public AgencyOrderGenerationService(
            SapReportRepository sapReportRepository,
            AgencyOrderRepository agencyOrderRepository,
            AgencyOrderItemRepository agencyOrderItemRepository
    ) {
        this.sapReportRepository = sapReportRepository;
        this.agencyOrderRepository = agencyOrderRepository;
        this.agencyOrderItemRepository = agencyOrderItemRepository;
    }

    @Transactional
    public GenerateAgencyOrdersResponse generateOrders(
            UUID reportId,
            CustomUserDetails user
    ) {

        // 1. Find the SAP report
        SapReport sapReport = sapReportRepository.findById(reportId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "SAP report not found: " + reportId
                        )
                );

        // 2. Check whether the report contains items
        List<SapReportItem> reportItems = sapReport.getItems();

        if (reportItems == null || reportItems.isEmpty()) {
            throw new ConflictException(
                    "Cannot generate agency orders because this SAP report has no items."
            );
        }

        // 3. Prevent duplicate order generation
        List<AgencyOrder> existingOrders =
                agencyOrderRepository.findBySapReport_ReportId(reportId);

        if (!existingOrders.isEmpty()) {
            throw new ConflictException(
                    "Agency orders have already been generated for this SAP report."
            );
        }

        // 4. Group SAP report items by agency
        Map<UUID, List<SapReportItem>> itemsByAgency = new LinkedHashMap<>();

        reportItems.forEach(item -> {
            UUID agencyId = item.getAgency().getAgencyId();

            itemsByAgency
                    .computeIfAbsent(agencyId, key -> new ArrayList<>())
                    .add(item);
        });

        List<AgencyOrder> generatedOrders = new ArrayList<>();
        List<AgencyOrderItem> generatedItems = new ArrayList<>();

        // 5. Create one DRAFT order per agency
        for (List<SapReportItem> agencyItems : itemsByAgency.values()) {

            SapReportItem firstItem = agencyItems.get(0);

            AgencyOrder agencyOrder = new AgencyOrder();

            agencyOrder.setSapReport(sapReport);
            agencyOrder.setAgency(firstItem.getAgency());
            agencyOrder.setCreatedBy(user.getUserId());
            agencyOrder.setStatus("DRAFT");

            // Save the parent order first to obtain its generated ID
            AgencyOrder savedOrder =
                    agencyOrderRepository.save(agencyOrder);

            generatedOrders.add(savedOrder);

            // 6. Create order items for this agency
            for (SapReportItem reportItem : agencyItems) {

                AgencyOrderItem orderItem = new AgencyOrderItem();

                orderItem.setAgencyOrder(savedOrder);
                orderItem.setProduct(reportItem.getProduct());
                orderItem.setRequestedQty(reportItem.getQuantity());

                // Do not set allocatedQty.
                // It belongs to the Warehouse Admin allocation process.

                generatedItems.add(orderItem);
            }
        }

        // 7. Save all generated order items
        agencyOrderItemRepository.saveAll(generatedItems);

        // 8. Return generation summary
        return new GenerateAgencyOrdersResponse(
                reportId,
                generatedOrders.size(),
                generatedItems.size(),
                "DRAFT"
        );
    }
}