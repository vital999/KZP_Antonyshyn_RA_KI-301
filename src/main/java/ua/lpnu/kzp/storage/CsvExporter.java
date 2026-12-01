package ua.lpnu.kzp.storage;

import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Універсальний рефлексивний CSV-експортер.
 *
 * <p>Не знає жодного предметного класу: заголовок береться з {@link CsvColumn}, значення —
 * з полів через рефлексію, порядок стовпців — сортування за Java-іменем поля. Значення
 * перетворюється на текст через {@link String#valueOf(Object)}, {@code null} — на порожнє
 * поле. Рядки розділяються {@code CRLF} (RFC 4180), тому файл побайтово однаковий на
 * Windows, Linux і macOS.</p>
 *
 * @param <T> тип записів
 */
public final class CsvExporter<T> implements Exporter<T> {

    /** Роздільник записів CSV (RFC 4180), не залежить від ОС. */
    public static final String LINE_SEPARATOR = "\r\n";

    private final Class<T> type;
    private final boolean cacheFields;

    private CsvExporter(Class<T> type, boolean cacheFields) {
        this.type = Objects.requireNonNull(type, "type");
        this.cacheFields = cacheFields;
    }

    /**
     * Створює експортер для класу.
     *
     * <p>Клас передається явно: без нього неможливо побудувати заголовок для
     * порожнього списку.</p>
     *
     * @param type клас записів
     * @param <T>  тип записів
     * @return експортер із кешованим списком полів
     */
    public static <T> CsvExporter<T> of(Class<T> type) {
        return new CsvExporter<>(type, true);
    }

    /**
     * Створює експортер, що знаходить поля рефлексією заново для кожного запису.
     * Потрібен лише для порівняння часу з кешованою версією.
     *
     * @param type клас записів
     * @param <T>  тип записів
     * @return експортер без кешу полів
     */
    public static <T> CsvExporter<T> withoutCache(Class<T> type) {
        return new CsvExporter<>(type, false);
    }

    /**
     * Записує анотовані поля об'єктів у CSV-файл (UTF-8).
     *
     * @param path    шлях до CSV-файла
     * @param type    клас записів
     * @param records записи для експорту
     * @param <T>     тип записів
     * @throws DataStorageException якщо поля неможливо прочитати або файл записати
     */
    public static <T> void write(Path path, Class<T> type, List<? extends T> records)
            throws DataStorageException {
        of(type).write(path, records);
    }

    /**
     * Формує рядок заголовка для класу.
     *
     * @param type клас записів
     * @return екрановані назви стовпців через кому
     * @throws DataStorageException якщо анотованих полів немає
     */
    public static String header(Class<?> type) throws DataStorageException {
        return join(AnnotatedFields.columns(type));
    }

    @Override
    public String render(List<? extends T> records) throws DataStorageException {
        List<Field> fields = AnnotatedFields.of(type);
        StringBuilder csv = new StringBuilder(header(type)).append(LINE_SEPARATOR);
        // Звичайний цикл: AnnotatedFields.value кидає перевірюваний виняток,
        // який у лямбді потоку довелося б загортати й розгортати.
        for (T record : records) {
            Objects.requireNonNull(record, "record");
            List<Field> rowFields = cacheFields ? fields : AnnotatedFields.scan(type);
            List<String> values = new ArrayList<>(rowFields.size());
            for (Field field : rowFields) {
                values.add(text(AnnotatedFields.value(field, record)));
            }
            csv.append(join(values)).append(LINE_SEPARATOR);
        }
        return csv.toString();
    }

    /**
     * Екранує одне значення CSV.
     *
     * <p>Поле з комою, подвійною лапкою або перенесенням рядка ({@code \n}, {@code \r})
     * оточується подвійними лапками, а кожна лапка всередині подвоюється.</p>
     *
     * @param value текст поля
     * @return текст, придатний для запису в CSV
     */
    public static String escape(String value) {
        boolean needsQuotes = value.indexOf(',') >= 0 || value.indexOf('"') >= 0
                || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0;
        return needsQuotes ? '"' + value.replace("\"", "\"\"") + '"' : value;
    }

    private static String join(List<String> values) {
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                line.append(',');
            }
            line.append(escape(values.get(i)));
        }
        return line.toString();
    }

    private static String text(Object value) {
        return value == null ? "" : String.valueOf(value);
    }
}
