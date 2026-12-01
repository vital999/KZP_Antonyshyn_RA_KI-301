package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Доводить, що перебудова на класи не змінила зовнішньої поведінки:
 * звіт для {@code data/input.csv} збігається зі звітом версії v1.0.0 (ЛР1).
 */
class CompatibilityTest {

    @TempDir
    Path tempDir;

    @Test
    void reportMatchesLab01Output() throws IOException {
        // Arrange
        String expected;
        try (InputStream stream = getClass().getResourceAsStream("/expected-report-lab01.txt")) {
            expected = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
        Path output = tempDir.resolve("report.txt");
        ByteArrayOutputStream console = new ByteArrayOutputStream();

        // Act
        int code = Main.run(Path.of("data", "input.csv"), output, new PrintStream(console, true, StandardCharsets.UTF_8));

        // Assert (порівнюємо без урахування роздільника рядків ОС)
        assertEquals(0, code);
        assertEquals(normalize(expected), normalize(Files.readString(output, StandardCharsets.UTF_8)));
    }

    private static String normalize(String text) {
        return text.replace("\r\n", "\n");
    }
}
