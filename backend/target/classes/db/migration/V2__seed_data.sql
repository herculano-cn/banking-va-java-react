-- Flyway migration V2 — seed sample data
-- Mirrors the test data included in TB_CREDITO_DDL.sql (banking-va-cobol)
-- Also replaces PGMLECRD_mock.cbl data and mock-operacoes.dat file

-- ─────────────────────────────────────────────────────────────────────────────
-- Sample clients
-- ─────────────────────────────────────────────────────────────────────────────
INSERT OR IGNORE INTO tb_cliente (nr_conta, nm_cliente, cd_agencia) VALUES
('0042000001', 'JOAO DA SILVA',          '0042'),
('0042000002', 'MARIA OLIVEIRA',         '0042'),
('0042000003', 'PEDRO SANTOS',           '0042'),
('0099000010', 'EMPRESA ALPHA LTDA',     '0099');

-- ─────────────────────────────────────────────────────────────────────────────
-- Sample credit operations
-- Data derived from mock-operacoes.dat format:
--   Account|Contract|Modality|Description|Status|OriginalValue|Balance|Installments|Paid|DueDate
-- BR-005: modalities CPE/CSG/CDC/RF/VEI/CHQ/ANT/OUT
-- BR-001: status A (Active) or I (Delinquent)
-- BR-004: cd_agencia = first 4 chars of nr_conta
-- ─────────────────────────────────────────────────────────────────────────────
INSERT OR IGNORE INTO tb_operacao_credito
    (nr_conta, nr_contrato, cd_modalidade, cd_agencia, vl_original, qt_parcelas, qt_pagas,
     vl_saldo_devedor, dt_prox_vencto, cd_status, dt_referencia)
VALUES
-- Joao da Silva — account 0042000001
('0042000001', '00423100000001', 'CPE', '0042', 15000.00, 36, 12, 11250.00, '2026-06-15', 'A', date('now')),
('0042000001', '00423100000002', 'CSG', '0042', 8500.00,  24,  8,  5666.67, '2026-06-01', 'A', date('now')),
('0042000001', '00423100000003', 'CHQ', '0042',  3000.00,  1,  0,  3000.00, '2026-05-31', 'I', date('now')),

-- Maria Oliveira — account 0042000002
('0042000002', '00423200000001', 'RF',  '0042', 250000.00, 360, 48, 218333.33, '2026-06-20', 'A', date('now')),
('0042000002', '00423200000002', 'VEI', '0042',  45000.00,  60, 24,  27000.00, '2026-06-05', 'A', date('now')),
('0042000002', '00423200000003', 'CDC', '0042',   2500.00,  12,  6,   1250.00, '2026-05-25', 'A', date('now')),

-- Pedro Santos — account 0042000003
('0042000003', '00423300000001', 'ANT', '0042',  12000.00,  6,  2,   8000.00, '2026-06-10', 'A', date('now')),
('0042000003', '00423300000002', 'OUT', '0042',   5000.00, 18,  9,   2500.00, '2026-05-28', 'I', date('now'));
