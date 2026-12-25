
package com.nexus.nexus_server.manufacturer.service;

import com.nexus.nexus_server.manufacturer.dto.response.SapReportItemResponse;
import com.nexus.nexus_server.manufacturer.dto.response.SapReportResponse;
import com.nexus.nexus_server.manufacturer.entity.SapReport;
import com.nexus.nexus_server.manufacturer.entity.SapReportItem;
import com.nexus.nexus_server.manufacturer.repository.SapReportRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class SapReportQueryService {

    private final SapReportRepository sapReportRepository;

    public SapReportQueryService(SapReportRepository sapReportRepository) {
        this.sapReportRepository = sapReportRepository;
    }

    public List<SapReportResponse> getAllReports() {
        return sapReportRepository.findAllByOrderByUploadedAtDesc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private SapReportResponse toResponse(SapReport report) {
        List<SapReportItemResponse> items = report.getItems()
                .stream()
                .map(this::toItemResponse)
                .toList();

        return new SapReportResponse(
                report.getReportId(),
                report.getFileName(),
                report.getReportDate(),
                report.getStatus(),
                report.getUploadedAt(),
                report.getUpdatedAt(),
                items
        );
    }

    private SapReportItemResponse toItemResponse(SapReportItem item) {
        return new SapReportItemResponse(
                item.getReportItemId(),
                item.getAgency().getAgencyId(),
                item.getAgency().getAgencyName(),
                item.getProduct().getProductId(),
                item.getProduct().getProductName(),
                item.getQuantity(),
                item.getDuePayment()
        );
    }
}
