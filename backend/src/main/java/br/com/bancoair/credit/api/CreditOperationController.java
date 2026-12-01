package br.com.bancoair.credit.api;

import br.com.bancoair.credit.dto.CreditOperationDTO;
import br.com.bancoair.credit.dto.CreditOperationRequestDTO;
import br.com.bancoair.credit.service.CreditOperationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/**
 * REST controller for credit operations — replaces extrato-cli.sh menu options 1 and 2.
 *
 * Legacy mapping:
 *   extrato-cli.sh menu 1 (Cadastro)   → POST /api/v1/operations
 *   extrato-cli.sh menu 2 (Listar)     → GET  /api/v1/operations/{account}
 *   PGMLECRD cursor query              → GET  /api/v1/operations/{account}/portfolio
 */
@RestController
@RequestMapping("/api/v1/operations")
@Tag(name = "Credit Operations", description = "Manage and query credit operations (legacy: PGMLECRD + extrato-cli.sh)")
@CrossOrigin(origins = "*")
public class CreditOperationController {

    private final CreditOperationService service;

    public CreditOperationController(CreditOperationService service) {
        this.service = service;
    }

    /**
     * Register a new credit operation.
     * Replaces: extrato-cli.sh menu 1 (Cadastro de Operações Bancárias de Crédito)
     * BR: field size validation (conta=10, contrato=14, modalidade=3, status=1)
     */
    @PostMapping
    @Operation(summary = "Register a new credit operation",
               description = "Replaces extrato-cli.sh interactive registration (menu option 1)")
    public ResponseEntity<CreditOperationDTO> registerOperation(
            @Valid @RequestBody CreditOperationRequestDTO request) {
        CreditOperationDTO created = service.registerOperation(request);
        return ResponseEntity.status(201).body(created);
    }

    /**
     * List all operations for an account.
     * Replaces: extrato-cli.sh menu 2 (Consultar e Visualizar Operações de Crédito Registradas)
     */
    @GetMapping("/{accountNumber}")
    @Operation(summary = "List all credit operations for an account",
               description = "Replaces extrato-cli.sh menu option 2 — tabular listing")
    public ResponseEntity<List<CreditOperationDTO>> listByAccount(
            @PathVariable @Parameter(description = "Account number (max 10 chars)") String accountNumber) {
        List<CreditOperationDTO> ops = service.listAllByAccount(accountNumber);
        return ResponseEntity.ok(ops);
    }

    /**
     * Query active/inactive portfolio — mirrors PGMLECRD cursor query.
     * BR-001: only A and I statuses.
     * BR-002: filter by referenceDate (defaults to today).
     * BR-003: ordered by modality, then contract.
     */
    @GetMapping("/{accountNumber}/portfolio")
    @Operation(summary = "Query credit portfolio with modality decoding",
               description = "Replaces PGMLECRD.cbl DB2 cursor — BR-001 to BR-007")
    public ResponseEntity<List<CreditOperationDTO>> getPortfolio(
            @PathVariable String accountNumber,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            @Parameter(description = "Reference date (YYYY-MM-DD). Defaults to today.") LocalDate referenceDate) {
        List<CreditOperationDTO> portfolio = service.findOperationsByAccount(accountNumber, referenceDate);
        if (portfolio.isEmpty()) {
            return ResponseEntity.noContent().build(); // BR-006: return code 1 = end of read → 204
        }
        return ResponseEntity.ok(portfolio);
    }

    /**
     * Get a single operation by ID.
     */
    @GetMapping("/id/{id}")
    @Operation(summary = "Get credit operation by ID")
    public ResponseEntity<CreditOperationDTO> getById(@PathVariable Long id) {
        return ResponseEntity.ok(service.getById(id));
    }
}
