package br.com.bancoair.credit.service;

import br.com.bancoair.credit.dto.CreditOperationDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Statement generation service — full modernization of PGMEXTRT.cbl.
 *
 * PGMEXTRT.cbl orchestration flow mapped here:
 *   0000-PRINCIPAL      → generateStatement(account, agency, date)
 *   1000-INICIALIZAR    → initialize()
 *   1200-GRAVAR-LOG-INICIO → logStart()
 *   1300-CHAMAR-PGMLECRD-INIT → creditOperationService.findOperationsByAccount()
 *   1400-GRAVAR-CABECALHO → formatter.formatHeader()
 *   2000-PROCESSAR      → processing loop
 *   2100-LER-OPERACAO   → each element in operations list
 *   2200-ACUMULAR-TOTAIS → accumulate totalBalance + count    (WS-TOTAL-SALDO, WS-CT-OPERACOES)
 *   2300-FORMATAR-DETALHE → formatter.formatDetailLine()
 *   2400-GRAVAR-DETALHE  → lines.add()
 *   8000-GRAVAR-LINHA    → writerService.writeStatement()
 *   9100-GRAVAR-RODAPE   → formatter.formatFooter()
 *   9200-FECHAR-ARQUIVOS → implicit (try-with-resources)
 *   9300-GRAVAR-LOG-FIM  → logEnd()
 *   9400-DEFINIR-RETURNCODE → StatementResult.returnCode
 */
@Service
public class StatementGenerationService {

    private static final Logger log = LoggerFactory.getLogger(StatementGenerationService.class);

    private final CreditOperationService creditService;
    private final StatementFormatterService formatter;
    private final StatementWriterService writerService;

    public StatementGenerationService(CreditOperationService creditService,
                                      StatementFormatterService formatter,
                                      StatementWriterService writerService) {
        this.creditService = creditService;
        this.formatter     = formatter;
        this.writerService = writerService;
    }

    /**
     * Generate a complete credit statement — replaces PGMEXTRT complete flow.
     *
     * @param accountNumber account to generate statement for
     * @param agencyCode    4-digit agency code (or null — derived from accountNumber per BR-004)
     * @param referenceDate reference date for filtering (BR-002); defaults to today
     * @return StatementResult with file path and metrics
     */
    public StatementResult generateStatement(String accountNumber, String agencyCode, LocalDate referenceDate) {
        LocalDate refDate  = referenceDate != null ? referenceDate : LocalDate.now();
        // BR-004: derive agency from account if not explicitly provided
        String agency = (agencyCode != null && !agencyCode.isBlank())
                ? agencyCode
                : accountNumber.substring(0, Math.min(4, accountNumber.length()));

        List<String> statementLines = new ArrayList<>();
        List<String> logLines       = new ArrayList<>();
        int errorCount  = 0;
        int lineCount   = 0;
        long opCount    = 0;
        BigDecimal totalBalance    = BigDecimal.ZERO;
        BigDecimal totalOriginal   = BigDecimal.ZERO;

        // ── 1200-GRAVAR-LOG-INICIO ─────────────────────────────────────────
        logLines.add(writerService.buildLogEntry("PGMEXTRT", "INFO ",
                "START OF CREDIT STATEMENT PROCESSING"));

        try {
            // ── 1400-GRAVAR-CABECALHO ──────────────────────────────────────
            List<String> header = formatter.formatHeader(agency, accountNumber, refDate);
            statementLines.addAll(header);
            lineCount += header.size();

            // ── 1300-CHAMAR-PGMLECRD-INIT + 2000-PROCESSAR ────────────────
            List<CreditOperationDTO> operations =
                    creditService.findOperationsByAccount(accountNumber, refDate);

            for (CreditOperationDTO op : operations) {
                // 2200-ACUMULAR-TOTAIS
                if (op.outstandingBalance() != null) totalBalance = totalBalance.add(op.outstandingBalance());
                if (op.originalValue()      != null) totalOriginal = totalOriginal.add(op.originalValue());

                // 2300-FORMATAR-DETALHE
                try {
                    String detailLine = formatter.formatDetailLine(op);
                    // 2400-GRAVAR-DETALHE
                    statementLines.add(detailLine);
                    lineCount++;
                } catch (Exception e) {
                    errorCount++;
                    logLines.add(writerService.buildLogEntry("PGMEXTRT", "ERRO ",
                            "FORMAT ERROR - CONTRACT: " + op.contractNumber() + " - " + e.getMessage()));
                    log.error("[PGMEXTRT] Format error for contract {}: {}", op.contractNumber(), e.getMessage());
                }
                opCount++;
            }

            // ── 9100-GRAVAR-RODAPE ────────────────────────────────────────
            statementLines.add(formatter.formatSeparator());
            statementLines.add(formatter.formatFooter(opCount, totalBalance));
            statementLines.add(formatter.formatSeparator());
            lineCount += 3;

        } catch (Exception e) {
            errorCount++;
            logLines.add(writerService.buildLogEntry("PGMEXTRT", "FATAL",
                    "CRITICAL ERROR: " + e.getMessage()));
            log.error("[PGMEXTRT] Critical error during statement generation: {}", e.getMessage(), e);
            // 9400-DEFINIR-RETURNCODE → RC 12 (abort equivalent)
            return new StatementResult(null, null, opCount, lineCount, errorCount,
                    totalBalance, totalOriginal, 12, e.getMessage());
        }

        // ── 9200-FECHAR-ARQUIVOS / write to disk ──────────────────────────
        Path statementPath = null;
        Path logPath       = null;
        try {
            statementPath = writerService.writeStatement(statementLines, refDate, agency);
            logLines.add(writerService.buildLogEntry("PGMEXTRT", "INFO ",
                    String.format("END PROCESSING. OPS: %7d LIN: %7d ERR: %5d",
                            opCount, lineCount, errorCount)));
            logPath = writerService.writeLog(logLines, refDate, agency);
        } catch (IOException e) {
            log.error("[PGMEXTRT] Error writing files: {}", e.getMessage(), e);
            // 9400-DEFINIR-RETURNCODE → RC 12
            return new StatementResult(null, null, opCount, lineCount, errorCount,
                    totalBalance, totalOriginal, 12, "IO Error: " + e.getMessage());
        }

        // ── 9400-DEFINIR-RETURNCODE ───────────────────────────────────────
        // COBOL: RC=0 (success), RC=4 (errors present), RC=12 (abort)
        int returnCode = errorCount > 0 ? 4 : 0;
        log.info("[PGMEXTRT] Completed — RC={}, operations={}, lines={}, errors={}",
                returnCode, opCount, lineCount, errorCount);

        return new StatementResult(statementPath, logPath, opCount, lineCount, errorCount,
                totalBalance, totalOriginal, returnCode, null);
    }

    /**
     * Result of statement generation — replaces JCL COND/return code mechanism.
     * returnCode: 0=success, 4=completed with errors, 12=aborted
     */
    public record StatementResult(
            Path statementFilePath,
            Path logFilePath,
            long operationCount,
            long lineCount,
            int errorCount,
            BigDecimal totalBalance,
            BigDecimal totalOriginalValue,
            int returnCode,
            String errorMessage
    ) {
        public boolean isSuccess()  { return returnCode == 0; }
        public boolean hasWarnings(){ return returnCode == 4; }
        public boolean isAborted()  { return returnCode == 12; }
    }
}
