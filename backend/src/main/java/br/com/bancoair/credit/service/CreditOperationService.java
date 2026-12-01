package br.com.bancoair.credit.service;

import br.com.bancoair.credit.domain.CreditOperation;
import br.com.bancoair.credit.dto.CreditOperationDTO;
import br.com.bancoair.credit.dto.CreditOperationRequestDTO;
import br.com.bancoair.credit.repository.ClientRepository;
import br.com.bancoair.credit.repository.CreditOperationRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

/**
 * Credit operation service — modernized from PGMLECRD.cbl business logic.
 *
 * Replaces:
 *   - PGMLECRD 0000-PRINCIPAL (cursor open/fetch orchestration)
 *   - PGMLECRD 1000-ABRIR-CURSOR (cursor lifecycle)
 *   - PGMLECRD 2000-FETCH-CURSOR (data retrieval)
 *   - PGMLECRD 2100-MOVER-RESULTADO (data mapping)
 *   - PGMLECRD 2200-DECODIFICAR-MODALIDADE (modality decoding BR-005)
 *   - extrato-cli.sh menu options 1 (cadastro) and 2 (listar)
 */
@Service
public class CreditOperationService {

    private final CreditOperationRepository creditRepo;
    private final ClientRepository clientRepo;

    public CreditOperationService(CreditOperationRepository creditRepo, ClientRepository clientRepo) {
        this.creditRepo = creditRepo;
        this.clientRepo = clientRepo;
    }

    /**
     * Query credit operations for an account — replaces PGMLECRD cursor (BR-001 to BR-007).
     * BR-001: status IN ('A','I')
     * BR-002: referenceDate <= today
     * BR-003: order by modalityCode, contractNumber
     * BR-004: agencyCode extracted from first 4 chars of accountNumber
     */
    @Transactional
    public List<CreditOperationDTO> findOperationsByAccount(String accountNumber, LocalDate referenceDate) {
        // BR-004: agency code = first 4 digits of account
        String agencyCode = accountNumber.substring(0, Math.min(4, accountNumber.length()));
        LocalDate refDate = referenceDate != null ? referenceDate : LocalDate.now();

        return creditRepo
                .findActiveAndInactiveByAccountAndAgency(accountNumber, agencyCode, refDate)
                .stream()
                .map(CreditOperationDTO::from)
                .toList();
    }

    /**
     * List all operations for an account (all statuses) — replaces extrato-cli.sh menu option 2.
     */
    @Transactional
    public List<CreditOperationDTO> listAllByAccount(String accountNumber) {
        return creditRepo
                .findByAccountNumberOrderByModalityCodeAscContractNumberAsc(accountNumber)
                .stream()
                .map(CreditOperationDTO::from)
                .toList();
    }

    /**
     * Register a new credit operation — replaces extrato-cli.sh menu option 1 (Cadastro).
     * Validates field sizes per COBOL constraints:
     *   conta(10), contrato(14), modalidade(3), status(1)
     */
    @Transactional
    public CreditOperationDTO registerOperation(CreditOperationRequestDTO request) {
        CreditOperation op = new CreditOperation(
                request.accountNumber(),
                request.contractNumber(),
                request.modalityCode(),
                request.originalValue(),
                request.totalInstallments(),
                request.paidInstallments(),
                request.outstandingBalance(),
                request.nextDueDate(),
                request.status()
        );
        CreditOperation saved = creditRepo.save(op);
        return CreditOperationDTO.from(saved);
    }

    /**
     * Get a single operation by ID.
     */
    @Transactional
    public CreditOperationDTO getById(Long id) {
        return creditRepo.findById(id)
                .map(CreditOperationDTO::from)
                .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException("Operation not found: " + id));
    }
}
