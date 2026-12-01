package ua.lpnu.kzp.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Тести анотації, рефлексивного пошуку полів і універсальних експортерів на непредметних класах. */
class CsvExporterTest {

    /** Базовий клас: анотоване поле успадковується. */
    static class Shape {
        @CsvColumn("ідентифікатор")
        private final String id;

        Shape(String id) {
            this.id = id;
        }
    }

    /** Клас, про який експортер нічого не знає наперед. */
    static final class Point extends Shape {
        @CsvColumn("ікс")
        private final double x;
        @CsvColumn("мітка")
        private final String label;
        @CsvColumn("ігрек")
        private final int y;
        @CsvColumn("статичне")
        static final String IGNORED = "static";
        private final String notExported = "секрет";

        Point(String id, double x, int y, String label) {
            super(id);
            this.x = x;
            this.y = y;
            this.label = label;
        }
    }

    /** Клас без анотованих полів. */
    static final class Plain {
        private final int value = 1;
    }

    /** Клас із повтореною назвою стовпця. */
    static final class Duplicate {
        @CsvColumn("x")
        private final int a = 1;
        @CsvColumn("x")
        private final int b = 2;
    }

    private static final List<Point> POINTS = List.of(
            new Point("p1", 1.5, -2, "звичайна"),
            new Point("p2", 0.0, 7, "з комою, і \"лапками\""),
            new Point("p3", 2.25, 0, null));

    @Test
    void annotationIsAvailableAtRuntimeOnFieldsOnly() {
        assertEquals(RetentionPolicy.RUNTIME, CsvColumn.class.getAnnotation(Retention.class).value());
        assertEquals(List.of(ElementType.FIELD), List.of(CsvColumn.class.getAnnotation(Target.class).value()));
    }

    @Test
    void fieldsAreSortedByJavaNameIncludingSuperclass() throws DataStorageException {
        // id, label, x, y — порядок за іменами полів, а не за назвами стовпців чи оголошенням.
        assertEquals(List.of("ідентифікатор", "мітка", "ікс", "ігрек"), AnnotatedFields.columns(Point.class));
        assertEquals("ідентифікатор,мітка,ікс,ігрек", CsvExporter.header(Point.class));
    }

    @Test
    void cachedFieldsAreReusedAndEqualToFreshScan() throws DataStorageException {
        assertSame(AnnotatedFields.of(Point.class), AnnotatedFields.of(Point.class));
        assertEquals(AnnotatedFields.scan(Point.class), AnnotatedFields.of(Point.class));
    }

    @Test
    void csvOfArbitraryClass() throws DataStorageException {
        String expected = "ідентифікатор,мітка,ікс,ігрек\r\n"
                + "p1,звичайна,1.5,-2\r\n"
                + "p2,\"з комою, і \"\"лапками\"\"\",0.0,7\r\n"
                + "p3,,2.25,0\r\n";
        assertEquals(expected, CsvExporter.of(Point.class).render(POINTS));
        assertEquals(expected, CsvExporter.withoutCache(Point.class).render(POINTS));
    }

    @Test
    void emptyListGivesHeaderOnly() throws DataStorageException {
        assertEquals("ідентифікатор,мітка,ікс,ігрек\r\n", CsvExporter.of(Point.class).render(List.of()));
        assertEquals("[]\n", JsonExporter.of(Point.class).render(List.of()));
    }

    @Test
    void jsonUsesSameColumnsAndTypes() throws DataStorageException {
        String expected = "[\n"
                + "  {\"ідентифікатор\": \"p1\", \"мітка\": \"звичайна\", \"ікс\": 1.5, \"ігрек\": -2},\n"
                + "  {\"ідентифікатор\": \"p2\", \"мітка\": \"з комою, і \\\"лапками\\\"\", \"ікс\": 0.0, \"ігрек\": 7},\n"
                + "  {\"ідентифікатор\": \"p3\", \"мітка\": null, \"ікс\": 2.25, \"ігрек\": 0}\n"
                + "]\n";
        assertEquals(expected, JsonExporter.of(Point.class).render(POINTS));
        assertEquals("\"a\\nb\\t\\u0001\\\\\"", JsonExporter.quote("a\nb\t\u0001\\"));
    }

    @Test
    void classWithoutAnnotatedFieldsIsAnError() {
        DataStorageException error = assertThrows(DataStorageException.class,
                () -> CsvExporter.of(Plain.class).render(List.of(new Plain())));
        assertEquals("Клас " + Plain.class.getName() + " не має полів з @CsvColumn", error.getMessage());
        assertThrows(DataStorageException.class, () -> AnnotatedFields.scan(Duplicate.class));
    }

    @Test
    void writeTruncatesOldContentAndUsesUtf8(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("nested").resolve("points.csv");
        CsvExporter.write(file, Point.class, POINTS);
        CsvExporter.write(file, Point.class, POINTS.subList(0, 1));
        assertEquals("ідентифікатор,мітка,ікс,ігрек\r\np1,звичайна,1.5,-2\r\n",
                Files.readString(file, StandardCharsets.UTF_8));
    }

    @Test
    void fileSystemErrorKeepsIoExceptionAsCause(@TempDir Path dir) throws IOException {
        Path notADirectory = Files.writeString(dir.resolve("file.txt"), "x");
        DataStorageException error = assertThrows(DataStorageException.class,
                () -> CsvExporter.write(notADirectory.resolve("out.csv"), Point.class, POINTS));
        assertInstanceOf(IOException.class, error.getCause());
        assertEquals("Не вдалося записати файл " + notADirectory.resolve("out.csv"), error.getMessage());
    }
}
