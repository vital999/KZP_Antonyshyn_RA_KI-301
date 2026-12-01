package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Тести перевірки рядків і обчислення показників. */
class CatalogProcessorTest {

    @Test
    void computesAllFourIndicators() {
        CatalogProcessor p = new CatalogProcessor();
        p.processAll(List.of(
                "Кобзар;Тарас Шевченко;368;245.50",
                "Тигролови;Іван Багряний;304;189.00",
                "Лісова пісня;Леся Українка;160;120.00"));
        assertEquals(3, p.validCount());
        assertEquals(277.3333, p.averagePages(), 0.0001);
        assertEquals("Кобзар (Тарас Шевченко)", p.mostExpensiveTitle());
        assertEquals(245.50, p.maxPrice(), 0.0001);
        assertEquals(554.50, p.totalPrice(), 0.0001);
        assertTrue(p.errors().isEmpty());
    }

    @Test
    void rejectsNegativePrice() {
        CatalogProcessor p = new CatalogProcessor();
        assertFalse(p.processLine("Intermezzo;Коцюбинський;48;-15.00", 4));
        assertEquals("Рядок 4: ціна не може бути від'ємною", p.errors().get(0));
    }

    @Test
    void rejectsNonNumericPages() {
        CatalogProcessor p = new CatalogProcessor();
        assertFalse(p.processLine("Захар Беркут;Іван Франко;двісті;150.00", 5));
        assertTrue(p.errors().get(0).contains("помилковий формат"));
    }

    @Test
    void rejectsWrongFieldCountAndBlankLines() {
        CatalogProcessor p = new CatalogProcessor();
        p.processAll(List.of("", "Місто;Підмогильний;352", ";Автор;10;1.0"));
        assertEquals(0, p.validCount());
        assertEquals(3, p.errors().size());
        assertTrue(p.errors().get(1).contains("очікується 4 поля"));
    }

    @Test
    void emptyInputGivesZeroAverage() {
        CatalogProcessor p = new CatalogProcessor();
        p.processAll(List.of());
        assertEquals(0.0, p.averagePages(), 0.0001);
        assertEquals(0.0, p.maxPrice(), 0.0001);
    }

    @Test
    void reportUsesDotAsDecimalSeparator() {
        CatalogProcessor p = new CatalogProcessor();
        p.processLine("Кобзар;Тарас Шевченко;368;245.5", 1);
        String report = ReportFormatter.format(p);
        assertTrue(report.contains("245.50 грн"), report);
    }
}
