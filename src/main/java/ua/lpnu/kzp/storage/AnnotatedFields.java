package ua.lpnu.kzp.storage;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Знаходить рефлексією поля з {@link CsvColumn} і читає їхні значення.
 *
 * <p>Обходить клас і його суперкласи до {@code Object}, залишає нестатичні поля з
 * анотацією та впорядковує їх за Java-іменем поля (за рівних імен — за іменем класу).
 * Порядок {@code getDeclaredFields()} специфікацією не гарантується, тому сортування
 * робить заголовок CSV детермінованим. Знайдений список кешується для класу.</p>
 */
public final class AnnotatedFields {

    private static final Comparator<Field> BY_NAME = Comparator.comparing(Field::getName)
            .thenComparing(field -> field.getDeclaringClass().getName());

    private static final Map<Class<?>, List<Field>> CACHE = new ConcurrentHashMap<>();

    private AnnotatedFields() {
    }

    /**
     * Повертає анотовані поля класу з кешу, за потреби знаходячи їх.
     *
     * @param type клас записів
     * @return незмінний упорядкований список полів, доступних для читання
     * @throws DataStorageException якщо анотованих полів немає, назви стовпців
     *                              повторюються або доступ до поля заборонено
     */
    public static List<Field> of(Class<?> type) throws DataStorageException {
        List<Field> cached = CACHE.get(Objects.requireNonNull(type, "type"));
        if (cached != null) {
            return cached;
        }
        List<Field> fields = scan(type);
        List<Field> previous = CACHE.putIfAbsent(type, fields);
        return previous != null ? previous : fields;
    }

    /**
     * Знаходить анотовані поля без кешу (кожен виклик — повний рефлексивний обхід).
     *
     * @param type клас записів
     * @return незмінний упорядкований список полів
     * @throws DataStorageException якщо полів немає, назви повторюються або доступ заборонено
     */
    public static List<Field> scan(Class<?> type) throws DataStorageException {
        List<Field> fields = new ArrayList<>();
        for (Class<?> current = type; current != null && current != Object.class;
                current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                if (field.isAnnotationPresent(CsvColumn.class) && !Modifier.isStatic(field.getModifiers())) {
                    fields.add(field);
                }
            }
        }
        if (fields.isEmpty()) {
            throw new DataStorageException("Клас " + type.getName() + " не має полів з @CsvColumn");
        }
        fields.sort(BY_NAME);
        Set<String> columns = new HashSet<>();
        for (Field field : fields) {
            String column = column(field);
            if (column.isBlank() || !columns.add(column)) {
                throw new DataStorageException("Порожня або повторена назва стовпця «" + column
                        + "» у полі " + field.getName());
            }
            if (!field.trySetAccessible()) {
                throw new DataStorageException("Немає доступу до поля " + field.getName()
                        + " класу " + field.getDeclaringClass().getName());
            }
        }
        return List.copyOf(fields);
    }

    /**
     * Повертає назви стовпців у порядку експорту.
     *
     * @param type клас записів
     * @return незмінний список заголовків
     * @throws DataStorageException якщо поля не вдалося отримати
     */
    public static List<String> columns(Class<?> type) throws DataStorageException {
        return of(type).stream().map(AnnotatedFields::column).toList();
    }

    /**
     * Повертає назву стовпця поля з його анотації.
     *
     * @param field анотоване поле
     * @return значення {@link CsvColumn#value()}
     */
    public static String column(Field field) {
        return field.getAnnotation(CsvColumn.class).value();
    }

    /**
     * Читає значення поля об'єкта.
     *
     * @param field  поле, отримане з {@link #of(Class)} або {@link #scan(Class)}
     * @param record об'єкт, що містить поле
     * @return значення (для примітивів — обгортка) або {@code null}
     * @throws DataStorageException якщо доступ заборонено або об'єкт іншого класу
     */
    public static Object value(Field field, Object record) throws DataStorageException {
        try {
            return field.get(record);
        } catch (IllegalAccessException | IllegalArgumentException exception) {
            throw new DataStorageException("Не вдалося прочитати поле " + field.getName(), exception);
        }
    }
}
