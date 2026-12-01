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
        StringBuilder report = new StringBuilder();
        report.append(String.format(Locale.ROOT, "=== Звіт по каталогу книжок ===%n"));
        report.append(String.format(Locale.ROOT, "%-28s %d%n", "Коректних записів:", processor.validCount()));
        report.append(String.format(Locale.ROOT, "%-28s %.2f%n", "Середня кількість сторінок:", processor.averagePages()));
        if (processor.validCount() > 0) {
            report.append(String.format(Locale.ROOT, "%-28s %s, %.2f грн%n", "Найдорожча книга:",
                    processor.mostExpensiveTitle(), processor.maxPrice()));
        } else {
            report.append(String.format(Locale.ROOT, "%-28s немає даних%n", "Найдорожча книга:"));
        }
        report.append(String.format(Locale.ROOT, "%-28s %.2f грн%n", "Сумарна вартість каталогу:", processor.totalPrice()));
        report.append(String.format(Locale.ROOT, "Пропущено рядків: %d%n", processor.errors().size()));
        for (String error : processor.errors()) {
            report.append(String.format(Locale.ROOT, "  %s%n", error));
        }
        return report.toString();
    }
}
