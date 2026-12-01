package ua.lpnu.kzp;

import java.util.Locale;
import java.util.Objects;
import ua.lpnu.kzp.storage.CsvColumn;

/**
 * Спільний базовий тип книжки каталогу (варіант 1).
 *
 * <p>Містить спільні для всіх форматів поля й інваріанти: назва й автор не порожні,
 * кількість сторінок більша за нуль, ціна — скінченне невід'ємне число. Об'єкт
 * незмінний: усі поля {@code private final}, сеттерів немає.</p>
 *
 * <p>Ієрархія запечатана: дозволено лише {@link PrintedBook} та {@link ElectronicBook}.
 * Відмінна поведінка (формат, час читання) реалізується в підтипах через
 * перевизначення абстрактних методів.</p>
 */
public abstract sealed class Book permits PrintedBook, ElectronicBook {

    /** Кількість обов'язкових полів у рядку CSV: назва, автор, сторінки, ціна. */
    public static final int FIELD_COUNT = 4;

    /** Кількість полів, якщо в рядку вказано необов'язковий формат книжки. */
    public static final int FIELD_COUNT_WITH_FORMAT = 5;

    // ЛР5: анотації описують CSV-стовпці для універсального експортера; на поведінку
    // класу вони не впливають.
    @CsvColumn("назва")
    private final String title;

    @CsvColumn("автор")
    private final String author;

    @CsvColumn("сторінки")
    private final int pages;

    @CsvColumn("ціна")
    private final double price;

    /**
     * Перевіряє спільні інваріанти. Викликається з конструкторів підтипів через
     * {@code super(...)}, тому підтипи їх не дублюють.
     *
     * @param title  назва (не {@code null} і не порожня)
     * @param author автор (не {@code null} і не порожній)
     * @param pages  кількість сторінок, {@code > 0}
     * @param price  ціна у гривнях, {@code >= 0}
     * @throws NullPointerException     якщо назва або автор дорівнюють {@code null}
     * @throws IllegalArgumentException якщо порушено будь-який інший інваріант
     */
    protected Book(String title, String author, int pages, double price) {
        // Перевірка виконується у статичних методах до виклику приватного конструктора:
        // так об'єкт підтипу не може з'явитися навіть частково ініціалізованим.
        this(validTitle(title, author), author.strip(),
                validPages(pages), validPrice(price), true);
    }

    /* Присвоює вже перевірені значення (внутрішнє делегування). */
    private Book(String title, String author, int pages, double price, boolean validated) {
        this.title = title;
        this.author = author;
        this.pages = pages;
        this.price = price;
    }

    private static String validTitle(String title, String author) {
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(author, "author");
        if (title.isBlank() || author.isBlank()) {
            throw new IllegalArgumentException("порожня назва або автор");
        }
        return title.strip();
    }

    private static int validPages(int pages) {
        if (pages <= 0) {
            throw new IllegalArgumentException("кількість сторінок має бути додатною");
        }
        return pages;
    }

    private static double validPrice(double price) {
        if (price < 0 || Double.isNaN(price) || Double.isInfinite(price)) {
            throw new IllegalArgumentException("ціна не може бути від'ємною");
        }
        return price;
    }

    /**
     * Створює книжку з одного рядка CSV формату {@code назва;автор;сторінки;ціна[;формат]}.
     *
     * <p>П'яте поле необов'язкове: без нього книжка вважається друкованою, тому
     * файли ЛР1–ЛР2 читаються без змін. Метод перевіряє лише структуру рядка й
     * числовий формат; предметні правила перевіряє конструктор, а вибір підтипу
     * виконує {@link BookFormat#create(String, String, int, double)} без if за типом.</p>
     *
     * @param line рядок CSV без символу кінця рядка
     * @return коректна книжка відповідного підтипу
     * @throws IllegalArgumentException з поясненням причини, якщо рядок хибний
     */
    public static Book fromCsv(String line) {
        if (line == null || line.isBlank()) {
            throw new IllegalArgumentException("порожній рядок");
        }
        String[] fields = line.split(";", -1);
        if (fields.length != FIELD_COUNT && fields.length != FIELD_COUNT_WITH_FORMAT) {
            throw new IllegalArgumentException(
                    "очікується %d поля, отримано %d".formatted(FIELD_COUNT, fields.length));
        }
        BookFormat format = fields.length == FIELD_COUNT_WITH_FORMAT
                ? BookFormat.fromCode(fields[4])
                : BookFormat.PRINTED;
        int pages;
        double price;
        try {
            pages = Integer.parseInt(fields[2].strip());
            price = Double.parseDouble(fields[3].strip());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("числове поле має помилковий формат", exception);
        }
        return format.create(fields[0], fields[1], pages, price);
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

    /**
     * Повертає формат книжки. Кожен підтип повертає власну константу.
     *
     * @return формат (друкована чи електронна)
     */
    public abstract BookFormat format();

    /**
     * Оцінює час читання книжки — поліморфна операція варіанта 1.
     *
     * @return орієнтовний час читання в годинах
     */
    public abstract double readingHours();

    /**
     * Порівнює книжки за класом (підтипом) і всіма чотирма полями.
     *
     * <p>Друкована й електронна книжки з однаковими даними не рівні: це різні
     * товари каталогу з різною поведінкою.</p>
     */
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (other == null || getClass() != other.getClass()) {
            return false;
        }
        Book book = (Book) other;
        return pages == book.pages
                && Double.compare(price, book.price) == 0
                && title.equals(book.title)
                && author.equals(book.author);
    }

    @Override
    public int hashCode() {
        return Objects.hash(getClass(), title, author, pages, price);
    }

    /**
     * Повертає опис для журналів і налагодження (не формат CSV).
     *
     * @return рядок із ціною у форматі з двома знаками після крапки
     */
    @Override
    public final String toString() {
        return String.format(Locale.ROOT, "Book[title=%s, author=%s, pages=%d, price=%.2f]",
                title, author, pages, price);
    }

    /**
     * Будівник книжки. Не обходить перевірок: {@link #build()} викликає конструктор
     * підтипу, а той — конструктор {@link Book}, тому некоректні значення відхиляються.
     */
    public static final class Builder {

        private String title;
        private String author;
        private int pages;
        private double price;
        private BookFormat format = BookFormat.PRINTED;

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
         * @param value формат книжки (за замовчуванням друкована)
         * @return цей самий будівник
         */
        public Builder format(BookFormat value) {
            this.format = Objects.requireNonNull(value, "format");
            return this;
        }

        /**
         * Створює книжку через конструктор підтипу з повною перевіркою.
         *
         * @return нова незмінна книжка
         * @throws NullPointerException     якщо не задано назву або автора
         * @throws IllegalArgumentException якщо значення порушують інваріанти
         */
        public Book build() {
            return format.create(title, author, pages, price);
        }
    }
}
