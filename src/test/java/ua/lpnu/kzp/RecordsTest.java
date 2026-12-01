package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Тести record-типів {@link PagePrice} і {@link CatalogSummary}. */
class RecordsTest {

    @Test
    void pagePriceHasValueSemantics() {
        assertEquals(new PagePrice(10, 2.5), new PagePrice(10, 2.5));
        assertEquals(new PagePrice(10, 2.5).hashCode(), new PagePrice(10, 2.5).hashCode());
    }

    @Test
    void plusReturnsNewSumAndKeepsOperands() {
        PagePrice first = new PagePrice(368, 245.50);
        PagePrice second = new PagePrice(304, 189.00);
        PagePrice sum = first.plus(second);
        assertEquals(672, sum.pages());
        assertEquals(434.50, sum.price(), 1e-9);
        assertEquals(new PagePrice(368, 245.50), first);
    }

    @Test
    void pricePerPageHandlesZeroPages() {
        assertEquals(0.0, PagePrice.ZERO.pricePerPage(), 0.0);
        assertEquals(0.5, new PagePrice(100, 50).pricePerPage(), 1e-9);
    }

    @Test
    void pagePriceRejectsNegativeValues() {
        assertThrows(IllegalArgumentException.class, () -> new PagePrice(-1, 0));
        assertThrows(IllegalArgumentException.class, () -> new PagePrice(0, -0.5));
    }

    @Test
    void pagePriceToStringIsLocaleIndependent() {
        assertEquals("PagePrice[pages=3, price=1.50]", new PagePrice(3, 1.5).toString());
    }

    @Test
    void summaryCopiesErrorList() {
        // Arrange: змінний список, який ми змінимо після створення record.
        List<String> errors = new ArrayList<>(List.of("Рядок 1: порожній рядок"));
        CatalogSummary summary = new CatalogSummary(0, PagePrice.ZERO, null, errors);
        // Act
        errors.add("Рядок 2: зайвий");
        // Assert: record зберіг власну незмінну копію.
        assertEquals(1, summary.errors().size());
        assertThrows(UnsupportedOperationException.class, () -> summary.errors().add("x"));
    }

    @Test
    void emptySummaryHasZeroAverage() {
        CatalogSummary summary = new CatalogSummary(0, PagePrice.ZERO, null, List.of());
        assertEquals(0.0, summary.averagePages(), 0.0);
        assertEquals(0.0, summary.totalPrice(), 0.0);
        assertNull(summary.mostExpensive());
    }

    @Test
    void processorBuildsSummaryFromBooks() {
        CatalogProcessor processor = new CatalogProcessor();
        processor.processAll(List.of(
                "Кобзар;Тарас Шевченко;368;245.50",
                "Чорна рада;Пантелеймон Куліш;288;210.75",
                "Місто;Підмогильний;352"));
        CatalogSummary summary = processor.summary();
        assertEquals(2, summary.validCount());
        assertEquals(new PagePrice(656, 456.25), summary.totals());
        assertEquals("Кобзар", summary.mostExpensive().title());
        assertEquals(List.of("Рядок 3: очікується 4 поля, отримано 3"), summary.errors());
        assertEquals(2, processor.books().size());
    }
}
