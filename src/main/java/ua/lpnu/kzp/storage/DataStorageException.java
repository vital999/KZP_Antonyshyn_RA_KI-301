package ua.lpnu.kzp.storage;

/**
 * Повідомляє про помилку зберігання або обробки даних: запису чи читання файла,
 * формату CSV, значення поля або рефлексивного доступу.
 *
 * <p>Виняток перевірюваний (checked): виклик сховища чи експорту змушує код явно
 * вирішити, що робити з помилкою. Першопричина ({@code IOException},
 * {@code NumberFormatException}, помилка рефлексії) зберігається як {@link #getCause()}.</p>
 */
public class DataStorageException extends Exception {

    private static final long serialVersionUID = 1L;

    /**
     * Створює виняток із повідомленням.
     *
     * @param message опис операції, що не вдалася
     */
    public DataStorageException(String message) {
        super(message);
    }

    /**
     * Створює виняток із повідомленням і першопричиною.
     *
     * @param message опис операції, що не вдалася
     * @param cause   початкова технічна помилка
     */
    public DataStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
