package br.com.bancoair.credit.dto;

import br.com.bancoair.credit.domain.CreditModalityEnum;
import br.com.bancoair.credit.domain.OperationStatusEnum;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Credit operation DTO — modernized from COBOL LINKAGE SECTION LS-AREA-LEITURA in PGMLECRD.cbl.
 *
 * Legacy structure:
 *   01 LS-AREA-LEITURA.
 *     05 LS-NR-CONTA           PIC X(10)
 *     05 LS-NR-CONTRATO        PIC X(14)
 *     05 LS-CD-MODALIDADE      PIC X(03)
 *     05 LS-DS-MODALIDADE      PIC X(20)
 *     05 LS-VL-ORIGINAL        PIC 9(11)V99
 *     05 LS-QT-PARCELAS        PIC 9(03)
 *     05 LS-QT-PAGAS           PIC 9(03)
 *     05 LS-VL-SALDO-DEVEDOR   PIC 9(11)V99
 *     05 LS-DT-PROX-VENCTO     PIC X(08)
 *     05 LS-CD-STATUS          PIC X(01)
 */
public record CreditOperationDTO(
        String accountNumber,
        String contractNumber,
        String modalityCode,
        String modalityDescription,
        BigDecimal originalValue,
        Integer totalInstallments,
        Integer paidInstallments,
        BigDecimal outstandingBalance,
        @JsonFormat(pattern = "dd/MM/yyyy")
        LocalDate nextDueDate,
        String status,
        String statusDescription,
        BigDecimal principalAmortized,
        BigDecimal amortizationPercentage,
        PaymentProgressStatus paymentProgressStatus
) {
    /**
     * Factory method that maps entity → DTO with modality and status decoding.
     * Equivalent to PGMLECRD paragraph 2100-MOVER-RESULTADO + 2200-DECODIFICAR-MODALIDADE.
     */
    public static CreditOperationDTO from(br.com.bancoair.credit.domain.CreditOperation op) {
        return from(op, null, null);
    }

    /**
     * Maps an operation together with authoritative financial progress supplied by an integration.
     * The existing entity-only factory intentionally leaves this information unavailable.
     */
    public static CreditOperationDTO from(
            br.com.bancoair.credit.domain.CreditOperation op,
            BigDecimal principalAmortized,
            PaymentProgressStatus paymentProgressStatus) {
        CreditModalityEnum modality = CreditModalityEnum.fromCode(op.getModalityCode());
        OperationStatusEnum status  = OperationStatusEnum.fromCode(op.getStatus());
        return new CreditOperationDTO(
                op.getAccountNumber(),
                op.getContractNumber(),
                op.getModalityCode(),
                modality.getDescription(),
                op.getOriginalValue(),
                op.getTotalInstallments(),
                op.getPaidInstallments(),
                op.getOutstandingBalance(),
                op.getNextDueDate(),
                op.getStatus(),
                status.getDisplayName().trim(),
                principalAmortized,
                AmortizationProgress.percentage(principalAmortized, op.getOriginalValue()),
                paymentProgressStatus
        );
    }
}
