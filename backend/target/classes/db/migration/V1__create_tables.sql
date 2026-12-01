-- Flyway migration V1 — creates tables modernized from DB2 DDL (TB_CREDITO_DDL.sql)
-- Target database: SQLite (replacing IBM DB2 in mainframe environment)
--
-- Legacy DDL source: TB_CREDITO_DDL.sql (banking-va-cobol repository)
-- Tables: TB_CLIENTE, TB_OPERACAO_CREDITO, TB_HISTORICO_PAGTO

-- ─────────────────────────────────────────────────────────────────────────────
-- TB_CLIENTE — client account table
-- Legacy: CREATE TABLE DB2PROD.TB_CLIENTE (NR_CONTA CHAR(10) PRIMARY KEY, ...)
-- ─────────────────────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS tb_cliente (
    nr_conta        TEXT        NOT NULL PRIMARY KEY,   -- CHAR(10) — account number
    nm_cliente      TEXT        NOT NULL,                -- VARCHAR(40) — client name
    cd_agencia      TEXT        NOT NULL,                -- CHAR(4) — agency code
    dt_nascimento   DATE,                                -- birth date
    nr_cpf          TEXT                                 -- CHAR(11) — CPF (tax ID)
);

-- ─────────────────────────────────────────────────────────────────────────────
-- TB_OPERACAO_CREDITO — credit operations table
-- Legacy cursor (PGMLECRD.cbl): SELECT FROM TB_OPERACAO_CREDITO OC
--   INNER JOIN TB_CLIENTE CLI ON CLI.NR_CONTA = OC.NR_CONTA
--   WHERE OC.CD_STATUS IN ('A','I')                        -- BR-001
--     AND OC.DT_REFERENCIA <= DATE(:HV-DT-REFERENCIA)      -- BR-002
--   ORDER BY OC.CD_MODALIDADE, OC.NR_CONTRATO              -- BR-003
-- ─────────────────────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS tb_operacao_credito (
    id                  INTEGER     PRIMARY KEY AUTOINCREMENT,
    nr_conta            TEXT        NOT NULL,           -- CHAR(10) — account number
    nr_contrato         TEXT        NOT NULL,           -- CHAR(14) — contract number
    cd_modalidade       TEXT        NOT NULL,           -- CHAR(3)  — BR-005: CPE/CSG/CDC/RF/VEI/CHQ/ANT/OUT
    cd_agencia          TEXT        NOT NULL,           -- CHAR(4)  — BR-004: first 4 digits of nr_conta
    vl_original         NUMERIC(13,2),                  -- DECIMAL(13,2) — original value (COMP-3 equivalent)
    qt_parcelas         INTEGER,                        -- S9(03) — total installments
    qt_pagas            INTEGER,                        -- S9(03) — paid installments
    vl_saldo_devedor    NUMERIC(13,2),                  -- DECIMAL(13,2) — outstanding balance
    dt_prox_vencto      DATE,                           -- next due date (CHAR ISO in COBOL)
    cd_status           TEXT        NOT NULL DEFAULT 'A', -- CHAR(1): A=Active, I=Delinquent, Q=Settled
    dt_referencia       DATE        NOT NULL DEFAULT (date('now')),  -- BR-002
    FOREIGN KEY (nr_conta) REFERENCES tb_cliente(nr_conta),
    UNIQUE (nr_conta, nr_contrato)
);

-- Indexes for BR-001/BR-002/BR-003 query performance
-- Legacy: optimized with WITH UR isolation — here we use indexes
CREATE INDEX IF NOT EXISTS idx_conta_status
    ON tb_operacao_credito(nr_conta, cd_status);

CREATE INDEX IF NOT EXISTS idx_vencto
    ON tb_operacao_credito(dt_prox_vencto);

CREATE INDEX IF NOT EXISTS idx_modalidade_contrato
    ON tb_operacao_credito(cd_modalidade, nr_contrato);

-- ─────────────────────────────────────────────────────────────────────────────
-- TB_HISTORICO_PAGTO — payment history table
-- ─────────────────────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS tb_historico_pagto (
    id              INTEGER     PRIMARY KEY AUTOINCREMENT,
    nr_contrato     TEXT        NOT NULL,
    nr_parcela      INTEGER     NOT NULL,
    dt_pagamento    DATE,
    vl_pagamento    NUMERIC(13,2),
    cd_status_pagto TEXT        DEFAULT 'P',           -- P=Paid, A=Overdue
    FOREIGN KEY (nr_contrato) REFERENCES tb_operacao_credito(nr_contrato)
);
