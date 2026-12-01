package ua.lpnu.kzp;

/**
 * Друкована (паперова) книжка.
 *
 * <p>Час читання розраховано на темп {@value #MINUTES_PER_PAGE} хв на сторінку.</p>
 */
public final class PrintedBook extends Book {

    /** Середній час читання однієї паперової сторінки, хв. */
    public static final double MINUTES_PER_PAGE = 2.0;

    /**
     * Створює друковану книжку. Спільні інваріанти перевіряє {@link Book}.
     *
     * @param title  назва
     * @param author автор
     * @param pages  кількість сторінок, {@code > 0}
     * @param price  ціна, {@code >= 0}
     */
    public PrintedBook(String title, String author, int pages, double price) {
        super(title, author, pages, price);
    }

    /** @return {@link BookFormat#PRINTED} */
    @Override
    public BookFormat format() {
        return BookFormat.PRINTED;
    }

    /** @return сторінки × {@value #MINUTES_PER_PAGE} хв, переведені в години */
    @Override
    public double readingHours() {
        return pages() * MINUTES_PER_PAGE / 60.0;
    }
}
