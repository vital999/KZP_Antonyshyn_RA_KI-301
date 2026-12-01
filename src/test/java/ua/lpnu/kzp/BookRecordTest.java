package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.MalformedInputException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import ua.lpnu.kzp.storage.CsvExporter;
import ua.lpnu.kzp.storage.CsvImporter;
import ua.lpnu.kzp.storage.DataStorageException;
import ua.lpnu.kzp.storage.Repository;

/** Тести запису варіанта 1, round-trip через CSV і помилок імпорту (ЛР5). */
class BookRecordTest {

    private static final String HEADER = "автор,жанр,сторінки,назва,рік\r\n";

    private static final BookRecord KOBZAR = new BookRecord("Кобзар", "Тарас Шевченко", 1840, 368, Genre.POETRY);
    private static final BookRecord PISNIA = new BookRecord("Лісова пісня", "Леся Українка", 1911, 160, Genre.DRAMA);
    private static final BookRecord COMMA = new BookRecord("Intermezzo, \"Fata morgana\" та інші",
            "Михайло Коцюбинський", 1910, 224, Genre.STORY);
    private static final BookRecord MULTILINE = new BookRecord("Енеїда\nчастини I–VI",
            "Іван Котляревський", 1842, 304, Genre.POETRY);
    private static final BookRecord RECENT = new BookRecord("Мій дід танцював краще за всіх",
            "Катерина Бабкіна", 2021, 256, Genre.NOVEL);

    private static final List<BookRecord> RECORDS = List.of(KOBZAR, PISNIA, COMMA, MULTILINE, RECENT);

    private static List<BookRecord> parse(String text) throws DataStorageException {
        return CsvImporter.parse(text, BookRecord.class, BookRecord::fromCsv);
    }

    @Test
    void headerFollowsJavaFieldNames() throws DataStorageException {
        assertEquals("автор,жанр,сторінки,назва,рік", CsvExporter.header(BookRecord.class));
    }

    @Test
    void escapedRowsAreWrittenAsExpected() throws DataStorageException {
        String csv = CsvExporter.of(BookRecord.class).render(List.of(COMMA, MULTILINE));
        assertEquals(HEADER
                + "Михайло Коцюбинський,STORY,224,\"Intermezzo, \"\"Fata morgana\"\" та інші\",1910\r\n"
                + "Іван Котляревський,POETRY,304,\"Енеїда\nчастини I–VI\",1842\r\n", csv);
    }

    @Test
    void roundTripThroughFileRestoresEqualObjects(@TempDir Path dir) throws DataStorageException {
        Repository<BookRecord> repository = new Repository<>();
        repository.addAll(RECORDS);
        Path file = dir.resolve("records.csv");
        CsvExporter.write(file, BookRecord.class, repository.all());
        List<BookRecord> restored = CsvImporter.read(file, BookRecord.class, BookRecord::fromCsv);
        assertEquals(repository.all(), restored);
        assertEquals(RECORDS.stream().map(BookRecord::key).toList(),
                restored.stream().map(BookRecord::key).toList());
    }

    @Test
    void sampleDataFileIsExactlyWhatExporterWrites(@TempDir Path dir) throws Exception {
        Path sample = Path.of("data", "records.csv");
        List<BookRecord> records = CsvImporter.read(sample, BookRecord.class, BookRecord::fromCsv);
        assertTrue(records.size() >= 5);
        assertTrue(records.contains(COMMA) && records.contains(MULTILINE));
        Path copy = dir.resolve("copy.csv");
        CsvExporter.write(copy, BookRecord.class, records);
        // Побайтова рівність: CRLF і UTF-8 однакові на Windows, Linux і macOS.
        assertArrayEquals(Files.readAllBytes(sample), Files.readAllBytes(copy));
    }

    @Test
    void emptyFileAndHeaderOnlyAreEmptyCollections() throws Exception {
        assertEquals(List.of(), parse(""));
        assertEquals(List.of(), parse(HEADER));
        assertEquals(List.of(), CsvImporter.read(Path.of("data", "records-empty.csv"),
                BookRecord.class, BookRecord::fromCsv));
    }

    @Test
    void repositoryFindsRecentBooks() {
        Repository<BookRecord> repository = new Repository<>();
        repository.addAll(RECORDS);
        assertEquals(List.of(RECENT), repository.find(record -> record.year() >= RecordsCommand.RECENT_FROM_YEAR));
    }

    @Test
    void wrongFieldCountIsFormatError() {
        DataStorageException error = assertThrows(DataStorageException.class,
                () -> parse(HEADER + "Тарас Шевченко,POETRY,368,Кобзар\r\n"));
        assertEquals("Запис 1: очікується 5 полів, отримано 4", error.getMessage());
    }

    @Test
    void wrongHeaderIsFormatError() {
        DataStorageException error = assertThrows(DataStorageException.class,
                () -> parse("назва,автор,рік,сторінки,жанр\r\n"));
        assertTrue(error.getMessage().startsWith("Неочікуваний заголовок CSV"));
    }

    @Test
    void badNumberKeepsNumberFormatExceptionInChain() {
        DataStorageException error = assertThrows(DataStorageException.class,
                () -> parse(HEADER + "Іван Франко,STORY,сто,Захар Беркут,1883\r\n"));
        assertEquals("Запис 1: поле «сторінки»: «сто» не є цілим числом", error.getMessage());
        assertInstanceOf(DataStorageException.class, error.getCause());
        assertInstanceOf(NumberFormatException.class, error.getCause().getCause());
    }

    @Test
    void unknownGenreKeepsIllegalArgumentExceptionInChain() {
        DataStorageException error = assertThrows(DataStorageException.class,
                () -> parse(HEADER + "Іван Франко,ПОВІСТЬ,192,Захар Беркут,1883\r\n"));
        assertEquals("Запис 1: поле «жанр»: невідоме значення «ПОВІСТЬ»", error.getMessage());
        assertInstanceOf(IllegalArgumentException.class, error.getCause().getCause());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '"', ignoreLeadingAndTrailingWhitespace = false, value = {
        "\" ,POETRY,368,Кобзар,1840\"|Запис 1: порожнє поле «автор»",
        "Тарас Шевченко,POETRY,0,Кобзар,1840|Запис 1: кількість сторінок має бути додатною",
        "Тарас Шевченко,POETRY,368,Кобзар,3000|Запис 1: рік має бути в межах 1450–2100, отримано 3000"
    })
    void modelValidationIsWrappedWithCause(String row, String message) {
        DataStorageException error = assertThrows(DataStorageException.class, () -> parse(HEADER + row + "\r\n"));
        assertEquals(message, error.getMessage());
        assertInstanceOf(IllegalArgumentException.class, error.getCause());
    }

    @Test
    void brokenSampleFileReportsRecordNumber() {
        DataStorageException error = assertThrows(DataStorageException.class, () -> CsvImporter.read(
                Path.of("data", "records-broken.csv"), BookRecord.class, BookRecord::fromCsv));
        assertTrue(error.getMessage().startsWith("Запис 2: поле «сторінки»"), error.getMessage());
    }

    @Test
    void missingFileKeepsIoCause(@TempDir Path dir) {
        DataStorageException error = assertThrows(DataStorageException.class, () -> CsvImporter.read(
                dir.resolve("немає.csv"), BookRecord.class, BookRecord::fromCsv));
        assertInstanceOf(NoSuchFileException.class, error.getCause());
    }

    @Test
    void notUtf8FileKeepsMalformedInputCause(@TempDir Path dir) throws Exception {
        Path file = Files.write(dir.resolve("cp1251.csv"), "автор".getBytes("windows-1251"));
        DataStorageException error = assertThrows(DataStorageException.class,
                () -> CsvImporter.read(file, BookRecord.class, BookRecord::fromCsv));
        assertInstanceOf(MalformedInputException.class, error.getCause());
    }

    @Test
    void equalityUsesAllFields() {
        assertEquals(KOBZAR, new BookRecord(" Кобзар ", "Тарас Шевченко", 1840, 368, Genre.POETRY));
        assertEquals(KOBZAR.hashCode(), new BookRecord("Кобзар", "Тарас Шевченко", 1840, 368, Genre.POETRY).hashCode());
        assertNotEquals(KOBZAR, new BookRecord("Кобзар", "Тарас Шевченко", 1840, 368, Genre.NOVEL));
        assertNotEquals(KOBZAR, new BookRecord("Кобзар", "Тарас Шевченко", 1860, 368, Genre.POETRY));
        assertThrows(NullPointerException.class, () -> new BookRecord("a", "b", 2000, 1, null));
    }

    @Test
    void bookHierarchyIsExportedBySameExporter() throws DataStorageException {
        List<Book> books = List.of(new PrintedBook("Кобзар", "Тарас Шевченко", 368, 245.5),
                new ElectronicBook("Тигролови", "Іван Багряний", 304, 99.0));
        assertEquals("автор,сторінки,ціна,назва\r\n"
                + "Тарас Шевченко,368,245.5,Кобзар\r\n"
                + "Іван Багряний,304,99.0,Тигролови\r\n", CsvExporter.of(Book.class).render(books));
    }

    @Test
    void recordsCommandPrintsRoundTripAndErrors(@TempDir Path dir) {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(buffer, true, StandardCharsets.UTF_8);
        int code = RecordsCommand.run(Path.of("data", "records.csv"), dir.resolve("out.csv"), dir.resolve("out.json"), out);
        String text = buffer.toString(StandardCharsets.UTF_8);
        assertEquals(0, code, text);
        assertTrue(text.contains("Round-trip: відновлено 8 записів, рівні початковим: так"), text);
        assertTrue(Files.exists(dir.resolve("out.json")));

        buffer.reset();
        assertEquals(1, RecordsCommand.run(Path.of("data", "records-broken.csv"), dir.resolve("b.csv"), null, out));
        assertTrue(buffer.toString(StandardCharsets.UTF_8).contains("причина: NumberFormatException"));
    }

    @Test
    void benchmarkProducesSameCsvWithAndWithoutCache() {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        assertEquals(0, ExportBenchmark.run(500, new PrintStream(buffer, true, StandardCharsets.UTF_8)));
        assertTrue(buffer.toString(StandardCharsets.UTF_8).contains("з кешем полів"));
    }
}
