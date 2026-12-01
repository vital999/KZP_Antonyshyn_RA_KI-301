package ua.lpnu.kzp.storage;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;

/**
 * Спільний контракт експорту записів у текстовий формат.
 *
 * <p>Реалізації ({@link CsvExporter}, {@link JsonExporter}) використовують ті самі
 * анотовані поля; запис у файл однаковий для всіх форматів і задається тут.</p>
 *
 * @param <T> тип записів
 */
public interface Exporter<T> {

    /**
     * Формує текст експорту.
     *
     * @param records записи (не змінюються)
     * @return текст у форматі реалізації
     * @throws DataStorageException якщо поля неможливо отримати або прочитати
     */
    String render(List<? extends T> records) throws DataStorageException;

    /**
     * Записує експорт у файл у кодуванні UTF-8, замінюючи попередній вміст.
     *
     * <p>Батьківські теки створюються за потреби; {@code TRUNCATE_EXISTING} гарантує,
     * що після коротшого нового експорту в файлі не залишаться старі рядки.</p>
     *
     * @param path    шлях до файла
     * @param records записи
     * @throws DataStorageException якщо текст не сформовано або файл не записано
     *                              ({@link IOException} — у {@link Throwable#getCause()})
     */
    default void write(Path path, List<? extends T> records) throws DataStorageException {
        String text = render(records);
        try {
            Path parent = path.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(path, text, StandardCharsets.UTF_8, StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
        } catch (IOException exception) {
            throw new DataStorageException("Не вдалося записати файл " + path, exception);
        }
    }
}
