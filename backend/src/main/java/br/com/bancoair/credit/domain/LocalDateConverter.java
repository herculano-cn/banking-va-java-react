package br.com.bancoair.credit.domain;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.time.LocalDate;

/**
 * SQLite stores dates as ISO-8601 strings. The SQLite JDBC driver fails to
 * parse "YYYY-MM-DD" as a timestamp, so we handle the conversion manually.
 */
@Converter(autoApply = true)
public class LocalDateConverter implements AttributeConverter<LocalDate, String> {

    @Override
    public String convertToDatabaseColumn(LocalDate date) {
        return date == null ? null : date.toString();
    }

    @Override
    public LocalDate convertToEntityAttribute(String value) {
        if (value == null || value.isBlank()) return null;
        // SQLite may return just the date part or a full datetime string
        return LocalDate.parse(value.length() > 10 ? value.substring(0, 10) : value);
    }
}
