package br.com.bancoair.credit.service;

import br.com.bancoair.credit.domain.CreditModalityEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for StatementFormatterService — covers all PGMFMTEXT.cbl business rules.
 *
 * Test scenarios derived from user story acceptance criteria:
 *   - Due Date Formatting (BR-012)
 *   - Monetary Value Formatting (BR-013)
 *   - Quantity Formatting (BR-014)
 *   - Status Mapping (BR-015)
 *   - Visual Separators (BR-016)
 *   - Line exactly 132 chars (BR-011)
 */
@DisplayName("StatementFormatterService — PGMFMTEXT.cbl business rules")
class StatementFormatterServiceTest {

    private StatementFormatterService formatter;

    @BeforeEach
    void setUp() {
        formatter = new StatementFormatterService();
    }

    // ──────────────────────────────────────────────────────────────────────────
    // BR-012: Date format YYYYMMDD → DD/MM/YYYY
    // COBOL: 8400-FORMATAR-DATA-VENCTO
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("BR-012: formatDate converts LocalDate to DD/MM/YYYY")
    void formatDate_shouldConvertToBrazilianFormat() {
        LocalDate date = LocalDate.of(2026, 6, 15);
        String result = formatter.formatDate(date);
        assertThat(result).isEqualTo("15/06/2026");
    }

    @Test
    @DisplayName("BR-012: formatDate returns spaces for null")
    void formatDate_shouldHandleNull() {
        String result = formatter.formatDate(null);
        assertThat(result).hasSize(10).isBlank();
    }

    @Test
    @DisplayName("BR-012: formatDateFromString converts YYYYMMDD string to DD/MM/YYYY")
    void formatDateFromString_shouldConvertLegacyFormat() {
        String result = formatter.formatDateFromString("20260615");
        assertThat(result).isEqualTo("15/06/2026");
    }

    // ──────────────────────────────────────────────────────────────────────────
    // BR-013: Monetary format Z(10)9,99- with Brazilian separators
    // COBOL: 8100-FORMATAR-VALOR-ORIG, 8200-FORMATAR-VALOR-SALDO
    // ──────────────────────────────────────────────────────────────────────────

    @ParameterizedTest(name = "BR-013: {0} formats to {1}")
    @CsvSource({
        "15000.00,  '    15.000,00 '",
        "0.00,          '         0,00 '",
        "1234567.89, '1.234.567,89 '",
        "-500.00,       '      500,00-'"
    })
    @DisplayName("BR-013: formatMonetary applies Brazilian numeric mask")
    void formatMonetary_shouldApplyBrazilianMask(String input, String expected) {
        BigDecimal value = new BigDecimal(input.trim());
        String result = formatter.formatMonetary(value);
        assertThat(result).hasSize(14);
        assertThat(result.trim()).isEqualTo(expected.trim());
    }

    @Test
    @DisplayName("BR-013: formatMonetary returns zero string for null value")
    void formatMonetary_shouldHandleNull() {
        String result = formatter.formatMonetary(null);
        assertThat(result).hasSize(14);
    }

    // ──────────────────────────────────────────────────────────────────────────
    // BR-014: Quantity format ZZ9 — leading zero suppression
    // COBOL: 8300-FORMATAR-QUANTIDADES, PIC ZZ9
    // ──────────────────────────────────────────────────────────────────────────

    @ParameterizedTest(name = "BR-014: qty {0} → \"{1}\"")
    @CsvSource({
        "0,  '  0'",
        "5,  '  5'",
        "36, ' 36'",
        "999,'999'"
    })
    @DisplayName("BR-014: formatQuantity suppresses leading zeros (ZZ9)")
    void formatQuantity_shouldSuppressLeadingZeros(int qty, String expected) {
        String result = formatter.formatQuantity(qty);
        assertThat(result).isEqualTo(expected.replace("'",""));
    }

    @Test
    @DisplayName("BR-014: formatQuantity returns spaces for null")
    void formatQuantity_shouldHandleNull() {
        String result = formatter.formatQuantity(null);
        assertThat(result).isEqualTo("   ");
    }

    // ──────────────────────────────────────────────────────────────────────────
    // BR-015: Status codes A/I/Q/unknown
    // COBOL: 8500-FORMATAR-STATUS EVALUATE LS-CD-STATUS
    // ──────────────────────────────────────────────────────────────────────────

    @ParameterizedTest(name = "BR-015: status \"{0}\" → \"{1}\"")
    @CsvSource({
        "A, ACTIVE",
        "I, DELINQUENT",
        "Q, SETTLED",
        "X, UNKNOWN",
        " , UNKNOWN"
    })
    @DisplayName("BR-015: formatStatus maps all codes including unknown")
    void formatStatus_shouldMapAllCodes(String code, String expectedContains) {
        String result = formatter.formatStatus(code.trim().equals("") ? " " : code.trim());
        assertThat(result.trim()).isEqualTo(expectedContains);
    }

    // ──────────────────────────────────────────────────────────────────────────
    // BR-016: Separator line — 132 '=' characters
    // COBOL: WS-LIN-SEP PIC X(132) VALUE ALL '='
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("BR-016: formatSeparator returns 132 '=' characters")
    void formatSeparator_shouldReturn132EqualSigns() {
        String sep = formatter.formatSeparator();
        assertThat(sep).hasSize(132).matches("={132}");
    }

    // ──────────────────────────────────────────────────────────────────────────
    // BR-011: All lines exactly 132 chars
    // COBOL: all layout definitions PIC X(132)
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("BR-011: pad() always returns exactly 132 chars")
    void pad_shouldAlwaysReturn132Chars() {
        assertThat(formatter.pad("short")).hasSize(132);
        assertThat(formatter.pad("x".repeat(200))).hasSize(132);
        assertThat(formatter.pad(null)).hasSize(132);
        assertThat(formatter.pad("")).hasSize(132);
    }

    @Test
    @DisplayName("BR-010/BR-011: formatHeader returns 5 lines of 132 chars each")
    void formatHeader_shouldReturn5LinesOf132Chars() {
        List<String> header = formatter.formatHeader("0042", "0042000001", LocalDate.of(2026, 5, 9));
        assertThat(header).hasSize(5);
        header.forEach(line -> assertThat(line).hasSize(132));
    }

    @Test
    @DisplayName("BR-010: header line 2 contains BANCO AIR S.A. and document title")
    void formatHeader_shouldContainBankName() {
        List<String> header = formatter.formatHeader("0042", "0042000001", LocalDate.now());
        assertThat(header.get(1)).contains("BANCO AIR S.A.");
        assertThat(header.get(1)).contains("CREDIT OPERATIONS STATEMENT");
    }

    // ──────────────────────────────────────────────────────────────────────────
    // BR-005: CreditModalityEnum — 8 modalities
    // COBOL: WS-TAB-MODALIDADES-INIT in PGMLECRD.cbl
    // ──────────────────────────────────────────────────────────────────────────

    @ParameterizedTest(name = "BR-005: code \"{0}\" → description \"{1}\"")
    @CsvSource({
        "CPE, PERSONAL CREDIT",
        "CSG, PAYROLL LOAN",
        "CDC, INSTALLMENT PLAN",
        "RF,  REAL ESTATE LOAN",
        "VEI, VEHICLE LOAN",
        "CHQ, OVERDRAFT",
        "ANT, RECEIVABLES ADV.",
        "OUT, OTHERS",
        "XXX, OTHERS"   // unknown defaults to OUT (OUTROS)
    })
    @DisplayName("BR-005: CreditModalityEnum decodes all 8 legacy modalities")
    void creditModalityEnum_shouldDecodeAll8Modalities(String code, String expectedDesc) {
        CreditModalityEnum result = CreditModalityEnum.fromCode(code.trim());
        assertThat(result.getDescription()).isEqualTo(expectedDesc.trim());
    }
}
