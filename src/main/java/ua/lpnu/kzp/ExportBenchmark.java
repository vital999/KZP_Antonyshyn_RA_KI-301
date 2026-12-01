package ua.lpnu.kzp;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;
import ua.lpnu.kzp.storage.CsvExporter;
import ua.lpnu.kzp.storage.DataStorageException;

/**
 * Порівнює час CSV-експорту з кешуванням списку полів і без нього (завдання із зірочкою).
 *
 * <p>Без кешу експортер для кожного запису знову обходить клас рефлексією
 * ({@code getDeclaredFields}, перевірка анотацій, сортування, {@code trySetAccessible}).
 * Кожен варіант запускається кілька разів, береться найкращий час, щоб зменшити вплив
 * JIT-прогріву й збирача сміття.</p>
 */
final class ExportBenchmark {

    private static final int ROUNDS = 5;

    private ExportBenchmark() {
    }

    /**
     * Виконує порівняння.
     *
     * @param count кількість записів, {@code > 0}
     * @param out   потік виводу
     * @return 0 — успіх; 1 — результати двох експортерів різні або сталася помилка
     */
    static int run(int count, PrintStream out) {
        List<BookRecord> records = new ArrayList<>(count);
        Genre[] genres = Genre.values();
        for (int i = 0; i < count; i++) {
            records.add(new BookRecord("Книга №" + i + (i % 10 == 0 ? ", том 1" : ""),
                    "Автор " + i % 97, 1900 + i % 120, 50 + i % 700, genres[i % genres.length]));
        }
        CsvExporter<BookRecord> cached = CsvExporter.of(BookRecord.class);
        CsvExporter<BookRecord> uncached = CsvExporter.withoutCache(BookRecord.class);
        try {
            long withoutCache = Long.MAX_VALUE;
            long withCache = Long.MAX_VALUE;
            String first = null;
            for (int round = 0; round < ROUNDS; round++) {
                long start = System.nanoTime();
                String a = uncached.render(records);
                withoutCache = Math.min(withoutCache, System.nanoTime() - start);
                start = System.nanoTime();
                String b = cached.render(records);
                withCache = Math.min(withCache, System.nanoTime() - start);
                if (!a.equals(b)) {
                    out.printf("Результати експортерів різняться%n");
                    return 1;
                }
                first = b;
            }
            out.printf("Записів: %d, розмір CSV: %d символів, найкраще з %d запусків%n",
                    count, first.length(), ROUNDS);
            out.printf("  без кешу полів: %8.2f мс%n", withoutCache / 1e6);
            out.printf("  з кешем полів:  %8.2f мс%n", withCache / 1e6);
            out.printf("  прискорення:    %8.2f×%n", (double) withoutCache / Math.max(1, withCache));
            return 0;
        } catch (DataStorageException exception) {
            out.print(RecordsCommand.describe(exception));
            return 1;
        }
    }
}
