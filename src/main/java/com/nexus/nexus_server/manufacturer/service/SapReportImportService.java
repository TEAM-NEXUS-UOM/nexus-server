
package com.nexus.nexus_server.manufacturer.service;

import com.nexus.nexus_server.agency.entity.Agency;
import com.nexus.nexus_server.common.exception.BadRequestException;
import com.nexus.nexus_server.common.exception.ResourceNotFoundException;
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

import org.apache.poi.ss.usermodel.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

@Service
public class SapReportImportService {

    private static final List<String> REQUIRED_HEADERS = List.of(
            "agency_code",
            "product_code",
            "quantity"
    );

    private final SapReportRepository sapReportRepository;
    private final AgencyRepository agencyRepository;
    private final ProductRepository productRepository;
    private final ManufacturingAdminRepository manufacturingAdminRepository;
    private final Path uploadDirectory;

    public SapReportImportService(
            SapReportRepository sapReportRepository,
            AgencyRepository agencyRepository,
            ProductRepository productRepository,
            ManufacturingAdminRepository manufacturingAdminRepository,
            @Value("${app.file.upload-dir:uploads/sap-reports}") String uploadDirectory
    ) {
        this.sapReportRepository = sapReportRepository;
        this.agencyRepository = agencyRepository;
        this.productRepository = productRepository;
        this.manufacturingAdminRepository = manufacturingAdminRepository;
        this.uploadDirectory = Path.of(uploadDirectory)
                .toAbsolutePath()
                .normalize();
    }

    @Transactional
    public SapReportImportResponse importReport(
            SapReportImportRequest request,
            CustomUserDetails user
    ) {
        MultipartFile file = request.file();

        validateFile(file);

        ManufacturingAdmin uploadedBy = manufacturingAdminRepository
                .findById(user.getUserId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Manufacturing admin not found"));

        List<ImportedRow> importedRows = readAndValidateExcel(file);

        if (importedRows.isEmpty()) {
            throw new BadRequestException("Excel file contains no data rows");
        }

        Path savedFile = null;

        try {
            savedFile = storeFile(file);

            // Keep a final reference for transaction synchronization.
            Path storedFile = savedFile;

            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCompletion(int status) {
                            if (status != STATUS_COMMITTED) {
                                deleteStoredFile(storedFile);
                            }
                        }
                    }
            );

            SapReport report = new SapReport();
            report.setUploadedBy(uploadedBy);
            report.setFileName(safeOriginalFileName(file));
            report.setFilePath(savedFile.toString());
            report.setReportDate(request.reportDate());
            report.setStatus("PENDING");

            Set<UUID> agencyIds = new HashSet<>();

            for (ImportedRow row : importedRows) {
                SapReportItem item = new SapReportItem();
                item.setSapReport(report);
                item.setAgency(row.agency());
                item.setProduct(row.product());
                item.setQuantity(row.quantity());
                item.setDuePayment(row.duePayment());

                report.getItems().add(item);
                agencyIds.add(row.agency().getAgencyId());
            }

            // CascadeType.ALL persists the report items with the report.
            SapReport savedReport = sapReportRepository.save(report);

            return new SapReportImportResponse(
                    savedReport.getReportId(),
                    savedReport.getFileName(),
                    savedReport.getReportDate(),
                    savedReport.getStatus(),
                    importedRows.size(),
                    agencyIds.size()
            );

        } catch (RuntimeException exception) {
            // Handles failures occurring inside this method.
            // afterCompletion handles transaction rollback/commit failures.
            deleteStoredFile(savedFile);
            throw exception;
        }
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please upload an Excel file");
        }

        String fileName = safeOriginalFileName(file);

        if (!fileName.toLowerCase(Locale.ROOT).endsWith(".xlsx")) {
            throw new BadRequestException("Only .xlsx Excel files are supported");
        }
    }

    private List<ImportedRow> readAndValidateExcel(MultipartFile file) {
        List<ImportedRow> rows = new ArrayList<>();
        Set<String> uniqueAgencyProducts = new HashSet<>();

        try (InputStream inputStream = file.getInputStream();
             Workbook workbook = WorkbookFactory.create(inputStream)) {

            if (workbook.getNumberOfSheets() == 0) {
                throw new BadRequestException("Excel file has no worksheets");
            }

            Sheet sheet = workbook.getSheetAt(0);

            if (sheet.getPhysicalNumberOfRows() == 0) {
                throw new BadRequestException("Excel worksheet is empty");
            }

            DataFormatter formatter = new DataFormatter();
            FormulaEvaluator evaluator = workbook.getCreationHelper()
                    .createFormulaEvaluator();

            Map<String, Integer> columns = readHeaders(
                    sheet.getRow(0),
                    formatter,
                    evaluator
            );

            for (int rowIndex = 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
                Row excelRow = sheet.getRow(rowIndex);

                if (isEmptyRow(excelRow, formatter, evaluator)) {
                    continue;
                }

                int excelRowNumber = rowIndex + 1;

                String agencyCode = readCell(
                        excelRow,
                        columns.get("agency_code"),
                        formatter,
                        evaluator
                ).toUpperCase(Locale.ROOT);

                String productCode = readCell(
                        excelRow,
                        columns.get("product_code"),
                        formatter,
                        evaluator
                ).toUpperCase(Locale.ROOT);

                String quantityValue = readCell(
                        excelRow,
                        columns.get("quantity"),
                        formatter,
                        evaluator
                );

                // Optional column. Blank or missing means zero.
                String paymentValue = readCell(
                        excelRow,
                        columns.get("due_payment"),
                        formatter,
                        evaluator
                );

                if (agencyCode.isBlank()) {
                    throw rowError(excelRowNumber, "Agency code is required");
                }

                if (productCode.isBlank()) {
                    throw rowError(excelRowNumber, "Product code is required");
                }

                String duplicateKey = agencyCode + "::" + productCode;

                if (!uniqueAgencyProducts.add(duplicateKey)) {
                    throw rowError(
                            excelRowNumber,
                            "Duplicate agency/product combination: "
                                    + agencyCode + " / " + productCode
                    );
                }

                Agency agency = agencyRepository.findByAgencyCode(agencyCode)
                        .filter(Agency::isActive)
                        .orElseThrow(() ->
                                rowError(
                                        excelRowNumber,
                                        "Unknown or inactive agency: " + agencyCode
                                )
                        );

                Product product = productRepository.findByProductCode(productCode)
                        .filter(p -> Boolean.TRUE.equals(p.getIsActive()))
                        .orElseThrow(() ->
                                rowError(
                                        excelRowNumber,
                                        "Unknown or inactive product: " + productCode
                                )
                        );

                int quantity = parseQuantity(quantityValue, excelRowNumber);
                BigDecimal duePayment = parsePayment(paymentValue, excelRowNumber);

                rows.add(new ImportedRow(
                        agency,
                        product,
                        quantity,
                        duePayment
                ));
            }

            return rows;

        } catch (BadRequestException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BadRequestException(
                    "Unable to read Excel file. Please check that it is a valid .xlsx file"
            );
        }
    }

    private Map<String, Integer> readHeaders(
            Row headerRow,
            DataFormatter formatter,
            FormulaEvaluator evaluator
    ) {
        if (headerRow == null) {
            throw new BadRequestException("Excel header row is missing");
        }

        Map<String, Integer> columns = new HashMap<>();

        for (Cell cell : headerRow) {
            String header = formatter.formatCellValue(cell, evaluator)
                    .trim()
                    .toLowerCase(Locale.ROOT);

            if (header.isBlank()) {
                continue;
            }

            if (columns.containsKey(header)) {
                throw new BadRequestException("Duplicate Excel column: " + header);
            }

            columns.put(header, cell.getColumnIndex());
        }

        for (String requiredHeader : REQUIRED_HEADERS) {
            if (!columns.containsKey(requiredHeader)) {
                throw new BadRequestException(
                        "Missing required Excel column: " + requiredHeader
                );
            }
        }

        return columns;
    }

    private String readCell(
            Row row,
            Integer columnIndex,
            DataFormatter formatter,
            FormulaEvaluator evaluator
    ) {
        if (columnIndex == null) {
            return "";
        }

        Cell cell = row.getCell(
                columnIndex,
                Row.MissingCellPolicy.RETURN_BLANK_AS_NULL
        );

        if (cell == null) {
            return "";
        }

        return formatter.formatCellValue(cell, evaluator).trim();
    }

    private boolean isEmptyRow(
            Row row,
            DataFormatter formatter,
            FormulaEvaluator evaluator
    ) {
        if (row == null) {
            return true;
        }

        for (Cell cell : row) {
            if (!formatter.formatCellValue(cell, evaluator).isBlank()) {
                return false;
            }
        }

        return true;
    }

    private int parseQuantity(String value, int rowNumber) {
        try {
            BigDecimal quantity = new BigDecimal(value.replace(",", "").trim());

            if (quantity.signum() <= 0
                    || quantity.stripTrailingZeros().scale() > 0) {
                throw rowError(
                        rowNumber,
                        "Quantity must be a positive whole number"
                );
            }

            return quantity.intValueExact();

        } catch (NumberFormatException | ArithmeticException exception) {
            throw rowError(rowNumber, "Invalid quantity: " + value);
        }
    }

    private BigDecimal parsePayment(String value, int rowNumber) {
        if (value == null || value.isBlank()) {
            return BigDecimal.ZERO;
        }

        try {
            BigDecimal payment = new BigDecimal(value.replace(",", "").trim());

            if (payment.signum() < 0 || payment.scale() > 2) {
                throw rowError(
                        rowNumber,
                        "Due payment must be non-negative with at most 2 decimal places"
                );
            }

            return payment;

        } catch (NumberFormatException exception) {
            throw rowError(rowNumber, "Invalid due payment: " + value);
        }
    }

    private Path storeFile(MultipartFile file) {
        try {
            Files.createDirectories(uploadDirectory);

            String storedName = UUID.randomUUID() + ".xlsx";
            Path destination = uploadDirectory.resolve(storedName).normalize();

            if (!destination.startsWith(uploadDirectory)) {
                throw new BadRequestException("Invalid file storage path");
            }

            file.transferTo(destination);

            return destination;

        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Unable to store SAP Excel file",
                    exception
            );
        }
    }

    private String safeOriginalFileName(MultipartFile file) {
        String originalName = file.getOriginalFilename();

        if (originalName == null || originalName.isBlank()) {
            return "sap-report.xlsx";
        }

        return Path.of(originalName.replace("\\", "/"))
                .getFileName()
                .toString();
    }

    private BadRequestException rowError(int rowNumber, String message) {
        return new BadRequestException(
                "Excel row " + rowNumber + ": " + message
        );
    }

    private void deleteStoredFile(Path file) {
        if (file == null) {
            return;
        }

        try {
            Files.deleteIfExists(file);
        } catch (IOException ignored) {
            // Keep the original database exception.
        }
    }

    private record ImportedRow(
            Agency agency,
            Product product,
            int quantity,
            BigDecimal duePayment
    ) {
    }
}
