package ua.lpnu.kzp;

import java.util.ArrayList;
import java.util.List;

/**
 * Перевіряє рядки каталогу книжок і обчислює показники варіанта 1.
 *
 * <p>Формат рядка: {@code title;author;pages;price}. Хибний рядок не зупиняє
 * обробку: до списку помилок додається повідомлення з номером рядка та причиною.</p>
 */
public final class CatalogProcessor {

    /** Кількість полів в одному записі. */
    static final int FIELD_COUNT = 4;

    private final List<String> errors = new ArrayList<>();
    private int validCount;
    private long totalPages;
    private double totalPrice;
    private double maxPrice = Double.NEGATIVE_INFINITY;
    private String maxPriceTitle = "";

    /**
     * Обробляє всі рядки файла по черзі.
     *
     * @param lines рядки вхідного файла (нумерація у повідомленнях починається з 1)
     */
    public void processAll(List<String> lines) {
        for (int index = 0; index < lines.size(); index++) {
            processLine(lines.get(index), index + 1);
        }
    }

    /**
     * Перевіряє один рядок і, якщо він коректний, включає його в обчислення.
     *
     * @param line       текст рядка
     * @param lineNumber номер рядка для повідомлення про помилку
     * @return {@code true}, якщо запис прийнято
     */
    public boolean processLine(String line, int lineNumber) {
        if (line == null || line.isBlank()) {
            errors.add("Рядок %d: порожній рядок".formatted(lineNumber));
            return false;
        }
        String[] fields = line.split(";", -1);
        if (fields.length != FIELD_COUNT) {
            errors.add("Рядок %d: очікується %d поля, отримано %d"
                    .formatted(lineNumber, FIELD_COUNT, fields.length));
            return false;
        }
        String title = fields[0].strip();
        String author = fields[1].strip();
        if (title.isEmpty() || author.isEmpty()) {
            errors.add("Рядок %d: порожня назва або автор".formatted(lineNumber));
            return false;
        }
        int pages;
        double price;
        try {
            pages = Integer.parseInt(fields[2].strip());
            price = Double.parseDouble(fields[3].strip());
        } catch (NumberFormatException exception) {
            errors.add("Рядок %d: числове поле має помилковий формат".formatted(lineNumber));
            return false;
        }
        if (pages <= 0) {
            errors.add("Рядок %d: кількість сторінок має бути додатною".formatted(lineNumber));
            return false;
        }
        if (price < 0 || Double.isNaN(price) || Double.isInfinite(price)) {
            errors.add("Рядок %d: ціна не може бути від'ємною".formatted(lineNumber));
            return false;
        }
        // До статистики потрапляють лише записи, які пройшли всі перевірки.
        validCount++;
        totalPages += pages;
        totalPrice += price;
        if (price > maxPrice) {
            maxPrice = price;
            maxPriceTitle = title + " (" + author + ")";
        }
        return true;
    }

    /** @return кількість коректних записів */
    public int validCount() {
        return validCount;
    }

    /** @return середня кількість сторінок або 0, якщо коректних записів немає */
    public double averagePages() {
        return validCount == 0 ? 0.0 : (double) totalPages / validCount;
    }

    /** @return назва й автор найдорожчої книги або порожній рядок */
    public String mostExpensiveTitle() {
        return maxPriceTitle;
    }

    /** @return ціна найдорожчої книги або 0, якщо записів немає */
    public double maxPrice() {
        return validCount == 0 ? 0.0 : maxPrice;
    }

    /** @return сумарна вартість каталогу */
    public double totalPrice() {
        return totalPrice;
    }

    /** @return незмінний список повідомлень про пропущені рядки */
    public List<String> errors() {
        return List.copyOf(errors);
    }
}
