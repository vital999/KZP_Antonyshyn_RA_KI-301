package ua.lpnu.kzp.storage;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Читає CSV, створений {@link CsvExporter}, і відновлює об'єкти через предметний розбір.
 *
 * <p>Універсальна частина — читання файла (UTF-8), розбір {@link CsvParser},
 * перевірка заголовка за анотаціями класу та кількості полів. Перетворення значень
 * на поля об'єкта знає лише предметний клас — його передають як {@link RowMapper}.</p>
 *
 * <p>Порожній файл і файл лише з заголовком — різні, але допустимі випадки: обидва
 * дають порожній список.</p>
 */
public final class CsvImporter {

    private CsvImporter() {
    }

    /**
     * Перетворює запис CSV на об'єкт предметної області.
     *
     * @param <T> тип об'єкта
     */
    @FunctionalInterface
    public interface RowMapper<T> {

        /**
         * Створює об'єкт із запису.
         *
         * @param row запис зі значеннями за назвами стовпців
         * @return об'єкт
         * @throws DataStorageException якщо значення не вдалося перетворити
         */
        T map(CsvRow row) throws DataStorageException;
    }

    /**
     * Читає CSV-файл у кодуванні UTF-8.
     *
     * @param path   шлях до файла
     * @param type   клас записів (для перевірки заголовка)
     * @param mapper предметний розбір запису
     * @param <T>    тип записів
     * @return незмінний список об'єктів у порядку файла
     * @throws DataStorageException якщо файл не прочитано ({@link IOException} у причині),
     *                              формат хибний або значення не пройшло перевірку
     */
    public static <T> List<T> read(Path path, Class<T> type, RowMapper<? extends T> mapper)
            throws DataStorageException {
        String text;
        try {
            text = Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new DataStorageException("Не вдалося прочитати CSV " + path, exception);
        }
        return parse(text, type, mapper);
    }

    /**
     * Розбирає текст CSV.
     *
     * @param text   увесь текст документа
     * @param type   клас записів
     * @param mapper предметний розбір запису
     * @param <T>    тип записів
     * @return незмінний список об'єктів
     * @throws DataStorageException якщо формат хибний або значення не пройшло перевірку
     */
    public static <T> List<T> parse(String text, Class<T> type, RowMapper<? extends T> mapper)
            throws DataStorageException {
        List<List<String>> records = CsvParser.parseDocument(text);
        if (records.isEmpty()) {
            return List.of();
        }
        List<String> expected = AnnotatedFields.columns(type);
        if (!records.get(0).equals(expected)) {
            throw new DataStorageException("Неочікуваний заголовок CSV " + records.get(0)
                    + ", очікується " + expected);
        }
        List<T> result = new ArrayList<>(records.size() - 1);
        for (int number = 1; number < records.size(); number++) {
            List<String> fields = records.get(number);
            if (fields.size() != expected.size()) {
                throw new DataStorageException("Запис %d: очікується %d полів, отримано %d"
                        .formatted(number, expected.size(), fields.size()));
            }
            CsvRow row = CsvRow.of(number, expected, fields);
            try {
                result.add(mapper.map(row));
            } catch (DataStorageException | IllegalArgumentException exception) {
                throw new DataStorageException("Запис %d: %s".formatted(number, exception.getMessage()), exception);
            }
        }
        return List.copyOf(result);
    }
}
