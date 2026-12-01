package br.com.bancoair.credit.repository;

import br.com.bancoair.credit.domain.CreditOperation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

/**
 * Credit operation repository — modernized from COBOL cursor in PGMLECRD.cbl.
 *
 * Legacy DB2 cursor:
 *   DECLARE CUR-OPERACOES CURSOR FOR
 *     SELECT ... FROM TB_OPERACAO_CREDITO OC
 *     INNER JOIN TB_CLIENTE CLI ON CLI.NR_CONTA = OC.NR_CONTA
 *     WHERE OC.NR_CONTA    = :HV-NR-CONTA          -- param
 *       AND OC.CD_AGENCIA  = :HV-CD-AGENCIA         -- BR-004 (derived from account)
 *       AND OC.CD_STATUS   IN ('A', 'I')             -- BR-001
 *       AND OC.DT_REFERENCIA <= DATE(:HV-DT-REFERENCIA)  -- BR-002
 *     ORDER BY OC.CD_MODALIDADE, OC.NR_CONTRATO     -- BR-003
 *     WITH UR                                        -- BR-007 (readOnly=true equivalent)
 */
@Repository
public interface CreditOperationRepository extends JpaRepository<CreditOperation, Long> {

    /**
     * BR-001: only A (Ativo) and I (Inadimplente) statuses.
     * BR-002: referenceDate filter.
     * BR-003: order by modalityCode, contractNumber.
     * BR-004: agencyCode derived from accountNumber first 4 chars (set on entity creation).
     */
    @Query("""
            SELECT o FROM CreditOperation o
            WHERE o.accountNumber = :accountNumber
              AND o.agencyCode    = :agencyCode
              AND o.status        IN ('A', 'I')
              AND o.referenceDate <= :referenceDate
            ORDER BY o.modalityCode ASC, o.contractNumber ASC
            """)
    List<CreditOperation> findActiveAndInactiveByAccountAndAgency(
            @Param("accountNumber") String accountNumber,
            @Param("agencyCode") String agencyCode,
            @Param("referenceDate") LocalDate referenceDate
    );

    /** Find all operations for an account regardless of status (for listing screen) */
    List<CreditOperation> findByAccountNumberOrderByModalityCodeAscContractNumberAsc(String accountNumber);

    /** Find by account and status list */
    List<CreditOperation> findByAccountNumberAndStatusInOrderByModalityCodeAscContractNumberAsc(
            String accountNumber, List<String> statuses);
}
