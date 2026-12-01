package ua.lpnu.kzp;

import java.util.Locale;
import java.util.Objects;

/**
 * Книжка з каталогу (клас-сутність варіанта 1).
 *
 * <p>Об'єкт повністю незмінний: усі поля {@code private final}, сеттерів немає.
 * Інваріанти перевіряються в конструкторі, тому існувати може лише коректна книжка:
 * назва й автор не порожні, кількість сторінок більша за нуль, ціна — скінченне
 * невід'ємне число.</p>
 */
public final class Book {

    /** Кількість полів у рядку CSV: назва, автор, сторінки, ціна. */
    public static final int FIELD_COUNT = 4;

    private final String title;
    private final String author;
    private final int pages;
    private final double price;

    /**
     * Створює книжку та перевіряє всі інваріанти.
     *
     * @param title  назва (не {@code null} і не порожня)
     * @param author автор (не {@code null} і не порожній)
     * @param pages  кількість сторінок, {@code > 0}
     * @param price  ціна у гривнях, {@code >= 0}
     * @throws NullPointerException     якщо назва або автор дорівнюють {@code null}
     * @throws IllegalArgumentException якщо порушено будь-який інший інваріант
     */
    public Book(String title, String author, int pages, double price) {
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(author, "author");
        if (title.isBlank() || author.isBlank()) {
            throw new IllegalArgumentException("порожня назва або автор");
        }
        if (pages <= 0) {
            throw new IllegalArgumentException("кількість сторінок має бути додатною");
        }
        if (price < 0 || Double.isNaN(price) || Double.isInfinite(price)) {
            throw new IllegalArgumentException("ціна не може бути від'ємною");
        }
        this.title = title.strip();
        this.author = author.strip();
        this.pages = pages;
        this.price = price;
    }

    /**
     * Створює книжку з одного рядка CSV формату {@code назва;автор;сторінки;ціна}.
     *
     * <p>Метод перевіряє лише структуру рядка й числовий формат; предметні
     * правила перевіряє конструктор, тож вони не дублюються.</p>
     *
     * @param line рядок CSV без символу кінця рядка
     * @return коректна книжка
     * @throws IllegalArgumentException з поясненням причини, якщо рядок хибний
     */
    public static Book fromCsv(String line) {
        if (line == null || line.isBlank()) {
            throw new IllegalArgumentException("порожній рядок");
        }
        String[] fields = line.split(";", -1);
        if (fields.length != FIELD_COUNT) {
            throw new IllegalArgumentException(
                    "очікується %d поля, отримано %d".formatted(FIELD_COUNT, fields.length));
        }
        int pages;
        double price;
        try {
            pages = Integer.parseInt(fields[2].strip());
            price = Double.parseDouble(fields[3].strip());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("числове поле має помилковий формат", exception);
        }
        return new Book(fields[0], fields[1], pages, price);
    }

    /**
     * Повертає будівник для покрокового створення книжки.
     *
     * @return новий порожній будівник
     */
    public static Builder builder() {
        return new Builder();
    }

    /** @return назва книжки */
    public String title() {
        return title;
    }

    /** @return автор книжки */
    public String author() {
        return author;
    }

    /** @return кількість сторінок */
    public int pages() {
        return pages;
    }

    /** @return ціна у гривнях */
    public double price() {
        return price;
    }

    /** @return пара «сторінки — ціна» для обчислення показників */
    public PagePrice pagePrice() {
        return new PagePrice(pages, price);
    }

    /** @return підпис для звіту у форматі «Назва (Автор)» */
    public String displayName() {
        return title + " (" + author + ")";
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Book book)) {
            return false;
        }
        return pages == book.pages
                && Double.compare(price, book.price) == 0
                && title.equals(book.title)
                && author.equals(book.author);
    }

    @Override
    public int hashCode() {
        return Objects.hash(title, author, pages, price);
    }

    /**
     * Повертає опис для журналів і налагодження (не формат CSV).
     *
     * @return рядок із ціною у форматі з двома знаками після крапки
     */
    @Override
    public String toString() {
        return String.format(Locale.ROOT, "Book[title=%s, author=%s, pages=%d, price=%.2f]",
                title, author, pages, price);
    }

    /**
     * Будівник книжки. Не обходить перевірок: {@link #build()} викликає конструктор
     * {@link Book}, тому некоректний набір значень так само відхиляється.
     */
    public static final class Builder {

        private String title;
        private String author;
        private int pages;
        private double price;

        private Builder() {
        }

        /**
         * @param value назва
         * @return цей самий будівник
         */
        public Builder title(String value) {
            this.title = value;
            return this;
        }

        /**
         * @param value автор
         * @return цей самий будівник
         */
        public Builder author(String value) {
            this.author = value;
            return this;
        }

        /**
         * @param value кількість сторінок
         * @return цей самий будівник
         */
        public Builder pages(int value) {
            this.pages = value;
            return this;
        }

        /**
         * @param value ціна
         * @return цей самий будівник
         */
        public Builder price(double value) {
            this.price = value;
            return this;
        }

        /**
         * Створює книжку через конструктор із повною перевіркою.
         *
         * @return нова незмінна книжка
         * @throws NullPointerException     якщо не задано назву або автора
         * @throws IllegalArgumentException якщо значення порушують інваріанти
         */
        public Book build() {
            return new Book(title, author, pages, price);
        }
    }
}
