package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

/** Тести ієрархії ЛР3: підтипи, enum, поліморфізм, equals/hashCode, sealed switch. */
class HierarchyTest {

    private final Book printed = new PrintedBook("Кобзар", "Тарас Шевченко", 300, 245.50);
    private final Book electronic = new ElectronicBook("Кобзар", "Тарас Шевченко", 300, 99.00);

    // ---------- базовий тип і підтипи ----------

    @Test
    void subtypesShareBaseFieldsAndInvariants() {
        assertEquals("Кобзар (Тарас Шевченко)", electronic.displayName());
        assertEquals(300, electronic.pages());
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> new ElectronicBook("Назва", "Автор", 0, 10));
        assertEquals("кількість сторінок має бути додатною", error.getMessage());
        assertThrows(IllegalArgumentException.class, () -> new ElectronicBook(" ", "Автор", 10, 10));
        assertThrows(IllegalArgumentException.class, () -> new PrintedBook("Назва", "Автор", 10, -1));
    }

    @Test
    void eachSubtypeReportsItsFormat() {
        assertSame(BookFormat.PRINTED, printed.format());
        assertSame(BookFormat.ELECTRONIC, electronic.format());
    }

    @Test
    void printedReadingTimeUsesTwoMinutesPerPage() {
        // 300 сторінок × 2 хв = 600 хв = 10 год
        assertEquals(10.0, printed.readingHours(), 1e-9);
    }

    @Test
    void electronicReadingTimeIncludesSetup() {
        // (6 + 300 × 1.5) хв = 456 хв = 7.6 год
        assertEquals(7.6, electronic.readingHours(), 1e-9);
    }

    @Test
    void boundaryOnePageBook() {
        assertEquals(2.0 / 60, new PrintedBook("A", "B", 1, 0).readingHours(), 1e-9);
        assertEquals(7.5 / 60, new ElectronicBook("A", "B", 1, 0).readingHours(), 1e-9);
    }

    // ---------- поліморфізм ----------

    @Test
    void subtypesBehaveDifferentlyThroughBaseType() {
        assertNotEquals(printed.readingHours(), electronic.readingHours());
    }

    @Test
    void polymorphicCollectionSumsWithoutTypeChecks() {
        List<Book> books = List.of(printed, electronic, new PrintedBook("Тигролови", "Іван Багряний", 30, 1));
        double total = 0;
        for (Book book : books) {
            total += book.readingHours();
        }
        assertEquals(10.0 + 7.6 + 1.0, total, 1e-9);
    }

    @Test
    void detailsReportCountsFormatsAndHours() {
        String details = DetailsFormatter.format(List.of(printed, electronic));
        assertTrue(details.contains("Кобзар (Тарас Шевченко) — друкована, полиця, читання ≈ 10.0 год"), details);
        assertTrue(details.contains("Кобзар (Тарас Шевченко) — електронна, файл, читання ≈ 7.6 год"), details);
        assertTrue(details.contains("Книжок (друкована):          1"), details);
        assertTrue(details.contains("Загальний час читання:       17.6 год"), details);
    }

    @Test
    void sealedSwitchCoversEverySubtype() {
        assertEquals("полиця", DetailsFormatter.storageNote(printed));
        assertEquals("файл", DetailsFormatter.storageNote(electronic));
    }

    // ---------- enum ----------

    @ParameterizedTest
    @CsvSource({
        "printed,    PRINTED",
        "ELECTRONIC, ELECTRONIC",
        "' Printed ', PRINTED",
        "друкована,  PRINTED",
        "електронна, ELECTRONIC"
    })
    void formatParsesCodesAndLabels(String text, BookFormat expected) {
        assertSame(expected, BookFormat.fromCode(text));
    }

    @Test
    void unknownFormatIsRejected() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> BookFormat.fromCode("audio"));
        assertEquals("невідомий формат книжки: audio", error.getMessage());
        assertThrows(IllegalArgumentException.class, () -> BookFormat.fromCode(""));
    }

    @ParameterizedTest
    @EnumSource(BookFormat.class)
    void formatCreatesMatchingSubtype(BookFormat format) {
        Book book = format.create("Назва", "Автор", 100, 10);
        assertSame(format, book.format());
        assertSame(format, BookFormat.fromCode(format.code()));
    }

    @Test
    void enumHasFixedSetOfValues() {
        assertEquals(2, BookFormat.values().length);
        assertEquals("друкована", BookFormat.PRINTED.label());
        assertEquals("electronic", BookFormat.ELECTRONIC.code());
    }

    // ---------- fromCsv із форматом ----------

    @Test
    void fromCsvWithoutFormatCreatesPrintedBook() {
        assertInstanceOf(PrintedBook.class, Book.fromCsv("Кобзар;Тарас Шевченко;368;245.50"));
    }

    @Test
    void fromCsvWithFormatCreatesElectronicBook() {
        Book book = Book.fromCsv("Лісова пісня;Леся Українка;160;75.00;electronic");
        assertInstanceOf(ElectronicBook.class, book);
        assertEquals(new ElectronicBook("Лісова пісня", "Леся Українка", 160, 75.0), book);
    }

    @Test
    void builderCanCreateElectronicBook() {
        Book book = Book.builder().title("A").author("B").pages(10).price(1).format(BookFormat.ELECTRONIC).build();
        assertInstanceOf(ElectronicBook.class, book);
    }

    // ---------- equals / hashCode ----------

    @Test
    void equalBooksCollapseInHashSet() {
        Set<Book> unique = new HashSet<>();
        unique.add(new PrintedBook("Кобзар", "Тарас Шевченко", 300, 245.50));
        unique.add(new PrintedBook("Кобзар", "Тарас Шевченко", 300, 245.50));
        unique.add(Book.fromCsv("Кобзар;Тарас Шевченко;300;245.50"));
        assertEquals(1, unique.size());
    }

    @Test
    void differentSubtypesWithSameDataAreNotEqual() {
        Book a = new PrintedBook("A", "B", 10, 5);
        Book b = new ElectronicBook("A", "B", 10, 5);
        assertNotEquals(a, b);
        Set<Book> set = new HashSet<>(List.of(a, b));
        assertEquals(2, set.size());
    }

    @Test
    void equalsIsReflexiveSymmetricAndHandlesNull() {
        Book a = new ElectronicBook("A", "B", 10, 5);
        Book b = new ElectronicBook("A", "B", 10, 5);
        assertEquals(a, a);
        assertEquals(a, b);
        assertEquals(b, a);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(null, a);
    }

    @Test
    void booksWorkAsHashMapKeys() {
        Map<Book, Integer> stock = new HashMap<>();
        stock.put(new PrintedBook("Кобзар", "Тарас Шевченко", 300, 245.50), 3);
        stock.merge(new PrintedBook("Кобзар", "Тарас Шевченко", 300, 245.50), 2, Integer::sum);
        assertEquals(1, stock.size());
        assertEquals(5, stock.get(printed));
    }
}
