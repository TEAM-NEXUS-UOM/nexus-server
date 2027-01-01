package com.nexus.nexus_server.manufacturer.service;

import com.nexus.nexus_server.agency.entity.Agency;
import com.nexus.nexus_server.common.exception.BadRequestException;
import com.nexus.nexus_server.manufacturer.dto.request.SapReportImportRequest;
import com.nexus.nexus_server.manufacturer.dto.response.SapReportImportResponse;
import com.nexus.nexus_server.manufacturer.entity.ManufacturingAdmin;
import com.nexus.nexus_server.manufacturer.entity.SapReport;
import com.nexus.nexus_server.manufacturer.entity.SapReportItem;
import com.nexus.nexus_server.manufacturer.repository.AgencyRepository;
import com.nexus.nexus_server.manufacturer.repository.ManufacturingAdminRepository;
import com.nexus.nexus_server.manufacturer.repository.SapReportRepository;
import com.nexus.nexus_server.product.entity.Product;
import com.nexus.nexus_server.product.repository.ProductRepository;
import com.nexus.nexus_server.security.CustomUserDetails;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SapReportImportServiceTest {

    @Mock
    private SapReportRepository sapReportRepository;

    @Mock
    private AgencyRepository agencyRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private ManufacturingAdminRepository manufacturingAdminRepository;

    @Mock
    private CustomUserDetails user;

    @TempDir
    Path tempDirectory;

    private SapReportImportService service;

    private final UUID userId = UUID.randomUUID();

    private Agency agency;
    private Product product;
    private ManufacturingAdmin manufacturingAdmin;

    @BeforeEach
    void setUp() {
        service = new SapReportImportService(
                sapReportRepository,
                agencyRepository,
                productRepository,
                manufacturingAdminRepository,
                tempDirectory.toString()
        );

        agency = new Agency();
        agency.setAgencyId(UUID.randomUUID());
        agency.setAgencyCode("AG001");
        agency.setAgencyName("Test Agency");
        agency.setActive(true);

        product = new Product();
        product.setProductId(UUID.randomUUID());
        product.setProductCode("PRD-001");
        product.setProductName("Test Product");
        product.setIsActive(true);

        manufacturingAdmin = new ManufacturingAdmin();
        manufacturingAdmin.setUserId(userId);

        when(user.getUserId()).thenReturn(userId);

        when(manufacturingAdminRepository.findById(userId))
                .thenReturn(Optional.of(manufacturingAdmin));

        TransactionSynchronizationManager.initSynchronization();
    }

    @AfterEach
    void cleanUpTransactionSynchronization() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.getSynchronizations()
                    .forEach(sync -> sync.afterCompletion(
                            TransactionSynchronization.STATUS_ROLLED_BACK
                    ));

            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void importReport_validExcelFile_savesReportAndItems() throws Exception {

        when(agencyRepository.findByAgencyCode("AG001"))
                .thenReturn(Optional.of(agency));

        when(productRepository.findByProductCode("PRD-001"))
                .thenReturn(Optional.of(product));

        when(sapReportRepository.save(any(SapReport.class)))
                .thenAnswer(invocation -> {
                    SapReport report = invocation.getArgument(0);
                    report.setReportId(UUID.randomUUID());
                    return report;
                });

        MockMultipartFile file = excelFile(
                "sap-report.xlsx",
                new String[][]{
                        {"AG001", "PRD-001", "50", "1250.50"}
                }
        );

        SapReportImportRequest request = new SapReportImportRequest(
                file,
                LocalDate.of(2026, 12, 26)
        );

        SapReportImportResponse response = service.importReport(request, user);

        assertNotNull(response.reportId());
        assertEquals("sap-report.xlsx", response.fileName());
        assertEquals(LocalDate.of(2026, 12, 26), response.reportDate());
        assertEquals("PENDING", response.status());
        assertEquals(1, response.importedItems());
        assertEquals(1, response.agencyCount());

        ArgumentCaptor<SapReport> reportCaptor =
                ArgumentCaptor.forClass(SapReport.class);

        verify(sapReportRepository).save(reportCaptor.capture());

        SapReport savedReport = reportCaptor.getValue();

        assertEquals(manufacturingAdmin, savedReport.getUploadedBy());
        assertEquals(1, savedReport.getItems().size());

        SapReportItem savedItem = savedReport.getItems().get(0);

        assertEquals(agency, savedItem.getAgency());
        assertEquals(product, savedItem.getProduct());
        assertEquals(50, savedItem.getQuantity());
        assertEquals(
                0,
                savedItem.getDuePayment().compareTo(
                        new java.math.BigDecimal("1250.50")
                )
        );

        assertEquals(1, countFilesInTempDirectory());
    }

    @Test
    void importReport_unknownProduct_throwsBadRequest() throws Exception {

        when(agencyRepository.findByAgencyCode("AG001"))
                .thenReturn(Optional.of(agency));

        when(productRepository.findByProductCode("UNKNOWN"))
                .thenReturn(Optional.empty());

        MockMultipartFile file = excelFile(
                "sap-report.xlsx",
                new String[][]{
                        {"AG001", "UNKNOWN", "50", "100.00"}
                }
        );

        SapReportImportRequest request = new SapReportImportRequest(
                file,
                LocalDate.of(2026, 12, 26)
        );

        assertThrows(
                BadRequestException.class,
                () -> service.importReport(request, user)
        );

        verify(sapReportRepository, never()).save(any(SapReport.class));

        assertEquals(0, countFilesInTempDirectory());
    }

    @Test
    void importReport_duplicateAgencyProduct_throwsBadRequest() throws Exception {

        when(agencyRepository.findByAgencyCode("AG001"))
                .thenReturn(Optional.of(agency));

        when(productRepository.findByProductCode("PRD-001"))
                .thenReturn(Optional.of(product));

        MockMultipartFile file = excelFile(
                "sap-report.xlsx",
                new String[][]{
                        {"AG001", "PRD-001", "50", "100.00"},
                        {"AG001", "PRD-001", "30", "200.00"}
                }
        );

        SapReportImportRequest request = new SapReportImportRequest(
                file,
                LocalDate.of(2026, 12, 26)
        );

        assertThrows(
                BadRequestException.class,
                () -> service.importReport(request, user)
        );

        verify(sapReportRepository, never()).save(any(SapReport.class));

        verify(agencyRepository, times(1))
                .findByAgencyCode("AG001");

        verify(productRepository, times(1))
                .findByProductCode("PRD-001");

        assertEquals(0, countFilesInTempDirectory());
    }

    private MockMultipartFile excelFile(
            String fileName,
            String[][] rows
    ) throws Exception {

        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {

            var sheet = workbook.createSheet("SAP Requirements");

            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("agency_code");
            header.createCell(1).setCellValue("product_code");
            header.createCell(2).setCellValue("quantity");
            header.createCell(3).setCellValue("due_payment");

            for (int i = 0; i < rows.length; i++) {
                Row row = sheet.createRow(i + 1);

                for (int j = 0; j < rows[i].length; j++) {
                    row.createCell(j).setCellValue(rows[i][j]);
                }
            }

            workbook.write(outputStream);

            return new MockMultipartFile(
                    "file",
                    fileName,
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    outputStream.toByteArray()
            );
        }
    }

    private long countFilesInTempDirectory() throws Exception {
        try (var files = Files.list(tempDirectory)) {
            return files.count();
        }
    }
}
