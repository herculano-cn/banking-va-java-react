package br.com.bancoair.credit.service;

import br.com.bancoair.credit.dto.CreditOperationDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Statement writer service — modernized from PGMGRVEXT.cbl.
 *
 * PGMGRVEXT.cbl responsibilities:
 *   - OPEN EXTEND ARQ-SAIDA-GRV  →  openOrCreateFile()
 *   - WRITE REG-SAIDA-GRV        →  writeLine(line)
 *   - File status validation      →  IOException handling
 *   - Counter WS-CT-LINHAS-GRV   →  internal lineCount
 *
 * Format preserved: FB LRECL=132 → fixed-width 132-char lines (BR-011).
 */
@Service
public class StatementWriterService {

    private static final Logger log = LoggerFactory.getLogger(StatementWriterService.class);
    private static final int LINE_WIDTH = 132;
    private static final DateTimeFormatter FILE_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    /**
     * Write a complete statement to a file and return its path.
     * Replaces: PGMGRVEXT full lifecycle (OPEN → WRITE loop → implicit CLOSE via try-with-resources)
     *
     * @param lines  formatted 132-char lines (from StatementFormatterService)
     * @param date   reference date (used in filename — mirrors PROD.EXTRATO.CREDITO.D&DATE in JCL)
     * @param agency agency code
     * @return path of the written file
     */
    public Path writeStatement(List<String> lines, LocalDate date, String agency) throws IOException {
        String filename = String.format("EXTRATO.CREDITO.%s.%s.txt",
                agency, date.format(FILE_DATE_FMT));
        Path dir = Paths.get("./data/extratos");
        Files.createDirectories(dir);
        Path filePath = dir.resolve(filename);

        int lineCount = 0;
        try (BufferedWriter writer = Files.newBufferedWriter(filePath, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
            for (String line : lines) {
                // BR-011: each line must be exactly 132 chars
                String padded = padToWidth(line);
                writer.write(padded);
                writer.newLine();
                lineCount++;
            }
        }
        log.info("[PGMGRVEXT] Statement written — file={}, lines={}", filePath, lineCount);
        return filePath;
    }

    /**
     * Write a log file — replaces ARQ-LOG sequential file in PGMEXTRT.cbl.
     * COBOL log line layout: WS-LINHA-LOG (hora + programa + severidade + mensagem)
     */
    public Path writeLog(List<String> logLines, LocalDate date, String agency) throws IOException {
        String filename = String.format("LOGFILE.%s.%s.txt", agency, date.format(FILE_DATE_FMT));
        Path dir = Paths.get("./data/logs");
        Files.createDirectories(dir);
        Path filePath = dir.resolve(filename);

        try (BufferedWriter writer = Files.newBufferedWriter(filePath, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
            for (String line : logLines) {
                writer.write(padToWidth(line));
                writer.newLine();
            }
        }
        return filePath;
    }

    /** Read raw content of a statement file — replaces extrato-cli.sh menu option 4 (arquivo bruto) */
    public List<String> readRaw(Path filePath) throws IOException {
        return Files.readAllLines(filePath, StandardCharsets.UTF_8);
    }

    /** Read log file with line numbering — replaces list-log.sh */
    public List<String> readLogFormatted(Path filePath) throws IOException {
        List<String> raw = Files.readAllLines(filePath, StandardCharsets.UTF_8);
        List<String> result = new ArrayList<>();
        int lineNum = 1;
        for (String line : raw) {
            // list-log.sh format: 4-digit line number + '│' separator + content
            // Mirrors list-log.sh: printf "%4d│%s\n" lineNum line
            String formatted = String.format("%4d│%s", lineNum, line);
            // Handle line wrap at 132 chars (list-log.sh behavior)
            if (formatted.length() > LINE_WIDTH) {
                while (formatted.length() > LINE_WIDTH) {
                    result.add(formatted.substring(0, LINE_WIDTH));
                    formatted = String.format("%4d│%s", lineNum, formatted.substring(LINE_WIDTH));
                }
            }
            result.add(formatted);
            lineNum++;
        }
        return result;
    }

    /** Build a log entry line — mirrors COBOL WS-LINHA-LOG structure in PGMEXTRT.cbl */
    public String buildLogEntry(String program, String severity, String message) {
        String hora = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        return padToWidth(String.format("%s %-8s %-5s %s", hora, program, severity, message));
    }

    private String padToWidth(String line) {
        if (line == null) line = "";
        if (line.length() >= LINE_WIDTH) return line.substring(0, LINE_WIDTH);
        return String.format("%-" + LINE_WIDTH + "s", line);
    }
}
