package ua.lpnu.kzp;

import java.util.Locale;

/** Формує текст звіту за обчисленими показниками незалежно від локалі ОС. */
public final class ReportFormatter {

    private ReportFormatter() {
    }

    /**
     * Створює текст звіту.
     *
     * @param processor обробник з уже обчисленими показниками
     * @return багаторядковий звіт із платформним роздільником рядків
     */
    public static String format(CatalogProcessor processor) {
        return format(processor.summary());
    }

    /**
     * Створює текст звіту з підсумку. Формат збігається з ЛР1.
     *
     * @param summary обчислені показники каталогу
     * @return багаторядковий звіт із платформним роздільником рядків
     */
    public static String format(CatalogSummary summary) {
        StringBuilder report = new StringBuilder();
        report.append(String.format(Locale.ROOT, "=== Звіт по каталогу книжок ===%n"));
        report.append(String.format(Locale.ROOT, "%-28s %d%n", "Коректних записів:", summary.validCount()));
        report.append(String.format(Locale.ROOT, "%-28s %.2f%n", "Середня кількість сторінок:", summary.averagePages()));
        Book top = summary.mostExpensive();
        if (top != null) {
            report.append(String.format(Locale.ROOT, "%-28s %s, %.2f грн%n", "Найдорожча книга:",
                    top.displayName(), top.price()));
        } else {
            report.append(String.format(Locale.ROOT, "%-28s немає даних%n", "Найдорожча книга:"));
        }
        report.append(String.format(Locale.ROOT, "%-28s %.2f грн%n", "Сумарна вартість каталогу:", summary.totalPrice()));
        report.append(String.format(Locale.ROOT, "Пропущено рядків: %d%n", summary.errors().size()));
        for (String error : summary.errors()) {
            report.append(String.format(Locale.ROOT, "  %s%n", error));
        }
        return report.toString();
    }
}
