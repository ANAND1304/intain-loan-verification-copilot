package com.intain.loanverify.service.ingestion;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.intain.loanverify.dto.upload.FailedRowDto;
import com.intain.loanverify.dto.upload.UploadSummaryResponse;
import com.intain.loanverify.entity.Loan;
import com.intain.loanverify.entity.SourceLineage;
import com.intain.loanverify.entity.UploadedFile;
import com.intain.loanverify.entity.User;
import com.intain.loanverify.entity.enums.FileStatus;
import com.intain.loanverify.entity.enums.FileType;
import com.intain.loanverify.entity.enums.ImportStatus;
import com.intain.loanverify.entity.enums.LoanStatus;
import com.intain.loanverify.exception.BadRequestException;
import com.intain.loanverify.repository.LoanRepository;
import com.intain.loanverify.repository.SourceLineageRepository;
import com.intain.loanverify.repository.UploadedFileRepository;
import com.intain.loanverify.service.AuditService;
import com.intain.loanverify.service.HashingService;
import com.intain.loanverify.service.validation.ValidationEngineService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class CsvIngestionService {

    private static final int MAX_FAILED_ROW_SAMPLES = 50;

    private final UploadedFileRepository uploadedFileRepository;
    private final LoanRepository loanRepository;
    private final SourceLineageRepository sourceLineageRepository;
    private final ValidationEngineService validationEngineService;
    private final AuditService auditService;
    private final HashingService hashingService;
    private final ObjectMapper objectMapper;

    // -------------------------------------------------------------------
    // loan_tape.csv - primary ingestion, creates/updates canonical loans
    // -------------------------------------------------------------------
    @Transactional
    public UploadSummaryResponse importLoanTape(MultipartFile file, User uploadedBy) {
        UploadedFile uploadedFile = registerUpload(file, FileType.LOAN_TAPE, uploadedBy);
        List<FailedRowDto> failedSamples = new ArrayList<>();
        Set<String> seenInFile = new HashSet<>();
        List<Loan> allLoans = new ArrayList<>(loanRepository.findAll());

        int total = 0, success = 0, failed = 0;

        try (Reader reader = new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8);
             CSVParser parser = CSVFormat.DEFAULT.builder()
                     .setHeader().setSkipHeaderRecord(true).setTrim(true).setIgnoreEmptyLines(true)
                     .build().parse(reader)) {

            for (CSVRecord record : parser) {
                total++;
                int rowNumber = (int) record.getRecordNumber();
                Map<String, String> row = toMap(record);
                String loanId = CsvFieldParser.str(row.get("loan_id"));

                if (loanId == null) {
                    failed++;
                    recordFailedRow(uploadedFile, null, rowNumber, row, "MISSING_LOAN_ID: loan_id is blank", failedSamples);
                    continue;
                }
                if (!seenInFile.add(loanId)) {
                    failed++;
                    recordFailedRow(uploadedFile, loanId, rowNumber, row,
                            "DUPLICATE_LOAN_ID: loan_id '" + loanId + "' already appeared earlier in this file", failedSamples);
                    continue;
                }

                Loan loan = loanRepository.findByLoanId(loanId).orElseGet(Loan::new);
                boolean isNew = loan.getId() == null;
                applyLoanTapeRow(loan, row, loanId);
                loan.setLatestUpload(uploadedFile);
                loan = loanRepository.save(loan);
                if (isNew) allLoans.add(loan);

                sourceLineageRepository.save(SourceLineage.builder()
                        .uploadedFile(uploadedFile)
                        .loanId(loanId)
                        .loanRef(loan)
                        .sourceRowNumber(rowNumber)
                        .rawRowData(toJson(row))
                        .importStatus(ImportStatus.IMPORTED)
                        .build());

                auditService.log("LOAN_IMPORTED", loan, "Loan", loan.getId(), uploadedBy, uploadedBy.getRole().name(),
                        "Loan " + loanId + " imported from " + uploadedFile.getFileName() + " (row " + rowNumber + ").", null);

                validationEngineService.validateAndPersist(loan, uploadedFile, row, null, allLoans);
                success++;
            }
        } catch (IOException ex) {
            throw new BadRequestException("Failed to read CSV file: " + ex.getMessage());
        }

        return finalizeUpload(uploadedFile, total, success, failed, failedSamples, uploadedBy);
    }

    // -------------------------------------------------------------------
    // servicer_update.csv - second source, never overwrites canonical data;
    // stored as lineage only, and re-triggers validation so
    // CONFLICTING_SOURCE_VALUES can compare it against the loan tape.
    // -------------------------------------------------------------------
    @Transactional
    public UploadSummaryResponse importServicerUpdate(MultipartFile file, User uploadedBy) {
        UploadedFile uploadedFile = registerUpload(file, FileType.SERVICER_UPDATE, uploadedBy);
        List<FailedRowDto> failedSamples = new ArrayList<>();
        List<Loan> allLoans = loanRepository.findAll();
        int total = 0, success = 0, failed = 0;

        try (Reader reader = new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8);
             CSVParser parser = CSVFormat.DEFAULT.builder()
                     .setHeader().setSkipHeaderRecord(true).setTrim(true).setIgnoreEmptyLines(true)
                     .build().parse(reader)) {

            for (CSVRecord record : parser) {
                total++;
                int rowNumber = (int) record.getRecordNumber();
                Map<String, String> row = toMap(record);
                String loanId = CsvFieldParser.str(row.get("loan_id"));

                if (loanId == null) {
                    failed++;
                    recordFailedRow(uploadedFile, null, rowNumber, row, "MISSING_LOAN_ID: loan_id is blank", failedSamples);
                    continue;
                }
                Optional<Loan> loanOpt = loanRepository.findByLoanId(loanId);
                if (loanOpt.isEmpty()) {
                    failed++;
                    recordFailedRow(uploadedFile, loanId, rowNumber, row,
                            "LOAN_NOT_FOUND: no existing loan with loan_id '" + loanId + "' to reconcile against", failedSamples);
                    continue;
                }
                Loan loan = loanOpt.get();

                sourceLineageRepository.save(SourceLineage.builder()
                        .uploadedFile(uploadedFile)
                        .loanId(loanId)
                        .loanRef(loan)
                        .sourceRowNumber(rowNumber)
                        .rawRowData(toJson(row))
                        .importStatus(ImportStatus.IMPORTED)
                        .build());

                auditService.log("LOAN_IMPORTED", loan, "Loan", loan.getId(), uploadedBy, uploadedBy.getRole().name(),
                        "Servicer update row for loan " + loanId + " imported from " + uploadedFile.getFileName() + ".", null);

                validationEngineService.validateAndPersist(loan, uploadedFile, null, row, allLoans);
                success++;
            }
        } catch (IOException ex) {
            throw new BadRequestException("Failed to read CSV file: " + ex.getMessage());
        }

        return finalizeUpload(uploadedFile, total, success, failed, failedSamples, uploadedBy);
    }

    // -------------------------------------------------------------------
    // document_manifest.csv - loan_id -> document_status
    // -------------------------------------------------------------------
    @Transactional
    public UploadSummaryResponse importDocumentManifest(MultipartFile file, User uploadedBy) {
        UploadedFile uploadedFile = registerUpload(file, FileType.DOCUMENT_MANIFEST, uploadedBy);
        List<FailedRowDto> failedSamples = new ArrayList<>();
        List<Loan> allLoans = loanRepository.findAll();
        int total = 0, success = 0, failed = 0;

        try (Reader reader = new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8);
             CSVParser parser = CSVFormat.DEFAULT.builder()
                     .setHeader().setSkipHeaderRecord(true).setTrim(true).setIgnoreEmptyLines(true)
                     .build().parse(reader)) {

            for (CSVRecord record : parser) {
                total++;
                int rowNumber = (int) record.getRecordNumber();
                Map<String, String> row = toMap(record);
                String loanId = CsvFieldParser.str(row.get("loan_id"));

                if (loanId == null) {
                    failed++;
                    recordFailedRow(uploadedFile, null, rowNumber, row, "MISSING_LOAN_ID: loan_id is blank", failedSamples);
                    continue;
                }
                Optional<Loan> loanOpt = loanRepository.findByLoanId(loanId);
                if (loanOpt.isEmpty()) {
                    failed++;
                    recordFailedRow(uploadedFile, loanId, rowNumber, row,
                            "LOAN_NOT_FOUND: no existing loan with loan_id '" + loanId + "'", failedSamples);
                    continue;
                }
                Loan loan = loanOpt.get();
                loan.setDocumentStatus(CsvFieldParser.str(row.get("document_status")));
                loan = loanRepository.save(loan);

                sourceLineageRepository.save(SourceLineage.builder()
                        .uploadedFile(uploadedFile)
                        .loanId(loanId)
                        .loanRef(loan)
                        .sourceRowNumber(rowNumber)
                        .rawRowData(toJson(row))
                        .importStatus(ImportStatus.IMPORTED)
                        .build());

                validationEngineService.validateAndPersist(loan, uploadedFile, null, null, allLoans);
                success++;
            }
        } catch (IOException ex) {
            throw new BadRequestException("Failed to read CSV file: " + ex.getMessage());
        }

        return finalizeUpload(uploadedFile, total, success, failed, failedSamples, uploadedBy);
    }

    // -------------------------------------------------------------------
    // helpers
    // -------------------------------------------------------------------

    private void applyLoanTapeRow(Loan loan, Map<String, String> row, String loanId) {
        loan.setLoanId(loanId);
        loan.setBorrowerId(CsvFieldParser.str(row.get("borrower_id")));
        loan.setLoanType(CsvFieldParser.str(row.get("loan_type")));
        loan.setOriginationDate(CsvFieldParser.date(row.get("origination_date")));
        loan.setMaturityDate(CsvFieldParser.date(row.get("maturity_date")));
        loan.setOriginalPrincipal(CsvFieldParser.decimal(row.get("original_principal")));
        loan.setCurrentBalance(CsvFieldParser.decimal(row.get("current_balance")));
        loan.setInterestRate(CsvFieldParser.decimal(row.get("interest_rate")));
        loan.setTermMonths(CsvFieldParser.integer(row.get("term_months")));
        String state = CsvFieldParser.str(row.get("borrower_state"));
        loan.setBorrowerState(state != null ? state.toUpperCase() : null);
        loan.setLoanPurpose(CsvFieldParser.str(row.get("loan_purpose")));
        loan.setCreditGrade(CsvFieldParser.str(row.get("credit_grade")));
        loan.setEmploymentLength(CsvFieldParser.str(row.get("employment_length")));
        loan.setIncomeBand(CsvFieldParser.str(row.get("income_band")));
        String status = CsvFieldParser.str(row.get("payment_status"));
        loan.setPaymentStatus(status != null ? status.toUpperCase() : null);
        loan.setDaysPastDue(CsvFieldParser.integer(row.get("days_past_due")));
        loan.setServicerName(CsvFieldParser.str(row.get("servicer_name")));
        loan.setLastPaymentDate(CsvFieldParser.date(row.get("last_payment_date")));
        loan.setLastUpdatedAt(CsvFieldParser.dateTime(row.get("last_updated_at")));
        loan.setDocumentStatus(CsvFieldParser.str(row.get("document_status")));
        loan.setSourceSystem(CsvFieldParser.str(row.get("source_system")));
        if (loan.getCurrentStatus() == null) {
            loan.setCurrentStatus(LoanStatus.PENDING_VALIDATION);
        }
    }

    private UploadedFile registerUpload(MultipartFile file, FileType type, User uploadedBy) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("No file was uploaded.");
        }
        String checksum;
        try {
            checksum = hashingService.sha256(file.getBytes());
        } catch (IOException e) {
            throw new BadRequestException("Could not read uploaded file bytes.");
        }
        UploadedFile uploadedFile = UploadedFile.builder()
                .fileName(file.getOriginalFilename() != null ? file.getOriginalFilename() : "upload.csv")
                .fileType(type)
                .uploadedBy(uploadedBy)
                .status(FileStatus.PROCESSING)
                .checksumSha256(checksum)
                .build();
        uploadedFile = uploadedFileRepository.save(uploadedFile);

        auditService.log("FILE_UPLOADED", null, "UploadedFile", uploadedFile.getId(), uploadedBy,
                uploadedBy.getRole().name(),
                "File '" + uploadedFile.getFileName() + "' (" + type + ") uploaded.", null);

        return uploadedFile;
    }

    private UploadSummaryResponse finalizeUpload(UploadedFile uploadedFile, int total, int success, int failed,
                                                  List<FailedRowDto> failedSamples, User uploadedBy) {
        uploadedFile.setTotalRows(total);
        uploadedFile.setSuccessfulRows(success);
        uploadedFile.setFailedRows(failed);
        uploadedFile.setStatus(FileStatus.COMPLETED);
        uploadedFile.setCompletedAt(java.time.OffsetDateTime.now());
        uploadedFile = uploadedFileRepository.save(uploadedFile);

        return new UploadSummaryResponse(
                uploadedFile.getId(), uploadedFile.getFileName(), uploadedFile.getFileType().name(),
                total, success, failed, uploadedFile.getStatus().name(), uploadedFile.getUploadedAt(),
                failedSamples
        );
    }

    private void recordFailedRow(UploadedFile uploadedFile, String loanId, int rowNumber,
                                  Map<String, String> row, String reason, List<FailedRowDto> samples) {
        String json = toJson(row);
        sourceLineageRepository.save(SourceLineage.builder()
                .uploadedFile(uploadedFile)
                .loanId(loanId)
                .sourceRowNumber(rowNumber)
                .rawRowData(json)
                .importStatus(ImportStatus.FAILED)
                .failureReason(reason)
                .build());
        if (samples.size() < MAX_FAILED_ROW_SAMPLES) {
            samples.add(new FailedRowDto(rowNumber, loanId, reason, json));
        }
    }

    private Map<String, String> toMap(CSVRecord record) {
        Map<String, String> map = new LinkedHashMap<>();
        record.toMap().forEach((k, v) -> map.put(k.trim().toLowerCase(), v));
        return map;
    }

    private String toJson(Map<String, String> row) {
        try {
            return objectMapper.writeValueAsString(row);
        } catch (Exception e) {
            log.warn("Failed to serialize raw row to JSON: {}", e.getMessage());
            return "{}";
        }
    }
}
