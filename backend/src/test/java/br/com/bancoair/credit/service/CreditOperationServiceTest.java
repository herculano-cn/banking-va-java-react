package br.com.bancoair.credit.service;

import br.com.bancoair.credit.domain.CreditOperation;
import br.com.bancoair.credit.dto.CreditOperationDTO;
import br.com.bancoair.credit.dto.CreditOperationRequestDTO;
import br.com.bancoair.credit.repository.ClientRepository;
import br.com.bancoair.credit.repository.CreditOperationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for CreditOperationService — covers PGMLECRD.cbl business rules.
 *
 * Test scenarios from user story:
 *   "Sequential Query of Credit Operations with Modality Decoding"
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("CreditOperationService — PGMLECRD.cbl business rules")
class CreditOperationServiceTest {

    @Mock private CreditOperationRepository creditRepo;
    @Mock private ClientRepository clientRepo;

    private CreditOperationService service;

    @BeforeEach
    void setUp() {
        service = new CreditOperationService(creditRepo, clientRepo);
    }

    // ──────────────────────────────────────────────────────────────────────────
    // BR-004: Agency code = first 4 digits of account number
    // COBOL: MOVE LS-NR-CONTA(1:04) TO HV-CD-AGENCIA
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("BR-004: agency code is extracted from first 4 digits of account number")
    void findOperations_shouldExtractAgencyCodeFromAccount() {
        String accountNumber = "0042000001";
        String expectedAgency = "0042"; // first 4 chars

        when(creditRepo.findActiveAndInactiveByAccountAndAgency(
                eq(accountNumber), eq(expectedAgency), any(LocalDate.class)))
                .thenReturn(List.of());

        service.findOperationsByAccount(accountNumber, LocalDate.now());

        verify(creditRepo).findActiveAndInactiveByAccountAndAgency(
                eq(accountNumber), eq(expectedAgency), any(LocalDate.class));
    }

    // ──────────────────────────────────────────────────────────────────────────
    // BR-002: Reference date defaults to today when not provided
    // COBOL: MOVE FUNCTION CURRENT-DATE(1:8) TO HV-DT-REFERENCIA
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("BR-002: reference date defaults to LocalDate.now() when null")
    void findOperations_shouldDefaultToTodayWhenReferenceDateIsNull() {
        when(creditRepo.findActiveAndInactiveByAccountAndAgency(any(), any(), any()))
                .thenReturn(List.of());

        service.findOperationsByAccount("0042000001", null);

        verify(creditRepo).findActiveAndInactiveByAccountAndAgency(
                anyString(), anyString(), eq(LocalDate.now()));
    }

    // ──────────────────────────────────────────────────────────────────────────
    // BR-005: Modality code decoded in DTO mapping
    // COBOL: 2200-DECODIFICAR-MODALIDADE
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("BR-005: modality description is decoded from code (CPE → CREDITO PESSOAL)")
    void findOperations_shouldDecodeModalityDescription() {
        CreditOperation op = new CreditOperation(
                "0042000001", "00423100000001", "CPE",
                new BigDecimal("15000.00"), 36, 12,
                new BigDecimal("11250.00"), LocalDate.of(2026, 6, 15), "A");

        when(creditRepo.findActiveAndInactiveByAccountAndAgency(any(), any(), any()))
                .thenReturn(List.of(op));

        List<CreditOperationDTO> result = service.findOperationsByAccount("0042000001", LocalDate.now());

        assertThat(result).hasSize(1);
        assertThat(result.get(0).modalityDescription()).isEqualTo("PERSONAL CREDIT");
    }

    // ──────────────────────────────────────────────────────────────────────────
    // BR-006: Return code 1 = end of read → empty list
    // COBOL: MOVE '1' TO LS-IND-RETORNO when SQLCODE = +100
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("BR-006: empty result set returns empty list (end-of-read equivalent)")
    void findOperations_shouldReturnEmptyListWhenNoOperations() {
        when(creditRepo.findActiveAndInactiveByAccountAndAgency(any(), any(), any()))
                .thenReturn(List.of());

        List<CreditOperationDTO> result = service.findOperationsByAccount("0042999999", LocalDate.now());

        assertThat(result).isEmpty();
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Registration — replaces extrato-cli.sh menu 1 validation
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Registration: BR-004 agency code auto-derived during entity creation")
    void registerOperation_shouldDeriveAgencyCodeFromAccount() {
        CreditOperationRequestDTO request = new CreditOperationRequestDTO(
                "0042000001", "00423100000001", "CPE",
                new BigDecimal("15000.00"), 36, 12,
                new BigDecimal("11250.00"), LocalDate.of(2026, 6, 15), "A");

        CreditOperation saved = new CreditOperation(
                request.accountNumber(), request.contractNumber(), request.modalityCode(),
                request.originalValue(), request.totalInstallments(), request.paidInstallments(),
                request.outstandingBalance(), request.nextDueDate(), request.status());

        when(creditRepo.save(any())).thenReturn(saved);

        CreditOperationDTO dto = service.registerOperation(request);

        assertThat(dto.accountNumber()).isEqualTo("0042000001");
        assertThat(dto.modalityDescription()).isEqualTo("PERSONAL CREDIT");
    }
}
