package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Тести класу-сутності {@link Book}: конструктор, fromCsv, builder, toString (ЛР2).
 *
 * <p>У ЛР3 {@code Book} став абстрактним, тому {@code new Book(...)} замінено на
 * {@code new PrintedBook(...)} — друкований формат є значенням за замовчуванням.
 * Рядок із п'ятьма полями тепер означає формат, тож очікуване повідомлення для
 * {@code a;b;1;2;3} змінено, а перевірку зайвих полів перенесено на шість полів.</p>
 */
class BookTest {

    @Test
    void constructorStoresValidValues() {
        // Arrange + Act
        Book book = new PrintedBook("Кобзар", "Тарас Шевченко", 368, 245.50);
        // Assert
        assertEquals("Кобзар", book.title());
        assertEquals("Тарас Шевченко", book.author());
        assertEquals(368, book.pages());
        assertEquals(245.50, book.price(), 1e-9);
        assertEquals("Кобзар (Тарас Шевченко)", book.displayName());
    }

    @Test
    void constructorStripsSpacesAroundText() {
        Book book = new PrintedBook("  Кобзар ", " Тарас Шевченко  ", 1, 0);
        assertEquals("Кобзар", book.title());
        assertEquals("Тарас Шевченко", book.author());
    }

    @Test
    void boundaryValuesAreAccepted() {
        // Граничні значення: 1 сторінка та нульова ціна (безкоштовна книжка).
        Book book = new PrintedBook("Брошура", "Автор", 1, 0.0);
        assertEquals(1, book.pages());
        assertEquals(0.0, book.price(), 0.0);
    }

    @ParameterizedTest
    @CsvSource({
        "'',        Автор, 10, 1.0, порожня назва або автор",
        "'   ',     Автор, 10, 1.0, порожня назва або автор",
        "Назва,     '',    10, 1.0, порожня назва або автор",
        "Назва,     Автор, 0,  1.0, кількість сторінок має бути додатною",
        "Назва,     Автор, -5, 1.0, кількість сторінок має бути додатною",
        "Назва,     Автор, 10, -0.01, ціна не може бути від'ємною",
        "Назва,     Автор, 10, NaN, ціна не може бути від'ємною",
        "Назва,     Автор, 10, Infinity, ціна не може бути від'ємною"
    })
    void constructorRejectsInvalidValues(String title, String author, int pages, double price, String message) {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> new PrintedBook(title, author, pages, price));
        assertEquals(message, error.getMessage());
    }

    @Test
    void constructorRejectsNullText() {
        assertThrows(NullPointerException.class, () -> new PrintedBook(null, "Автор", 1, 1));
        assertThrows(NullPointerException.class, () -> new PrintedBook("Назва", null, 1, 1));
    }

    @Test
    void fromCsvParsesValidLine() {
        Book book = Book.fromCsv("Тигролови;Іван Багряний;304;189.00");
        assertEquals(new PrintedBook("Тигролови", "Іван Багряний", 304, 189.0), book);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "Місто;Валер'ян Підмогильний;352       | очікується 4 поля, отримано 3",
        "a;b;1;2;3;4                           | очікується 4 поля, отримано 6",
        "a;b;1;2;3                             | невідомий формат книжки: 3",
        "Захар Беркут;Іван Франко;двісті;150.00 | числове поле має помилковий формат",
        "Назва;Автор;10;12,50                  | числове поле має помилковий формат",
        ";Невідомий автор;100;50.00            | порожня назва або автор",
        "Intermezzo;Коцюбинський;48;-15.00     | ціна не може бути від'ємною"
    })
    void fromCsvRejectsInvalidLines(String line, String message) {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> Book.fromCsv(line));
        assertEquals(message, error.getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void fromCsvRejectsBlankLine(String line) {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> Book.fromCsv(line));
        assertEquals("порожній рядок", error.getMessage());
    }

    @Test
    void toStringUsesDotAsDecimalSeparator() {
        Book book = new PrintedBook("Кобзар", "Тарас Шевченко", 368, 245.5);
        assertEquals("Book[title=Кобзар, author=Тарас Шевченко, pages=368, price=245.50]", book.toString());
    }

    @Test
    void equalBooksHaveEqualHashCodes() {
        Book first = new PrintedBook("A", "B", 10, 1.5);
        Book second = new PrintedBook("A", "B", 10, 1.5);
        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertNotEquals(first, new PrintedBook("A", "B", 11, 1.5));
    }

    @Test
    void builderCreatesSameBookAsConstructor() {
        Book built = Book.builder().title("Чорна рада").author("Пантелеймон Куліш").pages(288).price(210.75).build();
        assertEquals(new PrintedBook("Чорна рада", "Пантелеймон Куліш", 288, 210.75), built);
    }

    @Test
    void builderDoesNotBypassValidation() {
        Book.Builder builder = Book.builder().title("Назва").author("Автор").pages(0).price(10);
        assertThrows(IllegalArgumentException.class, builder::build);
        assertThrows(NullPointerException.class, () -> Book.builder().pages(1).build());
    }

    @Test
    void pagePriceReflectsBook() {
        assertEquals(new PagePrice(368, 245.5), new PrintedBook("Кобзар", "Тарас Шевченко", 368, 245.5).pagePrice());
    }
}
