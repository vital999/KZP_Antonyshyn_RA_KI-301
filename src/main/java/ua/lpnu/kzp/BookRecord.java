package ua.lpnu.kzp;

import java.util.Objects;
import ua.lpnu.kzp.storage.CsvColumn;
import ua.lpnu.kzp.storage.CsvRow;
import ua.lpnu.kzp.storage.DataStorageException;

/**
 * Плоский незмінний запис бібліотеки для CSV-експорту (ЛР5, варіант 1).
 *
 * <p>Поля: {@code title} (String), {@code author} (String), {@code year} (int),
 * {@code pages} (int), {@code genre} ({@link Genre}). Кожне поле позначене {@link CsvColumn};
 * експортер упорядковує стовпці за Java-іменем поля, тож заголовок CSV —
 * {@code автор,жанр,сторінки,назва,рік}. Ключ відновлення — назва + автор.</p>
 *
 * <p>Клас відповідає лише за власну валідацію та розбір запису CSV; запис файла
 * виконує універсальний експортер, який про цей клас нічого не знає.</p>
 */
public final class BookRecord {

    /** Назва стовпця назви. */
    public static final String COL_TITLE = "назва";
    /** Назва стовпця автора. */
    public static final String COL_AUTHOR = "автор";
    /** Назва стовпця року видання. */
    public static final String COL_YEAR = "рік";
    /** Назва стовпця кількості сторінок. */
    public static final String COL_PAGES = "сторінки";
    /** Назва стовпця жанру. */
    public static final String COL_GENRE = "жанр";

    /** Найменший допустимий рік (поява друкарства). */
    public static final int MIN_YEAR = 1450;
    /** Найбільший допустимий рік. */
    public static final int MAX_YEAR = 2100;

    @CsvColumn(COL_TITLE)
    private final String title;

    @CsvColumn(COL_AUTHOR)
    private final String author;

    @CsvColumn(COL_YEAR)
    private final int year;

    @CsvColumn(COL_PAGES)
    private final int pages;

    @CsvColumn(COL_GENRE)
    private final Genre genre;

    /**
     * Створює запис і перевіряє інваріанти.
     *
     * @param title  назва (не порожня; пробіли на краях відкидаються)
     * @param author автор (не порожній; пробіли на краях відкидаються)
     * @param year   рік видання, {@value #MIN_YEAR}…{@value #MAX_YEAR}
     * @param pages  кількість сторінок, {@code > 0}
     * @param genre  жанр
     * @throws NullPointerException     якщо назва, автор або жанр {@code null}
     * @throws IllegalArgumentException якщо порушено інший інваріант
     */
    public BookRecord(String title, String author, int year, int pages, Genre genre) {
        this.title = requireText(title, "назва");
        this.author = requireText(author, "автор");
        if (year < MIN_YEAR || year > MAX_YEAR) {
            throw new IllegalArgumentException("рік має бути в межах %d–%d, отримано %d"
                    .formatted(MIN_YEAR, MAX_YEAR, year));
        }
        if (pages <= 0) {
            throw new IllegalArgumentException("кількість сторінок має бути додатною");
        }
        this.year = year;
        this.pages = pages;
        this.genre = Objects.requireNonNull(genre, "genre");
    }

    private static String requireText(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException("порожнє поле «" + name + "»");
        }
        return value.strip();
    }

    /**
     * Відновлює запис із рядка CSV (предметний розбір).
     *
     * @param row запис зі значеннями за назвами стовпців
     * @return новий запис
     * @throws DataStorageException     якщо число або жанр мають хибний формат
     * @throws IllegalArgumentException якщо значення порушують інваріанти
     */
    public static BookRecord fromCsv(CsvRow row) throws DataStorageException {
        return new BookRecord(row.get(COL_TITLE), row.get(COL_AUTHOR), row.getInt(COL_YEAR),
                row.getInt(COL_PAGES), row.getEnum(COL_GENRE, Genre.class));
    }

    /** @return ключ відновлення: назва та автор */
    public String key() {
        return title + " — " + author;
    }

    /** @return назва */
    public String title() {
        return title;
    }

    /** @return автор */
    public String author() {
        return author;
    }

    /** @return рік видання */
    public int year() {
        return year;
    }

    /** @return кількість сторінок */
    public int pages() {
        return pages;
    }

    /** @return жанр */
    public Genre genre() {
        return genre;
    }

    /** Рівність за всіма полями: потрібна для порівняння початкових і відновлених записів. */
    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof BookRecord that
                && year == that.year && pages == that.pages && genre == that.genre
                && title.equals(that.title) && author.equals(that.author);
    }

    @Override
    public int hashCode() {
        return Objects.hash(title, author, year, pages, genre);
    }

    @Override
    public String toString() {
        return "BookRecord[title=%s, author=%s, year=%d, pages=%d, genre=%s]"
                .formatted(title, author, year, pages, genre);
    }
}
