package ua.lpnu.kzp.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Тести екранування та документного CSV-парсера. */
class CsvParserTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '\'', value = {
        "Кобзар|Кобзар",
        "Карти, що говорять|\"Карти, що говорять\"",
        "Повість \"Fata morgana\"|\"Повість \"\"Fata morgana\"\"\"",
        "''|''"
    })
    void escapeQuotesOnlyWhenNeeded(String value, String expected) {
        assertEquals(expected, CsvExporter.escape(value));
    }

    @Test
    void escapeLineBreaks() {
        assertEquals("\"Енеїда\nчастина I\"", CsvExporter.escape("Енеїда\nчастина I"));
        assertEquals("\"a\rb\"", CsvExporter.escape("a\rb"));
    }

    @Test
    void commaInsideQuotesBelongsToValue() throws DataStorageException {
        assertEquals(List.of(List.of("A-03", "Карти, що говорять", "1988")),
                CsvParser.parseDocument("A-03,\"Карти, що говорять\",1988\r\n"));
        // split(",") дав би 4 поля — саме тому потрібен автомат.
        assertEquals(4, "A-03,\"Карти, що говорять\",1988".split(",").length);
    }

    @Test
    void doubledQuoteAndMultilineValue() throws DataStorageException {
        List<List<String>> records = CsvParser.parseDocument("a,b\r\n\"x \"\"y\"\"\",\"рядок 1\nрядок 2\"\r\n");
        assertEquals(List.of(List.of("a", "b"), List.of("x \"y\"", "рядок 1\nрядок 2")), records);
    }

    @Test
    void lineSeparatorsOfAllPlatformsAreAccepted() throws DataStorageException {
        List<List<String>> expected = List.of(List.of("a", "b"), List.of("1", "2"));
        assertEquals(expected, CsvParser.parseDocument("a,b\n1,2\n"));
        assertEquals(expected, CsvParser.parseDocument("a,b\r\n1,2\r\n"));
        assertEquals(expected, CsvParser.parseDocument("a,b\r1,2"));
    }

    @Test
    void emptyFieldsBlankLinesAndBom() throws DataStorageException {
        assertEquals(List.of(List.of("", "", "")), CsvParser.parseDocument(",,"));
        assertEquals(List.of(List.of("a"), List.of("b")), CsvParser.parseDocument("﻿a\n\n\nb\n"));
        assertEquals(List.of(List.of("")), CsvParser.parseDocument("\"\"\n"));
        assertTrue(CsvParser.parseDocument("").isEmpty());
        assertTrue(CsvParser.parseDocument("\n\r\n").isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"a,\"незакрите\n", "ab\"c,d", "\"x\"y,z"})
    void malformedDocumentsAreRejected(String text) {
        DataStorageException error = assertThrows(DataStorageException.class, () -> CsvParser.parseDocument(text));
        assertTrue(error.getMessage().startsWith("Рядок "), error.getMessage());
    }

    @Test
    void errorReportsPhysicalLineAfterMultilineValue() {
        DataStorageException error = assertThrows(DataStorageException.class,
                () -> CsvParser.parseDocument("h\n\"1\n2\"\nab\"c\n"));
        assertEquals("Рядок 4: лапка всередині значення без лапок", error.getMessage());
    }

    @Test
    void nullDocumentIsAnError() {
        assertThrows(DataStorageException.class, () -> CsvParser.parseDocument(null));
    }
}
