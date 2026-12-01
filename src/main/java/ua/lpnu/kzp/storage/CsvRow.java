package ua.lpnu.kzp.storage;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Один запис CSV зі значеннями за назвами стовпців.
 *
 * <p>Предметний клас читає поля за назвою, а не за позицією, тому порядок стовпців
 * у файлі визначає лише експортер. Методи перетворення загортають технічну помилку
 * розбору в {@link DataStorageException} з назвою поля та первинною причиною.</p>
 *
 * @param number номер запису без заголовка, починаючи з 1
 * @param values значення за назвами стовпців
 */
public record CsvRow(int number, Map<String, String> values) {

    /**
     * Створює запис із незмінною копією значень.
     *
     * @param number номер запису
     * @param values значення за назвами стовпців
     */
    public CsvRow {
        values = Map.copyOf(values);
    }

    /**
     * Будує запис зі списку заголовків і відповідних значень.
     *
     * @param number  номер запису
     * @param columns назви стовпців
     * @param fields  значення в тому самому порядку
     * @return запис
     */
    static CsvRow of(int number, List<String> columns, List<String> fields) {
        Map<String, String> map = new java.util.HashMap<>();
        for (int i = 0; i < columns.size(); i++) {
            map.put(columns.get(i), fields.get(i));
        }
        return new CsvRow(number, map);
    }

    /**
     * Повертає текстове значення стовпця.
     *
     * @param column назва стовпця
     * @return значення
     * @throws DataStorageException якщо такого стовпця немає
     */
    public String get(String column) throws DataStorageException {
        String value = values.get(Objects.requireNonNull(column, "column"));
        if (value == null) {
            throw new DataStorageException("немає стовпця «" + column + "»");
        }
        return value;
    }

    /**
     * Повертає ціле значення стовпця.
     *
     * @param column назва стовпця
     * @return число
     * @throws DataStorageException якщо стовпця немає або значення не є цілим числом
     *                              ({@link NumberFormatException} — у причині)
     */
    public int getInt(String column) throws DataStorageException {
        String value = get(column);
        try {
            return Integer.parseInt(value.strip());
        } catch (NumberFormatException exception) {
            throw new DataStorageException("поле «" + column + "»: «" + value + "» не є цілим числом", exception);
        }
    }

    /**
     * Повертає значення стовпця як константу enum за її іменем.
     *
     * @param column назва стовпця
     * @param type   клас enum
     * @param <E>    тип enum
     * @return константа
     * @throws DataStorageException якщо стовпця немає або константи з таким іменем немає
     *                              ({@link IllegalArgumentException} — у причині)
     */
    public <E extends Enum<E>> E getEnum(String column, Class<E> type) throws DataStorageException {
        String value = get(column);
        try {
            return Enum.valueOf(type, value.strip());
        } catch (IllegalArgumentException exception) {
            throw new DataStorageException("поле «" + column + "»: невідоме значення «" + value + "»", exception);
        }
    }
}
