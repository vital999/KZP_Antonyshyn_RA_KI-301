package ua.lpnu.kzp;

import java.util.IntSummaryStatistics;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Формує розділ звіту {@code --queries} з результатами п'яти потокових запитів.
 *
 * <p>Основний звіт не змінюється: розділ додається лише на запит.</p>
 */
public final class QueriesFormatter {

    private QueriesFormatter() {
    }

    /**
     * Створює текст розділу.
     *
     * @param queries запити над каталогом
     * @return багаторядковий текст із платформним роздільником рядків
     */
    public static String format(CatalogQueries queries) {
        StringBuilder text = new StringBuilder();
        text.append(String.format(Locale.ROOT, "=== Запити Stream API ===%n"));

        text.append(String.format(Locale.ROOT, "1) Від %d сторінок: %s%n", CatalogQueries.THICK_BOOK_PAGES,
                queries.withAtLeastPages(CatalogQueries.THICK_BOOK_PAGES).stream()
                        .map(Book::title)
                        .collect(Collectors.joining(", ", "[", "]"))));

        text.append(String.format(Locale.ROOT, "2) Підписи: %s%n",
                String.join("; ", queries.displayNames())));

        text.append(String.format(Locale.ROOT, "3) За форматом: %s%n",
                queries.countByFormat().entrySet().stream()
                        .map(entry -> entry.getKey().label() + " = " + entry.getValue())
                        .collect(Collectors.joining(", "))));

        IntSummaryStatistics pages = queries.pageStatistics();
        if (pages.getCount() == 0) {
            text.append(String.format(Locale.ROOT, "4) Сторінки: немає даних%n"));
        } else {
            text.append(String.format(Locale.ROOT, "4) Сторінки: n=%d, сума=%d, середнє=%.2f, мін=%d, макс=%d%n",
                    pages.getCount(), pages.getSum(), pages.getAverage(), pages.getMin(), pages.getMax()));
        }

        text.append(String.format(Locale.ROOT, "5) Top-%d за сторінками:%n", CatalogQueries.DEFAULT_TOP));
        text.append(queries.topByPages(CatalogQueries.DEFAULT_TOP).stream()
                .map(book -> String.format(Locale.ROOT, "   %4d  %s%n", book.pages(), book.displayName()))
                .collect(Collectors.joining()));
        return text.toString();
    }
}
