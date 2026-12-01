package ua.lpnu.kzp;

import java.io.PrintStream;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import ua.lpnu.kzp.storage.CsvExporter;
import ua.lpnu.kzp.storage.CsvImporter;
import ua.lpnu.kzp.storage.DataStorageException;
import ua.lpnu.kzp.storage.JsonExporter;
import ua.lpnu.kzp.storage.Repository;

/**
 * Режим {@code --records} (ЛР5): CSV → {@link Repository} → CSV → об'єкти → порівняння.
 *
 * <p>Читає записи {@link BookRecord}, виконує пошук за предикатом, експортує сховище
 * універсальним експортером, читає експорт назад і порівнює списки через {@code equals}.
 * Помилка виводиться разом із ланцюгом причин і не поглинається.</p>
 */
final class RecordsCommand {

    /** Рік, від якого книжки вважаються новими (фільтр варіанта 1). */
    static final int RECENT_FROM_YEAR = 2020;

    private RecordsCommand() {
    }

    /**
     * Виконує повний цикл збереження.
     *
     * @param input   CSV із записами {@link BookRecord} (UTF-8)
     * @param csvOut  файл для експорту CSV
     * @param jsonOut файл для експорту JSON або {@code null}
     * @param out     потік консольного виводу
     * @return 0 — відновлені записи рівні початковим; 1 — помилка або розбіжність
     */
    static int run(Path input, Path csvOut, Path jsonOut, PrintStream out) {
        try {
            Repository<BookRecord> repository = new Repository<>();
            repository.addAll(CsvImporter.read(input, BookRecord.class, BookRecord::fromCsv));
            out.printf("=== Записи BookRecord (ЛР5) ===%n");
            out.printf("Прочитано з %s: %d%n", input, repository.size());
            repository.all().forEach(record -> out.printf("  %-55s %d  %-16s %4d с.%n",
                    oneLine(record.key()), record.year(), record.genre().label(), record.pages()));
            List<BookRecord> recent = repository.find(record -> record.year() >= RECENT_FROM_YEAR);
            out.printf("Від %d року: %s%n", RECENT_FROM_YEAR, recent.isEmpty() ? "немає"
                    : recent.stream().map(record -> oneLine(record.key())).collect(Collectors.joining("; ")));
            out.printf("Заголовок CSV: %s%n", CsvExporter.header(BookRecord.class));

            List<BookRecord> original = repository.all();
            CsvExporter.write(csvOut, BookRecord.class, original);
            out.printf("Експорт CSV: %s (%d записів, UTF-8, CRLF)%n", csvOut, original.size());
            if (jsonOut != null) {
                JsonExporter.of(BookRecord.class).write(jsonOut, original);
                out.printf("Експорт JSON: %s%n", jsonOut);
            }

            List<BookRecord> restored = CsvImporter.read(csvOut, BookRecord.class, BookRecord::fromCsv);
            boolean equal = original.equals(restored);
            out.printf("Round-trip: відновлено %d записів, рівні початковим: %s%n",
                    restored.size(), equal ? "так" : "ні");
            return equal ? 0 : 1;
        } catch (DataStorageException exception) {
            out.print(describe(exception));
            return 1;
        }
    }

    /**
     * Описує виняток разом із ланцюгом причин (кожна причина — окремим рядком).
     *
     * @param exception виняток
     * @return багаторядковий опис
     */
    static String describe(Throwable exception) {
        StringBuilder text = new StringBuilder("Помилка: ").append(exception.getMessage())
                .append(System.lineSeparator());
        for (Throwable cause = exception.getCause(); cause != null; cause = cause.getCause()) {
            text.append("  причина: ").append(cause.getClass().getSimpleName()).append(": ")
                    .append(cause.getMessage()).append(System.lineSeparator());
        }
        return text.toString();
    }

    /* Показує багаторядкове значення в одному рядку консолі. */
    private static String oneLine(String text) {
        return text.replace("\r\n", " ⏎ ").replace("\n", " ⏎ ").replace("\r", " ⏎ ");
    }
}
