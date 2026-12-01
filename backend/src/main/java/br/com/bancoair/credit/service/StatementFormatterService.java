package br.com.bancoair.credit.service;

import br.com.bancoair.credit.domain.OperationStatusEnum;
import br.com.bancoair.credit.dto.CreditOperationDTO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Statement formatter service — full modernization of PGMFMTEXT.cbl.
 *
 * COBOL program PGMFMTEXT.cbl responsibilities mapped here:
 *   0000-PRINCIPAL     → formatLine(type, dto)
 *   1000-FORMATAR-CABECALHO  → formatHeader()
 *   2000-FORMATAR-DETALHE    → formatDetailLine(dto)
 *   3000-FORMATAR-SEPARADOR  → formatSeparator()
 *   4000-FORMATAR-RODAPE     → formatFooter(count, totalBalance)
 *   8100-FORMATAR-VALOR-ORIG → formatMonetary(value)   BR-013
 *   8200-FORMATAR-VALOR-SALDO→ formatMonetary(value)   BR-013
 *   8300-FORMATAR-QUANTIDADES→ formatQuantity(qty)     BR-014
 *   8400-FORMATAR-DATA-VENCTO→ formatDate(date)        BR-012
 *   8500-FORMATAR-STATUS     → mapStatus(code)         BR-015
 *
 * All lines are padded/truncated to exactly LINE_WIDTH (132) chars — BR-011.
 */
@Service
public class StatementFormatterService {

    /** BR-011: all statement lines must be exactly 132 characters. */
    @Value("${bancoair.statement.line-width:132}")
    private int lineWidth;

    private static final String BANK_NAME  = "BANCO AIR S.A.";
    private static final String DOC_TITLE  = "CREDIT OPERATIONS STATEMENT";

    // BR-012: date formatter output — DD/MM/YYYY
    private static final DateTimeFormatter DATE_OUT_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    // BR-012: date input format from legacy YYYYMMDD string
    private static final DateTimeFormatter DATE_IN_FMT  = DateTimeFormatter.ofPattern("yyyyMMdd");

    // ──────────────────────────────────────────────────────────────────────────
    // Header — PGMFMTEXT paragraphs 1000-FORMATAR-CABECALHO
    // WS-LIN-CAB1: 'BANCO AIR S.A.' + 'EXTRATO DE OPERACOES DE CREDITO' (132 chars)
    // ──────────────────────────────────────────────────────────────────────────

    /**
     * Returns the 5-line header block as a list of 132-char strings:
     *   line 1: separator (===)
     *   line 2: bank name + document title
     *   line 3: agency + account + reference date
     *   line 4: separator (===)
     *   line 5: column headers
     */
    public List<String> formatHeader(String agencyCode, String accountNumber, LocalDate referenceDate) {
        return List.of(
            formatSeparator(),
            pad(String.format(" %-30s%-61s", BANK_NAME, DOC_TITLE)),
            pad(String.format("BRANCH: %-4s   ACCT:  %-10s          REFERENCE DATE:  %s",
                    agencyCode, accountNumber, referenceDate.format(DATE_OUT_FMT))),
            formatSeparator(),
            formatColumnHeader()
        );
    }

    private String formatColumnHeader() {
        // Mirrors WS-LIN-COLUNA layout from PGMFMTEXT.cbl WORKING-STORAGE
        return pad("CONTRACT NO     MODALITY                ORIGINAL AMT    " +
                   "INST  PAID   OUTSTAND. BAL  NEXT DUE     STS");
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Detail line — PGMFMTEXT paragraph 2000-FORMATAR-DETALHE
    // Layout: WS-LIN-DETALHE (132 chars)
    // ──────────────────────────────────────────────────────────────────────────
    public String formatDetailLine(CreditOperationDTO dto) {
        // 2000-FORMATAR-DETALHE assembles WS-LIN-DETALHE fields:
        String contract  = String.format("%-14s", nvl(dto.contractNumber()));   // WS-DET-NR-CONTRATO
        String modality  = String.format("%-20s", nvl(dto.modalityDescription())); // WS-DET-DS-MODALIDADE
        String valOrig   = formatMonetary(dto.originalValue());                  // 8100 BR-013
        String parcelas  = formatQuantity(dto.totalInstallments());              // 8300 BR-014
        String pagas     = formatQuantity(dto.paidInstallments());               // 8300 BR-014
        String saldo     = formatMonetary(dto.outstandingBalance());             // 8200 BR-013
        String dtvencto  = formatDate(dto.nextDueDate());                        // 8400 BR-012
        String status    = formatStatus(dto.status());                           // 8500 BR-015

        return pad(String.format("%s  %s  %s  %s  %s  %s  %s  %s",
                contract, modality, valOrig, parcelas, pagas, saldo, dtvencto, status));
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Separator — PGMFMTEXT paragraph 3000-FORMATAR-SEPARADOR
    // WS-LIN-SEP PIC X(132) VALUE ALL '='  — BR-016
    // ──────────────────────────────────────────────────────────────────────────
    public String formatSeparator() {
        return "=".repeat(lineWidth);
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Footer — PGMFMTEXT paragraph 4000-FORMATAR-RODAPE
    // WS-LIN-RODAPE: 'TOTAL OPERACOES: ' + count + 'SALDO DEVEDOR TOTAL: ' + total
    // BR-017
    // ──────────────────────────────────────────────────────────────────────────
    public String formatFooter(long operationCount, BigDecimal totalBalance) {
        // COBOL: MOVE WS-CT-OPERACOES TO WS-VL-FORMATADO → WS-ROD-QT-OPR
        String count = String.format("%7d", operationCount);
        // COBOL: MOVE WS-TOTAL-SALDO TO WS-VL-FORMATADO → WS-ROD-VL-TOTAL
        String total = formatMonetary(totalBalance);
        return pad(String.format("TOTAL OPERATIONS:     %s                    TOTAL OUTSTANDING BAL:  %s",
                count, total));
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Blank line
    // ──────────────────────────────────────────────────────────────────────────
    public String formatBlankLine() {
        return " ".repeat(lineWidth);
    }

    // ──────────────────────────────────────────────────────────────────────────
    // 8100/8200 — Format monetary value
    // COBOL mask: PIC Z(10)9,99-  (leading zero suppression, comma decimal, dash for negative)
    // BR-013: monetary values use Brazilian format with . thousand-sep and , decimal-sep
    // ──────────────────────────────────────────────────────────────────────────
    String formatMonetary(BigDecimal value) {
        if (value == null) return String.format("%14s", "0,00");
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(new Locale("pt", "BR"));
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');
        boolean negative = value.compareTo(BigDecimal.ZERO) < 0;
        // Use absolute value for formatting, append '-' suffix like COBOL picture
        DecimalFormat df = new DecimalFormat("#,##0.00", symbols);
        String formatted = df.format(value.abs()) + (negative ? "-" : " ");
        // Right-align within 14 characters to match WS-DET-VL-ORIGINAL PIC X(14)
        return String.format("%14s", formatted);
    }

    // ──────────────────────────────────────────────────────────────────────────
    // 8300 — Format quantity
    // COBOL: PIC ZZ9 — leading zero suppression, right-aligned, max 3 digits
    // BR-014
    // ──────────────────────────────────────────────────────────────────────────
    String formatQuantity(Integer value) {
        if (value == null) return "   ";
        // ZZ9: suppress leading zeros → spaces, right-aligned in 3 chars
        String raw = String.format("%3d", value);
        // Replace leading zeros with spaces (COBOL zero-suppression)
        StringBuilder sb = new StringBuilder(raw);
        for (int i = 0; i < sb.length() - 1; i++) {
            if (sb.charAt(i) == '0') sb.setCharAt(i, ' ');
            else break;
        }
        return sb.toString();
    }

    // ──────────────────────────────────────────────────────────────────────────
    // 8400 — Format due date
    // COBOL: converts AAAAMMDD → DD/MM/AAAA
    // BR-012
    // ──────────────────────────────────────────────────────────────────────────
    String formatDate(LocalDate date) {
        if (date == null) return "          ";
        // Output: DD/MM/YYYY (10 chars) — matches WS-DET-DT-VENCTO PIC X(10)
        return date.format(DATE_OUT_FMT);
    }

    /**
     * Format date from legacy YYYYMMDD string (as stored in COBOL LS-DT-PROX-VENCTO).
     * COBOL 8400: MOVE LS-DT-PROX-VENCTO(1:4) TO WS-DT-ANO-IN, etc.
     */
    public String formatDateFromString(String yyyymmdd) {
        if (yyyymmdd == null || yyyymmdd.isBlank()) return "          ";
        try {
            LocalDate d = LocalDate.parse(yyyymmdd.trim(), DATE_IN_FMT);
            return d.format(DATE_OUT_FMT);
        } catch (Exception e) {
            return yyyymmdd.substring(0, Math.min(10, yyyymmdd.length()));
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // 8500 — Format status
    // BR-015
    // ──────────────────────────────────────────────────────────────────────────
    String formatStatus(String statusCode) {
        return OperationStatusEnum.fromCode(statusCode).getDisplayName();
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Utility: pad/truncate to exactly lineWidth (BR-011)
    // ──────────────────────────────────────────────────────────────────────────
    public String pad(String line) {
        if (line == null) line = "";
        if (line.length() >= lineWidth) return line.substring(0, lineWidth);
        return String.format("%-" + lineWidth + "s", line);
    }

    private String nvl(String s) { return s == null ? "" : s; }
}
