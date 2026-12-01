package ua.lpnu.kzp;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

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
     * <p>Цикл працює через спільний тип {@link Book}: {@code format()} і
     * {@code readingHours()} викликаються поліморфно, без перевірок за підтипом.</p>
     *
     * @param books книжки каталогу
     * @return багаторядковий текст із платформним роздільником рядків
     */
    public static String format(List<Book> books) {
        StringBuilder text = new StringBuilder();
        Map<BookFormat, Integer> counts = new EnumMap<>(BookFormat.class);
        double totalHours = 0.0;
        text.append(String.format(Locale.ROOT, "=== Деталі за форматами ===%n"));
        for (Book book : books) {
            double hours = book.readingHours();
            totalHours += hours;
            counts.merge(book.format(), 1, Integer::sum);
            text.append(String.format(Locale.ROOT, "  %s — %s, %s, читання ≈ %.1f год%n",
                    book.displayName(), book.format().label(), storageNote(book), hours));
        }
        for (BookFormat format : BookFormat.values()) {
            text.append(String.format(Locale.ROOT, "%-28s %d%n",
                    "Книжок (" + format.label() + "):", counts.getOrDefault(format, 0)));
        }
        text.append(String.format(Locale.ROOT, "%-28s %.1f год%n", "Загальний час читання:", totalHours));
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
