package ua.lpnu.kzp;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * П'ять потокових запитів варіанта 1 і пошук з {@link Optional} (ЛР4).
 *
 * <p>Клас працює з незмінною копією списку книжок будь-яких підтипів через спільний
 * тип {@link Book}. Кожен запит створює новий потік, нічого не змінює в джерелі й
 * не містить ручного циклу чи перевірки підтипу.</p>
 */
public final class CatalogQueries {

    /** Мінімальна кількість сторінок для фільтра «об'ємні книжки». */
    public static final int THICK_BOOK_PAGES = 300;

    /** Типова кількість елементів у top-N. */
    public static final int DEFAULT_TOP = 5;

    /**
     * Порядок top-N: основний критерій — кількість сторінок за спаданням,
     * другорядний — назва за алфавітом, третій — автор (для стабільності).
     */
    public static final Comparator<Book> BY_PAGES_DESC_THEN_TITLE =
            Comparator.comparingInt(Book::pages).reversed()
                    .thenComparing(Book::title)
                    .thenComparing(Book::author);

    private final List<Book> books;

    /**
     * Створює набір запитів над копією списку книжок.
     *
     * @param books книжки каталогу (список копіюється, тож зміни ззовні не впливають)
     */
    public CatalogQueries(List<? extends Book> books) {
        this.books = List.copyOf(books);
    }

    /**
     * Запит 1 (filter): книжки, що мають щонайменше {@code minPages} сторінок.
     *
     * @param minPages нижня межа кількості сторінок (включно)
     * @return книжки в порядку джерела
     */
    public List<Book> withAtLeastPages(int minPages) {
        return books.stream()
                .filter(book -> book.pages() >= minPages)
                .toList();
    }

    /**
     * Запит 2 (map): підписи «Назва (Автор)» без повторів, за алфавітом.
     *
     * @return відсортований список унікальних підписів
     */
    public List<String> displayNames() {
        return books.stream()
                .map(Book::displayName)
                .distinct()
                .sorted()
                .toList();
    }

    /**
     * Запит 3 (groupingBy): кількість книжок кожного формату.
     *
     * <p>Ключ — {@link BookFormat}; результат зберігається в {@link EnumMap}, тому
     * порядок ключів збігається з порядком констант. Формати без книжок не потрапляють
     * у карту.</p>
     *
     * @return карта «формат → кількість»
     */
    public Map<BookFormat, Long> countByFormat() {
        return books.stream()
                .collect(Collectors.groupingBy(Book::format,
                        () -> new EnumMap<>(BookFormat.class),
                        Collectors.counting()));
    }

    /**
     * Запит 4 (summarizingInt): статистика кількості сторінок.
     *
     * <p>Для порожнього входу {@code count = 0}, {@code sum = 0}, {@code average = 0.0},
     * а {@code min}/{@code max} мають службові значення {@code Integer.MAX_VALUE}/
     * {@code Integer.MIN_VALUE} — тому перед виведенням перевіряється {@code count}.</p>
     *
     * @return кількість, сума, середнє, мінімум і максимум сторінок
     */
    public IntSummaryStatistics pageStatistics() {
        return books.stream()
                .collect(Collectors.summarizingInt(Book::pages));
    }

    /**
     * Запит 5 (sorted + limit): перші {@code limit} книжок за порядком
     * {@link #BY_PAGES_DESC_THEN_TITLE}.
     *
     * @param limit кількість елементів, {@code >= 0}
     * @return не більше {@code limit} книжок
     * @throws IllegalArgumentException якщо {@code limit < 0}
     */
    public List<Book> topByPages(int limit) {
        if (limit < 0) {
            throw new IllegalArgumentException("limit не може бути від'ємним");
        }
        return books.stream()
                .sorted(BY_PAGES_DESC_THEN_TITLE)
                .limit(limit)
                .toList();
    }

    /**
     * Пошук першої книжки з указаною назвою (без урахування регістру й пробілів по краях).
     *
     * @param title назва для пошуку
     * @return знайдена книжка або {@link Optional#empty()}
     */
    public Optional<Book> findByTitle(String title) {
        Objects.requireNonNull(title, "title");
        String key = title.strip();
        return books.stream()
                .filter(book -> book.title().equalsIgnoreCase(key))
                .findFirst();
    }

    /**
     * Сумарний поліморфний час читання — {@code mapToDouble} по спільному методу.
     *
     * @return сума {@link Book#readingHours()} усіх книжок
     */
    public double totalReadingHours() {
        return books.stream()
                .mapToDouble(Book::readingHours)
                .sum();
    }

    /**
     * Завдання із зірочкою: дворівневе групування «формат → автор → кількість».
     *
     * @return зовнішня карта за форматом, внутрішня — за автором в алфавітному порядку
     */
    public Map<BookFormat, Map<String, Long>> countByFormatAndAuthor() {
        return books.stream()
                .collect(Collectors.groupingBy(Book::format,
                        () -> new EnumMap<>(BookFormat.class),
                        Collectors.groupingBy(Book::author, TreeMap::new, Collectors.counting())));
    }

    /**
     * Сумарна вартість книжок кожного формату (downstream {@code summingDouble}).
     *
     * @return карта «формат → сума цін»
     */
    public Map<BookFormat, Double> totalPriceByFormat() {
        return books.stream()
                .collect(Collectors.groupingBy(Book::format,
                        () -> new EnumMap<>(BookFormat.class),
                        Collectors.summingDouble(Book::price)));
    }

    /**
     * Книжки, індексовані за підписом; при дублікатах лишається перша.
     *
     * @return карта «підпис → книжка» в алфавітному порядку
     */
    public Map<String, Book> indexByDisplayName() {
        return books.stream()
                .collect(Collectors.toMap(Book::displayName, Function.identity(),
                        (first, second) -> first, TreeMap::new));
    }
}
