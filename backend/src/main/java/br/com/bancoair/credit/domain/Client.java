package br.com.bancoair.credit.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.LocalDate;

/**
 * Client entity — modernized from DB2 table DB2PROD.TB_CLIENTE referenced in PGMLECRD.cbl.
 *
 * Legacy SQL (TB_CREDITO_DDL.sql):
 *   CREATE TABLE TB_CLIENTE (NR_CONTA CHAR(10), NM_CLIENTE VARCHAR(40), ...)
 *
 * Used in cursor join:
 *   INNER JOIN DB2PROD.TB_CLIENTE CLI ON CLI.NR_CONTA = OC.NR_CONTA
 */
@Entity
@Table(name = "tb_cliente")
public class Client {

    @Id
    @Column(name = "nr_conta", length = 10, nullable = false)
    @NotBlank
    @Size(max = 10)
    private String accountNumber;

    @Column(name = "nm_cliente", length = 40, nullable = false)
    @NotBlank
    @Size(max = 40)
    private String clientName;

    @Column(name = "cd_agencia", length = 4, nullable = false)
    @NotBlank
    @Size(max = 4)
    private String agencyCode;

    @Column(name = "dt_nascimento")
    private LocalDate birthDate;

    @Column(name = "nr_cpf", length = 11)
    @Size(max = 11)
    private String cpf;

    // JPA requires no-arg constructor
    protected Client() {}

    public Client(String accountNumber, String clientName, String agencyCode) {
        this.accountNumber = accountNumber;
        this.clientName = clientName;
        this.agencyCode = agencyCode;
    }

    public String getAccountNumber() { return accountNumber; }
    public void setAccountNumber(String accountNumber) { this.accountNumber = accountNumber; }

    public String getClientName() { return clientName; }
    public void setClientName(String clientName) { this.clientName = clientName; }

    public String getAgencyCode() { return agencyCode; }
    public void setAgencyCode(String agencyCode) { this.agencyCode = agencyCode; }

    public LocalDate getBirthDate() { return birthDate; }
    public void setBirthDate(LocalDate birthDate) { this.birthDate = birthDate; }

    public String getCpf() { return cpf; }
    public void setCpf(String cpf) { this.cpf = cpf; }
}
