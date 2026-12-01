package ua.lpnu.kzp;

import java.util.List;
import java.util.Objects;

/**
 * Підсумкові показники каталогу, які потрапляють у звіт.
 *
 * @param validCount     кількість коректних записів
 * @param totals         сумарні сторінки й вартість
 * @param mostExpensive  найдорожча книжка або {@code null}, якщо записів немає
 * @param errors         повідомлення про пропущені рядки (зберігається незмінна копія)
 */
public record CatalogSummary(int validCount, PagePrice totals, Book mostExpensive, List<String> errors) {

    /**
     * Перевіряє аргументи й робить захисну копію списку помилок, бо record сам
     * по собі не гарантує глибокої незмінності.
     */
    public CatalogSummary {
        Objects.requireNonNull(totals, "totals");
        errors = List.copyOf(errors);
    }

    /** @return середня кількість сторінок або 0, якщо записів немає */
    public double averagePages() {
        return validCount == 0 ? 0.0 : (double) totals.pages() / validCount;
    }

    /** @return сумарна вартість каталогу */
    public double totalPrice() {
        return totals.price();
    }
}
