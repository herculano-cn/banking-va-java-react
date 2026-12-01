package br.com.bancoair.credit;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Banco AIR — Credit Operations System
 * Modernized from legacy COBOL programs: PGMEXTRT, PGMLECRD, PGMFMTEXT, PGMGRVEXT
 * and JCL batch job EXTCRDJ.
 */
@SpringBootApplication
@EnableScheduling
public class CreditOperationsApplication {

    public static void main(String[] args) {
        SpringApplication.run(CreditOperationsApplication.class, args);
    }
}
