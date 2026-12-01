package br.com.bancoair.credit.domain;

/**
 * Operation status enum — modernized from COBOL paragraph 8500-FORMATAR-STATUS in PGMFMTEXT.cbl.
 *
 * Legacy source (PGMFMTEXT.cbl):
 *   EVALUATE LS-CD-STATUS
 *     WHEN 'A'  MOVE 'ACTIVE     ' TO WS-DET-CD-STATUS
 *     WHEN 'I'  MOVE 'DELINQUENT ' TO WS-DET-CD-STATUS
 *     WHEN 'Q'  MOVE 'SETTLED    ' TO WS-DET-CD-STATUS
 *     WHEN OTHER MOVE 'UNKNOWN    ' TO WS-DET-CD-STATUS
 *
 * Business Rule BR-015: Status codes A/I/Q map to ACTIVE/DELINQUENT/SETTLED.
 * The cursor in PGMLECRD only fetches A and I; Q is display-only.
 */
public enum OperationStatusEnum {

    ACTIVE("A", "ACTIVE"),
    DELINQUENT("I", "DELINQUENT"),
    SETTLED("Q", "SETTLED"),
    UNKNOWN("?", "UNKNOWN");

    private final String code;
    private final String displayName;

    OperationStatusEnum(String code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }

    public String getCode() { return code; }

    /** Padded to 11 chars to match COBOL WS-DET-CD-STATUS PIC X(11) */
    public String getDisplayName() {
        return String.format("%-11s", displayName);
    }

    public static OperationStatusEnum fromCode(String code) {
        if (code == null) return UNKNOWN;
        for (OperationStatusEnum s : values()) {
            if (s.code.equalsIgnoreCase(code.trim())) return s;
        }
        return UNKNOWN;
    }
}
