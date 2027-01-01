
package com.nexus.nexus_server.manufacturer.controller;

import com.nexus.nexus_server.manufacturer.dto.request.SapReportImportRequest;
import com.nexus.nexus_server.manufacturer.dto.response.GenerateAgencyOrdersResponse;
import com.nexus.nexus_server.manufacturer.dto.response.SapReportImportResponse;
import com.nexus.nexus_server.manufacturer.dto.response.SapReportResponse;
import com.nexus.nexus_server.manufacturer.service.AgencyOrderConfirmationService;
import com.nexus.nexus_server.manufacturer.service.AgencyOrderGenerationService;
import com.nexus.nexus_server.manufacturer.service.SapReportImportService;
import com.nexus.nexus_server.manufacturer.service.SapReportQueryService;
import com.nexus.nexus_server.security.CustomUserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SapReportControllerTest {

    @Mock
    private SapReportImportService sapReportImportService;

    @Mock
    private AgencyOrderGenerationService agencyOrderGenerationService;

    @Mock
    private SapReportQueryService sapReportQueryService;

    @Mock
    private AgencyOrderConfirmationService agencyOrderConfirmationService;

    @Mock
    private CustomUserDetails user;

    private SapReportController controller;

    @BeforeEach
    void setUp() {
        controller = new SapReportController(
                sapReportImportService,
                agencyOrderGenerationService,
                sapReportQueryService,
                agencyOrderConfirmationService
        );
    }

    @Test
    void getAllReports_returnsReportsFromQueryService() {

        SapReportResponse report = new SapReportResponse(
                UUID.randomUUID(),
                "sap-report.xlsx",
                LocalDate.of(2026, 12, 26),
                "PENDING",
                null,
                null,
                List.of()
        );

        List<SapReportResponse> expectedReports = List.of(report);

        when(sapReportQueryService.getAllReports())
                .thenReturn(expectedReports);

        List<SapReportResponse> actualReports =
                controller.getAllReports();

        assertSame(expectedReports, actualReports);

        verify(sapReportQueryService).getAllReports();
    }

    @Test
    void importReport_delegatesRequestAndUserToImportService() {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "sap-report.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                new byte[]{1, 2, 3}
        );

        SapReportImportRequest request = new SapReportImportRequest(
                file,
                LocalDate.of(2026, 12, 26)
        );

        SapReportImportResponse expectedResponse =
                new SapReportImportResponse(
                        UUID.randomUUID(),
                        "sap-report.xlsx",
                        LocalDate.of(2026, 12, 26),
                        "PENDING",
                        5,
                        2
                );

        when(sapReportImportService.importReport(request, user))
                .thenReturn(expectedResponse);

        SapReportImportResponse actualResponse =
                controller.importReport(request, user);

        assertSame(expectedResponse, actualResponse);

        verify(sapReportImportService)
                .importReport(request, user);
    }

    @Test
    void generateOrders_delegatesReportIdAndUserToGenerationService() {

        UUID reportId = UUID.randomUUID();

        GenerateAgencyOrdersResponse expectedResponse =
                new GenerateAgencyOrdersResponse(
                        reportId,
                        2,
                        5,
                        "GENERATED"
                );

        when(agencyOrderGenerationService.generateOrders(reportId, user))
                .thenReturn(expectedResponse);

        GenerateAgencyOrdersResponse actualResponse =
                controller.generateOrders(reportId, user);

        assertSame(expectedResponse, actualResponse);

        verify(agencyOrderGenerationService)
                .generateOrders(reportId, user);
    }
}
