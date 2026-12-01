package br.com.bancoair.credit.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Credit operation entity — modernized from DB2 table DB2PROD.TB_OPERACAO_CREDITO.
 *
 * Legacy cursor (PGMLECRD.cbl):
 *   SELECT OC.NR_CONTA, OC.NR_CONTRATO, OC.CD_MODALIDADE,
 *          OC.VL_ORIGINAL, OC.QT_PARCELAS, OC.QT_PAGAS,
 *          OC.VL_SALDO_DEVEDOR, CHAR(OC.DT_PROX_VENCTO, ISO),
 *          OC.CD_STATUS, CLI.NM_CLIENTE
 *   FROM DB2PROD.TB_OPERACAO_CREDITO OC
 *   INNER JOIN DB2PROD.TB_CLIENTE CLI ON CLI.NR_CONTA = OC.NR_CONTA
 *   WHERE OC.NR_CONTA = :HV-NR-CONTA
 *     AND OC.CD_AGENCIA = :HV-CD-AGENCIA
 *     AND OC.CD_STATUS IN ('A','I')       -- BR-001
 *     AND OC.DT_REFERENCIA <= DATE(:HV-DT-REFERENCIA)  -- BR-002
 *   ORDER BY OC.CD_MODALIDADE, OC.NR_CONTRATO          -- BR-003
 *   WITH UR                                              -- BR-007
 *
 * COBOL field mapping:
 *   HV-VL-ORIGINAL        PIC S9(11)V99 COMP-3  → BigDecimal(13,2)
 *   HV-QT-PARCELAS        PIC S9(03) COMP-3      → Integer
 *   HV-QT-PAGAS           PIC S9(03) COMP-3      → Integer
 *   HV-VL-SALDO-DEVEDOR   PIC S9(11)V99 COMP-3   → BigDecimal(13,2)
 */
@Entity
@Table(name = "tb_operacao_credito", indexes = {
        @Index(name = "idx_conta_status", columnList = "nr_conta, cd_status"),
        @Index(name = "idx_vencto", columnList = "dt_prox_vencto")
})
public class CreditOperation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nr_conta", length = 10, nullable = false)
    @NotBlank @Size(max = 10)
    private String accountNumber;

    @Column(name = "nr_contrato", length = 14, nullable = false)
    @NotBlank @Size(max = 14)
    private String contractNumber;

    @Column(name = "cd_modalidade", length = 3, nullable = false)
    @NotBlank @Size(max = 3)
    private String modalityCode;

    /**
     * Agency code — BR-004: extracted from first 4 digits of accountNumber.
     * COBOL: MOVE LS-NR-CONTA(1:04) TO HV-CD-AGENCIA
     */
    @Column(name = "cd_agencia", length = 4, nullable = false)
    private String agencyCode;

    /** COBOL: HV-VL-ORIGINAL PIC S9(11)V99 COMP-3 */
    @Column(name = "vl_original", precision = 13, scale = 2)
    @DecimalMin("0.00")
    private BigDecimal originalValue;

    /** COBOL: HV-QT-PARCELAS PIC S9(03) COMP-3 */
    @Column(name = "qt_parcelas")
    @Min(0) @Max(999)
    private Integer totalInstallments;

    /** COBOL: HV-QT-PAGAS PIC S9(03) COMP-3 */
    @Column(name = "qt_pagas")
    @Min(0) @Max(999)
    private Integer paidInstallments;

    /** COBOL: HV-VL-SALDO-DEVEDOR PIC S9(11)V99 COMP-3 */
    @Column(name = "vl_saldo_devedor", precision = 13, scale = 2)
    private BigDecimal outstandingBalance;

    /** COBOL: HV-DT-PROX-VENCTO — stored as YYYYMMDD internally, converted via CHAR(date, ISO) */
    @Column(name = "dt_prox_vencto")
    private LocalDate nextDueDate;

    /** COBOL: HV-CD-STATUS CHAR(1) — A=Active, I=Delinquent, Q=Settled */
    @Column(name = "cd_status", length = 1, nullable = false)
    @NotBlank @Size(max = 1)
    private String status;

    @Column(name = "dt_referencia")
    private LocalDate referenceDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nr_conta", insertable = false, updatable = false)
    private Client client;

    protected CreditOperation() {}

    public CreditOperation(String accountNumber, String contractNumber, String modalityCode,
                           BigDecimal originalValue, Integer totalInstallments, Integer paidInstallments,
                           BigDecimal outstandingBalance, LocalDate nextDueDate, String status) {
        this.accountNumber = accountNumber;
        this.contractNumber = contractNumber;
        this.modalityCode = modalityCode;
        // BR-004: agency code = first 4 digits of account number
        this.agencyCode = accountNumber != null && accountNumber.length() >= 4
                ? accountNumber.substring(0, 4) : accountNumber;
        this.originalValue = originalValue;
        this.totalInstallments = totalInstallments;
        this.paidInstallments = paidInstallments;
        this.outstandingBalance = outstandingBalance;
        this.nextDueDate = nextDueDate;
        this.status = status;
        this.referenceDate = LocalDate.now();
    }

    public Long getId() { return id; }

    public String getAccountNumber() { return accountNumber; }
    public void setAccountNumber(String v) {
        this.accountNumber = v;
        // BR-004 enforced on every set
        if (v != null && v.length() >= 4) this.agencyCode = v.substring(0, 4);
    }

    public String getContractNumber() { return contractNumber; }
    public void setContractNumber(String v) { this.contractNumber = v; }

    public String getModalityCode() { return modalityCode; }
    public void setModalityCode(String v) { this.modalityCode = v; }

    public String getAgencyCode() { return agencyCode; }
    public void setAgencyCode(String v) { this.agencyCode = v; }

    public BigDecimal getOriginalValue() { return originalValue; }
    public void setOriginalValue(BigDecimal v) { this.originalValue = v; }

    public Integer getTotalInstallments() { return totalInstallments; }
    public void setTotalInstallments(Integer v) { this.totalInstallments = v; }

    public Integer getPaidInstallments() { return paidInstallments; }
    public void setPaidInstallments(Integer v) { this.paidInstallments = v; }

    public BigDecimal getOutstandingBalance() { return outstandingBalance; }
    public void setOutstandingBalance(BigDecimal v) { this.outstandingBalance = v; }

    public LocalDate getNextDueDate() { return nextDueDate; }
    public void setNextDueDate(LocalDate v) { this.nextDueDate = v; }

    public String getStatus() { return status; }
    public void setStatus(String v) { this.status = v; }

    public LocalDate getReferenceDate() { return referenceDate; }
    public void setReferenceDate(LocalDate v) { this.referenceDate = v; }

    public Client getClient() { return client; }
}
