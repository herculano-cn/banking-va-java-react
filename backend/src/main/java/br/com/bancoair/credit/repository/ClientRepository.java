package br.com.bancoair.credit.repository;

import br.com.bancoair.credit.domain.Client;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Client repository — modernized from DB2 TB_CLIENTE join in PGMLECRD.cbl.
 */
@Repository
public interface ClientRepository extends JpaRepository<Client, String> {
    Optional<Client> findByAccountNumber(String accountNumber);
}
