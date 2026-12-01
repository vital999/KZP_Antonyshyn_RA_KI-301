package ua.lpnu.kzp.storage;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Objects;

/**
 * Експорт тих самих анотованих полів у JSON-масив об'єктів (завдання із зірочкою).
 *
 * <p>Ключі — назви стовпців з {@link CsvColumn}, порядок — як у CSV. Числа та логічні
 * значення записуються без лапок, решта — рядками з екрануванням JSON.</p>
 *
 * @param <T> тип записів
 */
public final class JsonExporter<T> implements Exporter<T> {

    private final Class<T> type;

    private JsonExporter(Class<T> type) {
        this.type = Objects.requireNonNull(type, "type");
    }

    /**
     * Створює JSON-експортер для класу.
     *
     * @param type клас записів
     * @param <T>  тип записів
     * @return експортер
     */
    public static <T> JsonExporter<T> of(Class<T> type) {
        return new JsonExporter<>(type);
    }

    @Override
    public String render(List<? extends T> records) throws DataStorageException {
        List<Field> fields = AnnotatedFields.of(type);
        StringBuilder json = new StringBuilder("[");
        for (int r = 0; r < records.size(); r++) {
            T record = Objects.requireNonNull(records.get(r), "record");
            json.append(r == 0 ? "\n" : ",\n").append("  {");
            for (int f = 0; f < fields.size(); f++) {
                Field field = fields.get(f);
                json.append(f == 0 ? "" : ", ")
                        .append(quote(AnnotatedFields.column(field)))
                        .append(": ")
                        .append(literal(AnnotatedFields.value(field, record)));
            }
            json.append('}');
        }
        return json.append(records.isEmpty() ? "]\n" : "\n]\n").toString();
    }

    private static String literal(Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof Number number && Double.isFinite(number.doubleValue())
                || value instanceof Boolean) {
            return String.valueOf(value);
        }
        return quote(String.valueOf(value));
    }

    /**
     * Повертає рядок у лапках JSON з екрануванням лапок, зворотної риски та керівних символів.
     *
     * @param text текст
     * @return JSON-рядок
     */
    static String quote(String text) {
        StringBuilder out = new StringBuilder(text.length() + 2).append('"');
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (c < 0x20) {
                        out.append(String.format("\\u%04x", (int) c));
                    } else {
                        out.append(c);
                    }
                }
            }
        }
        return out.append('"').toString();
    }
}
