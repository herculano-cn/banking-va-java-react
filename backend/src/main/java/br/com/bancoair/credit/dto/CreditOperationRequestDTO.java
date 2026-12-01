package br.com.bancoair.credit.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Request DTO for registering a new credit operation.
 * Replaces the CLI interactive/pipe-delimited input from extrato-cli.sh.
 *
 * Field size constraints mirror COBOL fixed-width fields:
 *   conta(10), contrato(14), modalidade(3), descricao(20), status(1)
 */
public record CreditOperationRequestDTO(
        @NotBlank @Size(max = 10)
        String accountNumber,

        @NotBlank @Size(max = 14)
        String contractNumber,

        @NotBlank @Size(max = 3)
        String modalityCode,

        @DecimalMin("0.00")
        @NotNull
        BigDecimal originalValue,

        @Min(0) @Max(999) @NotNull
        Integer totalInstallments,

        @Min(0) @Max(999) @NotNull
        Integer paidInstallments,

        @NotNull
        BigDecimal outstandingBalance,

        @NotNull
        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate nextDueDate,

        @NotBlank @Size(max = 1)
        @Pattern(regexp = "[AIQ]", message = "Status must be A (Active), I (Delinquent) or Q (Settled)")
        String status
) {}
