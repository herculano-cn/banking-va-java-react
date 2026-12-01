package br.com.bancoair.credit.domain;

/**
 * Credit modality enum — modernized from COBOL table WS-TAB-MODALIDADES-INIT in PGMLECRD.cbl.
 *
 * Legacy source (PGMLECRD.cbl lines ~60-70):
 *   05 FILLER PIC X(23) VALUE 'CPEPERSONAL CREDIT     '.
 *   05 FILLER PIC X(23) VALUE 'CSGPAYROLL LOAN        '.
 *   05 FILLER PIC X(23) VALUE 'CDCINSTALLMENT PLAN    '.
 *   05 FILLER PIC X(23) VALUE 'RFIREAL ESTATE LOAN    '.
 *   05 FILLER PIC X(23) VALUE 'VEIVEHICLE LOAN        '.
 *   05 FILLER PIC X(23) VALUE 'CHQOVERDRAFT           '.
 *   05 FILLER PIC X(23) VALUE 'ANTRECEIVABLES ADV.    '.
 *   05 FILLER PIC X(23) VALUE 'OUTOTHERS              '.
 *
 * Business Rule BR-005: Exactly 8 modality codes must be supported.
 */
public enum CreditModalityEnum {

    CPE("CPE", "PERSONAL CREDIT"),
    CSG("CSG", "PAYROLL LOAN"),
    CDC("CDC", "INSTALLMENT PLAN"),
    RF("RF",  "REAL ESTATE LOAN"),
    VEI("VEI", "VEHICLE LOAN"),
    CHQ("CHQ", "OVERDRAFT"),
    ANT("ANT", "RECEIVABLES ADV."),
    OUT("OUT", "OTHERS");

    private final String code;
    private final String description;

    CreditModalityEnum(String code, String description) {
        this.code = code;
        this.description = description;
    }

    public String getCode() { return code; }
    public String getDescription() { return description; }

    /**
     * Resolve modality from 3-char code — equivalent to COBOL paragraph 2200-DECODIFICAR-MODALIDADE.
     * Returns OUT (OTHERS) when code is unknown, mirroring the COBOL fallback:
     *   MOVE 'OTHERS' TO LS-DS-MODALIDADE
     */
    public static CreditModalityEnum fromCode(String code) {
        if (code == null) return OUT;
        for (CreditModalityEnum m : values()) {
            if (m.code.equalsIgnoreCase(code.trim())) return m;
        }
        return OUT;
    }
}
