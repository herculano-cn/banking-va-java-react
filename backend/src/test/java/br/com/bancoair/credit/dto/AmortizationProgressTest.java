package br.com.bancoair.credit.dto;

import br.com.bancoair.credit.domain.CreditOperation;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class AmortizationProgressTest {

    @Test
    void calculatesZeroPartialAndSettledPercentages() {
        BigDecimal original = new BigDecimal("1000.00");

        assertThat(AmortizationProgress.percentage(BigDecimal.ZERO, original))
                .isEqualByComparingTo("0.00");
        assertThat(AmortizationProgress.percentage(new BigDecimal("250.00"), original))
                .isEqualByComparingTo("25.00");
        assertThat(AmortizationProgress.percentage(original, original))
                .isEqualByComparingTo("100.00");
    }

    @Test
    void roundsHalfUpAndClampsToZeroThroughOneHundred() {
        assertThat(AmortizationProgress.percentage(BigDecimal.ONE, new BigDecimal("32")))
                .isEqualByComparingTo("3.13");
        assertThat(AmortizationProgress.percentage(new BigDecimal("-1"), new BigDecimal("3")))
                .isEqualByComparingTo("0.00");
        assertThat(AmortizationProgress.percentage(new BigDecimal("4"), new BigDecimal("3")))
                .isEqualByComparingTo("100.00");
    }

    @Test
    void returnsNullForMissingAmountsOrNonPositiveOriginalValue() {
        assertThat(AmortizationProgress.percentage(null, BigDecimal.TEN)).isNull();
        assertThat(AmortizationProgress.percentage(BigDecimal.ONE, null)).isNull();
        assertThat(AmortizationProgress.percentage(BigDecimal.ONE, BigDecimal.ZERO)).isNull();
        assertThat(AmortizationProgress.percentage(BigDecimal.ONE, new BigDecimal("-1"))).isNull();
    }

    @Test
    void entityFactoryLeavesNewProgressFieldsUnknownAndJsonKeepsLegacyFields() throws Exception {
        CreditOperation operation = operation(new BigDecimal("1000.00"));

        CreditOperationDTO dto = CreditOperationDTO.from(operation);
        assertThat(dto.principalAmortized()).isNull();
        assertThat(dto.amortizationPercentage()).isNull();
        assertThat(dto.paymentProgressStatus()).isNull();

        String json = new ObjectMapper().findAndRegisterModules().writeValueAsString(dto);
        assertThat(json).contains("\"originalValue\":1000.00")
                .contains("\"contractNumber\":\"00423100000001\"")
                .contains("\"principalAmortized\":null")
                .contains("\"amortizationPercentage\":null")
                .contains("\"paymentProgressStatus\":null");
    }

    @Test
    void overloadedFactoryMapsAndSerializesSuppliedFinancialProgressAndStatus() throws Exception {
        CreditOperationDTO dto = CreditOperationDTO.from(
                operation(new BigDecimal("1000.00")),
                new BigDecimal("325.00"),
                PaymentProgressStatus.OVERDUE_UNPAID);

        assertThat(dto.principalAmortized()).isEqualByComparingTo("325.00");
        assertThat(dto.amortizationPercentage()).isEqualByComparingTo("32.50");
        assertThat(dto.paymentProgressStatus()).isEqualTo(PaymentProgressStatus.OVERDUE_UNPAID);

        String json = new ObjectMapper().findAndRegisterModules().writeValueAsString(dto);
        assertThat(json).contains("\"principalAmortized\":325.00")
                .contains("\"amortizationPercentage\":32.50")
                .contains("\"paymentProgressStatus\":\"OVERDUE_UNPAID\"");
    }

    @Test
    void originalValueZeroKeepsPercentUnavailableEvenWithPrincipal() {
        CreditOperationDTO dto = CreditOperationDTO.from(
                operation(BigDecimal.ZERO), new BigDecimal("10.00"), PaymentProgressStatus.NO_DUE_DATE);

        assertThat(dto.principalAmortized()).isEqualByComparingTo("10.00");
        assertThat(dto.amortizationPercentage()).isNull();
        assertThat(dto.paymentProgressStatus()).isEqualTo(PaymentProgressStatus.NO_DUE_DATE);
    }

    private static CreditOperation operation(BigDecimal originalValue) {
        return new CreditOperation("0042000001", "00423100000001", "CPE",
                originalValue, 36, 12, new BigDecimal("675.00"), LocalDate.of(2026, 6, 15), "A");
    }
}
