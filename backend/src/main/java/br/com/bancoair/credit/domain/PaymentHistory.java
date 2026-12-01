package br.com.bancoair.credit.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Payment history entity — modernized from DB2 table TB_HISTORICO_PAGTO (TB_CREDITO_DDL.sql).
 */
@Entity
@Table(name = "tb_historico_pagto")
public class PaymentHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "nr_contrato", referencedColumnName = "nr_contrato")
    private CreditOperation creditOperation;

    @Column(name = "nr_parcela", nullable = false)
    private Integer installmentNumber;

    @Column(name = "dt_pagamento")
    private LocalDate paymentDate;

    @Column(name = "vl_pagamento", precision = 13, scale = 2)
    private BigDecimal paymentValue;

    @Column(name = "cd_status_pagto", length = 1)
    private String paymentStatus;

    protected PaymentHistory() {}

    public Long getId() { return id; }
    public CreditOperation getCreditOperation() { return creditOperation; }
    public void setCreditOperation(CreditOperation c) { this.creditOperation = c; }
    public Integer getInstallmentNumber() { return installmentNumber; }
    public void setInstallmentNumber(Integer v) { this.installmentNumber = v; }
    public LocalDate getPaymentDate() { return paymentDate; }
    public void setPaymentDate(LocalDate v) { this.paymentDate = v; }
    public BigDecimal getPaymentValue() { return paymentValue; }
    public void setPaymentValue(BigDecimal v) { this.paymentValue = v; }
    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String v) { this.paymentStatus = v; }
}
