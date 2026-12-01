package ua.lpnu.kzp;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Перетворює рядки каталогу на об'єкти {@link Book} і обчислює показники варіанта 1.
 *
 * <p>Формат рядка: {@code title;author;pages;price}. Розбір і перевірку виконує
 * {@link Book#fromCsv(String)}; хибний рядок не зупиняє обробку, а до списку помилок
 * додається повідомлення з номером рядка та причиною.</p>
 */
public final class CatalogProcessor {

    /** Кількість полів в одному записі (залишено для сумісності з ЛР1). */
    static final int FIELD_COUNT = Book.FIELD_COUNT;

    private final List<Book> books = new ArrayList<>();
    private final List<String> errors = new ArrayList<>();

    /**
     * Обробляє всі рядки файла по черзі.
     *
     * @param lines рядки вхідного файла (нумерація у повідомленнях починається з 1)
     */
    public void processAll(List<String> lines) {
        // Номер рядка потрібен у повідомленнях, тому потік іде за індексами.
        // forEach тут — кінцева дія над станом процесора (його призначення), а не
        // накопичення результату запиту у сторонній список.
        IntStream.range(0, lines.size())
                .forEach(index -> processLine(lines.get(index), index + 1));
    }

    /**
     * Розбирає один рядок і, якщо він коректний, додає книжку до каталогу.
     *
     * <p>Помилку одного рядка перехоплено тут, а не в {@code Main}: так решта
     * файла обробляється далі. Книжка потрапляє до списку лише після повної перевірки.</p>
     *
     * @param line       текст рядка
     * @param lineNumber номер рядка для повідомлення про помилку
     * @return {@code true}, якщо запис прийнято
     */
    public boolean processLine(String line, int lineNumber) {
        try {
            books.add(Book.fromCsv(line));
            return true;
        } catch (IllegalArgumentException exception) {
            errors.add("Рядок %d: %s".formatted(lineNumber, exception.getMessage()));
            return false;
        }
    }

    /**
     * Обчислює підсумкові показники за всіма прийнятими книжками.
     *
     * @return незмінний підсумок для звіту
     */
    public CatalogSummary summary() {
        // ЛР4: цикл замінено потоками. reduce накопичує суму через незмінний record,
        // а max з BinaryOperator.maxBy залишає першу книжку серед рівних за ціною —
        // так само, як строге «>» у циклі ЛР2.
        PagePrice totals = books.stream()
                .map(Book::pagePrice)
                .reduce(PagePrice.ZERO, PagePrice::plus);
        Book mostExpensive = books.stream()
                .max(Comparator.comparingDouble(Book::price))
                .orElse(null);
        return new CatalogSummary(books.size(), totals, mostExpensive, errors);
    }

    /** @return незмінний список прийнятих книжок */
    public List<Book> books() {
        return List.copyOf(books);
    }

    /** @return кількість коректних записів */
    public int validCount() {
        return books.size();
    }

    /** @return середня кількість сторінок або 0, якщо коректних записів немає */
    public double averagePages() {
        return summary().averagePages();
    }

    /** @return назва й автор найдорожчої книги або порожній рядок */
    public String mostExpensiveTitle() {
        Book book = summary().mostExpensive();
        return book == null ? "" : book.displayName();
    }

    /** @return ціна найдорожчої книги або 0, якщо записів немає */
    public double maxPrice() {
        Book book = summary().mostExpensive();
        return book == null ? 0.0 : book.price();
    }

    /** @return сумарна вартість каталогу */
    public double totalPrice() {
        return summary().totalPrice();
    }

    /** @return незмінний список повідомлень про пропущені рядки */
    public List<String> errors() {
        return List.copyOf(errors);
    }
}
