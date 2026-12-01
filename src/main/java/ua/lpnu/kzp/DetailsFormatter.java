package ua.lpnu.kzp;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Формує розширений звіт (режим {@code --details}) з поліморфними показниками.
 *
 * <p>Звичайний звіт ЛР1–ЛР2 не змінюється: деталі виводяться лише на запит.</p>
 */
public final class DetailsFormatter {

    private DetailsFormatter() {
    }

    /**
     * Створює текст деталей для списку книжок будь-яких підтипів.
     *
     * <p>Потік працює через спільний тип {@link Book}: {@code format()} і
     * {@code readingHours()} викликаються поліморфно, без перевірок за підтипом
     * (у ЛР4 цикл замінено на {@code map}/{@code joining} та {@link CatalogQueries}).</p>
     *
     * @param books книжки каталогу
     * @return багаторядковий текст із платформним роздільником рядків
     */
    public static String format(List<Book> books) {
        Map<BookFormat, Long> counts = new CatalogQueries(books).countByFormat();
        StringBuilder text = new StringBuilder();
        text.append(String.format(Locale.ROOT, "=== Деталі за форматами ===%n"));
        text.append(books.stream()
                .map(book -> String.format(Locale.ROOT, "  %s — %s, %s, читання ≈ %.1f год%n",
                        book.displayName(), book.format().label(), storageNote(book), book.readingHours()))
                .collect(Collectors.joining()));
        text.append(Arrays.stream(BookFormat.values())
                .map(format -> String.format(Locale.ROOT, "%-28s %d%n",
                        "Книжок (" + format.label() + "):", counts.getOrDefault(format, 0L)))
                .collect(Collectors.joining()));
        text.append(String.format(Locale.ROOT, "%-28s %.1f год%n", "Загальний час читання:",
                new CatalogQueries(books).totalReadingHours()));
        return text.toString();
    }

    /**
     * Повертає, де фізично зберігається книжка. Це питання подання (а не предметної
     * поведінки), тому воно винесене зі сутності й реалізоване через switch за
     * запечатаною ієрархією: якщо додати новий підтип у {@code permits}, компілятор
     * вимагатиме нову гілку, бо {@code default} навмисно відсутній.
     *
     * @param book книжка будь-якого дозволеного підтипу
     * @return «полиця» для друкованої, «файл» для електронної
     */
    static String storageNote(Book book) {
        return switch (book) {
            case PrintedBook printed -> "полиця";
            case ElectronicBook electronic -> "файл";
        };
    }
}
