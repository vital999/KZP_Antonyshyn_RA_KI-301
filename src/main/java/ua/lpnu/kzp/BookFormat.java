package ua.lpnu.kzp;

import java.util.Locale;

/**
 * Формат книжки — фіксований набір категорій каталогу.
 *
 * <p>Кожна константа знає свій код у CSV, підпис для звіту та вміє створити
 * книжку відповідного підтипу. Завдяки цьому {@link Book#fromCsv(String)} не містить
 * розгалуження за типом.</p>
 */
public enum BookFormat {

    /** Паперова книжка. */
    PRINTED("printed", "друкована") {
        @Override
        public Book create(String title, String author, int pages, double price) {
            return new PrintedBook(title, author, pages, price);
        }
    },

    /** Електронна книжка (файл). */
    ELECTRONIC("electronic", "електронна") {
        @Override
        public Book create(String title, String author, int pages, double price) {
            return new ElectronicBook(title, author, pages, price);
        }
    };

    private final String code;
    private final String label;

    /* Конструктор enum викликає JVM один раз для кожної константи. */
    BookFormat(String code, String label) {
        this.code = code;
        this.label = label;
    }

    /** @return код формату в CSV (латиницею, нижнім регістром) */
    public String code() {
        return code;
    }

    /** @return підпис формату українською для звіту */
    public String label() {
        return label;
    }

    /**
     * Створює книжку підтипу, що відповідає цьому формату.
     *
     * @param title  назва
     * @param author автор
     * @param pages  кількість сторінок
     * @param price  ціна
     * @return нова книжка, перевірена конструктором
     */
    public abstract Book create(String title, String author, int pages, double price);

    /**
     * Знаходить формат за кодом з CSV. Регістр і пробіли по краях не враховуються;
     * приймається як код ({@code printed}), так і український підпис ({@code друкована}).
     *
     * @param text текст п'ятого поля CSV
     * @return відповідний формат
     * @throws IllegalArgumentException якщо формат невідомий
     */
    public static BookFormat fromCode(String text) {
        String key = text == null ? "" : text.strip().toLowerCase(Locale.ROOT);
        for (BookFormat format : values()) {
            if (format.code.equals(key) || format.label.equals(key)) {
                return format;
            }
        }
        throw new IllegalArgumentException("невідомий формат книжки: " + (text == null ? "" : text.strip()));
    }
}
