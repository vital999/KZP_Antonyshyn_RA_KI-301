package ua.lpnu.kzp;

import java.util.Locale;

/**
 * Незмінна пара «кількість сторінок — ціна» (допоміжний record варіанта 1).
 *
 * <p>Використовується як для однієї книжки, так і для накопиченої суми по
 * каталогу: {@link #plus(PagePrice)} повертає новий об'єкт і не змінює наявні.</p>
 *
 * @param pages кількість сторінок, {@code >= 0}
 * @param price вартість у гривнях, {@code >= 0}
 */
public record PagePrice(long pages, double price) {

    /** Нульове значення — початок накопичення суми. */
    public static final PagePrice ZERO = new PagePrice(0, 0.0);

    /**
     * Компактний конструктор перевіряє, що обидва значення невід'ємні.
     *
     * @throws IllegalArgumentException якщо значення від'ємне або ціна не скінченна
     */
    public PagePrice {
        if (pages < 0) {
            throw new IllegalArgumentException("кількість сторінок не може бути від'ємною");
        }
        if (price < 0 || Double.isNaN(price) || Double.isInfinite(price)) {
            throw new IllegalArgumentException("ціна не може бути від'ємною");
        }
    }

    /**
     * Додає дві пари покомпонентно.
     *
     * @param other інша пара
     * @return нова пара із сумами сторінок і цін
     */
    public PagePrice plus(PagePrice other) {
        return new PagePrice(pages + other.pages, price + other.price);
    }

    /** @return ціна однієї сторінки або 0, якщо сторінок немає */
    public double pricePerPage() {
        return pages == 0 ? 0.0 : price / pages;
    }

    @Override
    public String toString() {
        return String.format(Locale.ROOT, "PagePrice[pages=%d, price=%.2f]", pages, price);
    }
}
