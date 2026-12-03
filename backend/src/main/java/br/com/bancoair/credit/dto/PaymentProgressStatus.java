package br.com.bancoair.credit.dto;

/** Explicit installment-level payment state supplied by an authoritative financial source. */
public enum PaymentProgressStatus {
    UP_TO_DATE,
    NO_DUE_DATE,
    OVERDUE_UNPAID
}
