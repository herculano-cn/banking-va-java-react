package br.com.bancoair.credit.api;

import br.com.bancoair.credit.service.StatementGenerationService;
import br.com.bancoair.credit.service.StatementWriterService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Statement controller — replaces EXTCRDJ JCL job and extrato-cli.sh menus 3, 4, 5.
 *
 * Legacy mapping:
 *   extrato-cli.sh menu 3 (Gerar extrato) → POST /api/v1/statements/generate
 *   extrato-cli.sh menu 4 (Arquivo bruto) → GET  /api/v1/statements/download
 *   extrato-cli.sh menu 5 (Ver log)       → GET  /api/v1/statements/log
 *   EXTCRDJ STEP010 (PGMEXTRT)            → POST /api/v1/statements/generate
 *   EXTCRDJ STEP030 (IEBGENER/print)      → GET  /api/v1/statements/download (file download)
 */
@RestController
@RequestMapping("/api/v1/statements")
@Tag(name = "Statement Generation", description = "Generate and retrieve credit statements (legacy: EXTCRDJ + PGMEXTRT)")
@CrossOrigin(origins = "*")
public class StatementController {

    private final StatementGenerationService generationService;
    private final StatementWriterService writerService;

    public StatementController(StatementGenerationService generationService,
                               StatementWriterService writerService) {
        this.generationService = generationService;
        this.writerService     = writerService;
    }

    /**
     * Trigger statement generation — replaces EXTCRDJ STEP010 (PGM=PGMEXTRT) + extrato-cli.sh menu 3.
     * COBOL: PARM='YYYYMMDD/AAAA' → request body {accountNumber, agencyCode, referenceDate}
     */
    @PostMapping("/generate")
    @Operation(summary = "Generate a credit statement",
               description = "Replaces EXTCRDJ batch job (STEP010 PGM=PGMEXTRT). Returns generation metrics.")
    public ResponseEntity<Map<String, Object>> generateStatement(
            @RequestParam String accountNumber,
            @RequestParam(required = false) String agencyCode,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate referenceDate) {

        StatementGenerationService.StatementResult result =
                generationService.generateStatement(accountNumber, agencyCode, referenceDate);

        // Map COBOL return codes (0, 4, 12) to HTTP status
        int httpStatus = switch (result.returnCode()) {
            case 0  -> 200;
            case 4  -> 207; // Multi-status: completed with warnings
            default -> 500; // RC=12: aborted
        };

        Map<String, Object> response = Map.of(
                "returnCode",      result.returnCode(),
                "operationCount",  result.operationCount(),
                "lineCount",       result.lineCount(),
                "errorCount",      result.errorCount(),
                "totalBalance",    result.totalBalance(),
                "statementFile",   result.statementFilePath() != null ? result.statementFilePath().toString() : "",
                "logFile",         result.logFilePath() != null ? result.logFilePath().toString() : "",
                "message",         result.isSuccess() ? "Statement generated successfully"
                                   : result.hasWarnings() ? "Generated with warnings"
                                   : "Generation failed: " + result.errorMessage()
        );

        return ResponseEntity.status(httpStatus).body(response);
    }

    /**
     * Download the generated statement file (fixed-width 132-char format).
     * Replaces: EXTCRDJ STEP030 (IEBGENER print to SYSOUT R) + extrato-cli.sh menu 4 (arquivo bruto).
     */
    @GetMapping("/download")
    @Operation(summary = "Download statement as fixed-width text file",
               description = "Replaces IEBGENER print step (STEP030) — delivers 132-char fixed-width file")
    public ResponseEntity<byte[]> downloadStatement(
            @RequestParam String accountNumber,
            @RequestParam(required = false) String agencyCode,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate referenceDate) throws IOException {

        LocalDate refDate = referenceDate != null ? referenceDate : LocalDate.now();
        String agency = (agencyCode != null && !agencyCode.isBlank())
                ? agencyCode : accountNumber.substring(0, Math.min(4, accountNumber.length()));

        String filename = String.format("EXTRATO.CREDITO.%s.%s.txt", agency,
                refDate.format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd")));
        Path filePath = Paths.get("./data/extratos").resolve(filename);

        if (!Files.exists(filePath)) {
            return ResponseEntity.notFound().build();
        }

        byte[] content = Files.readAllBytes(filePath);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.TEXT_PLAIN)
                .body(content);
    }

    /**
     * View formatted log — replaces list-log.sh + extrato-cli.sh menu 5.
     * list-log.sh behavior: 4-digit line numbers + '│' separator + 132-char wrap.
     */
    @GetMapping("/log")
    @Operation(summary = "View statement processing log",
               description = "Replaces list-log.sh — returns numbered log lines with │ separator")
    public ResponseEntity<List<String>> getLog(
            @RequestParam String accountNumber,
            @RequestParam(required = false) String agencyCode,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate referenceDate) throws IOException {

        LocalDate refDate = referenceDate != null ? referenceDate : LocalDate.now();
        String agency = (agencyCode != null && !agencyCode.isBlank())
                ? agencyCode : accountNumber.substring(0, Math.min(4, accountNumber.length()));

        String filename = String.format("LOGFILE.%s.%s.txt", agency,
                refDate.format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd")));
        Path filePath = Paths.get("./data/logs").resolve(filename);

        if (!Files.exists(filePath)) {
            return ResponseEntity.notFound().build();
        }

        List<String> formatted = writerService.readLogFormatted(filePath);
        return ResponseEntity.ok(formatted);
    }
}
