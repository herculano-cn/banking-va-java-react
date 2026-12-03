package br.com.bancoair.credit.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Calculation helpers for principal amortization supplied by a financial source. */
public final class AmortizationProgress {

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    private AmortizationProgress() {
    }

    /** Returns null unless both amounts are available and the original principal is positive. */
    public static BigDecimal percentage(BigDecimal principalAmortized, BigDecimal originalValue) {
        if (principalAmortized == null || originalValue == null || originalValue.signum() <= 0) {
            return null;
        }

        BigDecimal percentage = principalAmortized
                .multiply(ONE_HUNDRED)
                .divide(originalValue, 2, RoundingMode.HALF_UP);
        return percentage.max(BigDecimal.ZERO).min(ONE_HUNDRED);
    }
}
