package ua.lpnu.kzp;

/**
 * Електронна книжка.
 *
 * <p>На екрані сторінка книжки зазвичай коротша, а пошук і закладки пришвидшують
 * читання, тому темп нижчий — {@value #MINUTES_PER_PAGE} хв на сторінку.
 * Додатково враховано {@value #SETUP_MINUTES} хв на завантаження файла.</p>
 */
public final class ElectronicBook extends Book {

    /** Середній час читання однієї сторінки з екрана, хв. */
    public static final double MINUTES_PER_PAGE = 1.5;

    /** Разовий час на завантаження й відкриття файла, хв. */
    public static final double SETUP_MINUTES = 6.0;

    /**
     * Створює електронну книжку. Спільні інваріанти перевіряє {@link Book}.
     *
     * @param title  назва
     * @param author автор
     * @param pages  кількість сторінок, {@code > 0}
     * @param price  ціна, {@code >= 0}
     */
    public ElectronicBook(String title, String author, int pages, double price) {
        super(title, author, pages, price);
    }

    /** @return {@link BookFormat#ELECTRONIC} */
    @Override
    public BookFormat format() {
        return BookFormat.ELECTRONIC;
    }

    /** @return ({@value #SETUP_MINUTES} + сторінки × {@value #MINUTES_PER_PAGE}) хв у годинах */
    @Override
    public double readingHours() {
        return (SETUP_MINUTES + pages() * MINUTES_PER_PAGE) / 60.0;
    }
}
