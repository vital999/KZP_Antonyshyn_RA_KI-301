package ua.lpnu.kzp;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Консольна програма «Каталог книжок» (КЗП, варіант 1).
 *
 * <p>Читає записи {@code title;author;pages;price}, відкидає хибні рядки з поясненням,
 * обчислює кількість записів, середню кількість сторінок, найдорожчу книгу та сумарну
 * вартість каталогу, виводить звіт у консоль і записує його у файл.</p>
 */
public final class Main {

    private static final Path DEFAULT_INPUT = Path.of("data", "input.csv");
    private static final Path DEFAULT_OUTPUT = Path.of("report.txt");
    private static final Path DEFAULT_EXPORT = Path.of("records-out.csv");

    private Main() {
    }

    /**
     * Точка входу.
     *
     * @param args {@code --help}, {@code --version}, {@code --input <файл>}, {@code --output <файл>}, {@code --details}, {@code --queries},
     *             {@code --records <файл>}, {@code --export <файл>}, {@code --json <файл>}, {@code --benchmark <N>}
     */
    public static void main(String[] args) {
        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        if (args.length == 1 && "--version".equals(args[0])) {
            out.printf("%s%n", BuildInfo.version());
            return;
        }
        if (args.length == 1 && "--help".equals(args[0])) {
            out.print(helpText());
            return;
        }
        Path input = DEFAULT_INPUT;
        Path output = DEFAULT_OUTPUT;
        boolean details = false;
        boolean queries = false;
        Path records = null;
        Path export = DEFAULT_EXPORT;
        Path json = null;
        int benchmark = 0;
        for (int i = 0; i < args.length; i++) {
            if ("--details".equals(args[i])) {
                details = true;
            } else if ("--queries".equals(args[i])) {
                queries = true;
            } else if ("--records".equals(args[i]) && i + 1 < args.length) {
                records = Path.of(args[++i]);
            } else if ("--export".equals(args[i]) && i + 1 < args.length) {
                export = Path.of(args[++i]);
            } else if ("--json".equals(args[i]) && i + 1 < args.length) {
                json = Path.of(args[++i]);
            } else if ("--benchmark".equals(args[i]) && i + 1 < args.length && args[i + 1].matches("[1-9]\\d{0,6}")) {
                benchmark = Integer.parseInt(args[++i]);
            } else if ("--input".equals(args[i]) && i + 1 < args.length) {
                input = Path.of(args[++i]);
            } else if ("--output".equals(args[i]) && i + 1 < args.length) {
                output = Path.of(args[++i]);
            } else {
                out.printf("Невідомий аргумент: %s%n%s", args[i], helpText());
                System.exit(2);
            }
        }
        if (benchmark > 0) {
            System.exit(ExportBenchmark.run(benchmark, out));
        }
        if (records != null) {
            System.exit(RecordsCommand.run(records, export, json, out));
        }
        System.exit(run(input, output, out, details, queries));
    }

    /**
     * Виконує обробку файла.
     *
     * @param input  шлях до вхідного CSV у кодуванні UTF-8
     * @param output шлях до файла звіту
     * @param out    потік для консольного виводу
     * @return код завершення: 0 — успіх, 1 — помилка вводу-виводу або немає коректних записів
     */
    static int run(Path input, Path output, PrintStream out) {
        return run(input, output, out, false);
    }

    /**
     * Виконує обробку файла з можливістю додати деталі за форматами.
     *
     * @param input   шлях до вхідного CSV у кодуванні UTF-8
     * @param output  шлях до файла звіту
     * @param out     потік для консольного виводу
     * @param details {@code true} — додати до звіту розділ {@link DetailsFormatter}
     * @return код завершення: 0 — успіх, 1 — помилка вводу-виводу або немає коректних записів
     */
    static int run(Path input, Path output, PrintStream out, boolean details) {
        return run(input, output, out, details, false);
    }

    /**
     * Виконує обробку файла з необов'язковими розділами деталей і запитів.
     *
     * @param input   шлях до вхідного CSV у кодуванні UTF-8
     * @param output  шлях до файла звіту
     * @param out     потік для консольного виводу
     * @param details {@code true} — додати розділ {@link DetailsFormatter}
     * @param queries {@code true} — додати розділ {@link QueriesFormatter}
     * @return код завершення: 0 — успіх, 1 — помилка вводу-виводу або немає коректних записів
     */
    static int run(Path input, Path output, PrintStream out, boolean details, boolean queries) {
        List<String> lines;
        try {
            lines = Files.readAllLines(input, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            out.printf("Не вдалося прочитати файл %s: %s%n", input, exception.getMessage());
            return 1;
        }
        CatalogProcessor processor = new CatalogProcessor();
        processor.processAll(lines);
        String report = ReportFormatter.format(processor);
        if (details) {
            report += DetailsFormatter.format(processor.books());
        }
        if (queries) {
            report += QueriesFormatter.format(new CatalogQueries(processor.books()));
        }
        out.print(report);
        try {
            Files.writeString(output, report, StandardCharsets.UTF_8);
            out.printf("Звіт записано у файл %s%n", output);
        } catch (IOException exception) {
            out.printf("Не вдалося записати звіт %s: %s%n", output, exception.getMessage());
            return 1;
        }
        return processor.validCount() > 0 ? 0 : 1;
    }

    private static String helpText() {
        return String.format("Використання: java -jar book-catalog.jar [--input файл.csv] [--output звіт.txt] [--details] [--queries]%n"
                + "  --details   додати деталі за форматами (час читання, кількість)%n"
                + "  --queries   додати результати п'яти запитів Stream API%n"
                + "  --records файл.csv   ЛР5: прочитати записи BookRecord, експортувати й перевірити round-trip%n"
                + "  --export файл.csv    куди записати CSV-експорт (типово records-out.csv)%n"
                + "  --json файл.json     додатково експортувати JSON%n"
                + "  --benchmark N        порівняти час експорту N записів з кешем полів і без нього%n"
                + "  --help      показати довідку%n"
                + "  --version   показати версію та номер збірки%n"
                + "Формат рядка: назва;автор;сторінки;ціна[;printed|electronic] (UTF-8, роздільник ';')%n");
    }
}
