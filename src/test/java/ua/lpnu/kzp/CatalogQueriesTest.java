package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Тести п'яти потокових запитів, Optional-пошуку та еквівалентності циклам (ЛР4). */
class CatalogQueriesTest {

    private static final Book KOBZAR = new PrintedBook("Кобзар", "Тарас Шевченко", 368, 245.50);
    private static final Book KOBZAR_E = new ElectronicBook("Кобзар", "Тарас Шевченко", 368, 99.00);
    private static final Book TYHROLOVY = new PrintedBook("Тигролови", "Іван Багряний", 304, 189.00);
    private static final Book SAD = new PrintedBook("Сад Гетсиманський", "Іван Багряний", 512, 320.00);
    private static final Book PISNIA_E = new ElectronicBook("Лісова пісня", "Леся Українка", 160, 75.00);
    private static final Book RADA = new PrintedBook("Чорна рада", "Пантелеймон Куліш", 288, 210.75);
    private static final Book BOUNDARY = new ElectronicBook("Межа", "Автор", 300, 10.00);

    private static final List<Book> BOOKS = List.of(KOBZAR, KOBZAR_E, TYHROLOVY, SAD, PISNIA_E, RADA, BOUNDARY);

    private final CatalogQueries queries = new CatalogQueries(BOOKS);
    private final CatalogQueries empty = new CatalogQueries(List.of());

    // ---------- 1. filter ----------

    @Test
    void filterKeepsBooksFromThresholdInSourceOrder() {
        assertEquals(List.of(KOBZAR, KOBZAR_E, TYHROLOVY, SAD, BOUNDARY), queries.withAtLeastPages(300));
    }

    @Test
    void filterBoundaryIsInclusive() {
        assertTrue(queries.withAtLeastPages(300).contains(BOUNDARY));
        assertFalse(queries.withAtLeastPages(301).contains(BOUNDARY));
    }

    @Test
    void filterCanReturnEmptyList() {
        assertTrue(queries.withAtLeastPages(10_000).isEmpty());
        assertTrue(empty.withAtLeastPages(1).isEmpty());
    }

    // ---------- 2. map ----------

    @Test
    void mapRemovesDuplicateNamesAndSorts() {
        // «Кобзар» є у двох форматах, але підпис один.
        assertEquals(List.of(
                "Кобзар (Тарас Шевченко)",
                "Лісова пісня (Леся Українка)",
                "Межа (Автор)",
                "Сад Гетсиманський (Іван Багряний)",
                "Тигролови (Іван Багряний)",
                "Чорна рада (Пантелеймон Куліш)"), queries.displayNames());
    }

    @Test
    void mapOnEmptyInput() {
        assertEquals(List.of(), empty.displayNames());
    }

    // ---------- 3. groupingBy ----------

    @Test
    void groupingCountsBooksByFormat() {
        Map<BookFormat, Long> counts = queries.countByFormat();
        assertEquals(4L, counts.get(BookFormat.PRINTED));
        assertEquals(3L, counts.get(BookFormat.ELECTRONIC));
        assertEquals(List.of(BookFormat.PRINTED, BookFormat.ELECTRONIC), List.copyOf(counts.keySet()));
    }

    @Test
    void groupingOmitsFormatsWithoutBooks() {
        Map<BookFormat, Long> counts = new CatalogQueries(List.of(KOBZAR, RADA)).countByFormat();
        assertEquals(Map.of(BookFormat.PRINTED, 2L), counts);
        assertTrue(empty.countByFormat().isEmpty());
    }

    @Test
    void downstreamSumsPriceByFormat() {
        Map<BookFormat, Double> sums = queries.totalPriceByFormat();
        assertEquals(245.50 + 189.00 + 320.00 + 210.75, sums.get(BookFormat.PRINTED), 1e-9);
        assertEquals(99.00 + 75.00 + 10.00, sums.get(BookFormat.ELECTRONIC), 1e-9);
    }

    @Test
    void twoLevelGroupingByFormatAndAuthor() {
        Map<BookFormat, Map<String, Long>> nested = queries.countByFormatAndAuthor();
        assertEquals(2L, nested.get(BookFormat.PRINTED).get("Іван Багряний"));
        assertEquals(1L, nested.get(BookFormat.ELECTRONIC).get("Тарас Шевченко"));
        assertEquals(List.of("Іван Багряний", "Пантелеймон Куліш", "Тарас Шевченко"),
                List.copyOf(nested.get(BookFormat.PRINTED).keySet()));
    }

    // ---------- 4. статистика ----------

    @Test
    void statisticsOfPages() {
        IntSummaryStatistics stats = queries.pageStatistics();
        assertEquals(7, stats.getCount());
        assertEquals(368 + 368 + 304 + 512 + 160 + 288 + 300, stats.getSum());
        assertEquals(160, stats.getMin());
        assertEquals(512, stats.getMax());
        assertEquals(2300.0 / 7, stats.getAverage(), 1e-9);
    }

    @Test
    void statisticsOfEmptyInput() {
        IntSummaryStatistics stats = empty.pageStatistics();
        assertEquals(0, stats.getCount());
        assertEquals(0, stats.getSum());
        assertEquals(0.0, stats.getAverage(), 0.0);
        assertEquals(Integer.MAX_VALUE, stats.getMin());
        assertEquals(Integer.MIN_VALUE, stats.getMax());
    }

    // ---------- 5. top-N ----------

    @Test
    void topSortsByPagesDescThenTitle() {
        assertEquals(List.of(SAD, KOBZAR, KOBZAR_E, TYHROLOVY, BOUNDARY), queries.topByPages(5));
    }

    @Test
    void secondaryCriterionBreaksTies() {
        Book a = new PrintedBook("Арка", "X", 100, 1);
        Book b = new PrintedBook("Бук", "X", 100, 1);
        Book c = new PrintedBook("Вежа", "X", 100, 1);
        assertEquals(List.of(a, b, c), new CatalogQueries(List.of(c, a, b)).topByPages(3));
    }

    @Test
    void topBoundaryValuesOfN() {
        assertEquals(List.of(), queries.topByPages(0));
        assertEquals(List.of(SAD), queries.topByPages(1));
        assertEquals(BOOKS.size(), queries.topByPages(100).size());
        assertEquals(List.of(), empty.topByPages(5));
        assertThrows(IllegalArgumentException.class, () -> queries.topByPages(-1));
    }

    // ---------- Optional ----------

    @Test
    void findReturnsFirstMatch() {
        Optional<Book> found = queries.findByTitle("Кобзар");
        assertTrue(found.isPresent());
        assertSame(KOBZAR, found.get());
    }

    @ParameterizedTest
    @ValueSource(strings = {"тигролови", "  Тигролови  ", "ТИГРОЛОВИ"})
    void findIgnoresCaseAndSpaces(String title) {
        assertEquals(Optional.of(TYHROLOVY), queries.findByTitle(title));
    }

    @Test
    void findReturnsEmptyWhenAbsent() {
        Optional<Book> missing = queries.findByTitle("Енеїда");
        assertTrue(missing.isEmpty());
        assertEquals("не знайдено", missing.map(Book::title).orElse("не знайдено"));
        assertTrue(empty.findByTitle("Кобзар").isEmpty());
        assertThrows(NullPointerException.class, () -> queries.findByTitle(null));
    }

    // ---------- чистота запитів ----------

    @Test
    void queriesDoNotDependOnLaterChangesOfSource() {
        List<Book> source = new ArrayList<>(List.of(KOBZAR, RADA));
        CatalogQueries snapshot = new CatalogQueries(source);
        source.add(SAD);
        assertEquals(2, snapshot.pageStatistics().getCount());
        assertEquals(List.of(KOBZAR, RADA), snapshot.topByPages(10).stream().sorted(
                CatalogQueries.BY_PAGES_DESC_THEN_TITLE).toList());
    }

    @Test
    void resultsAreUnmodifiable() {
        assertThrows(UnsupportedOperationException.class, () -> queries.withAtLeastPages(0).add(KOBZAR));
        assertThrows(UnsupportedOperationException.class, () -> queries.topByPages(2).clear());
    }

    @Test
    void indexKeepsFirstOfDuplicateNames() {
        assertSame(KOBZAR, queries.indexByDisplayName().get("Кобзар (Тарас Шевченко)"));
    }

    // ---------- еквівалентність циклам ----------

    @Test
    void streamResultsEqualLoopResults() {
        // Цикл ЛР3 для фільтра й суми часу читання.
        List<Book> loopFiltered = new ArrayList<>();
        double loopHours = 0;
        for (Book book : BOOKS) {
            if (book.pages() >= 300) {
                loopFiltered.add(book);
            }
            loopHours += book.readingHours();
        }
        assertEquals(loopFiltered, queries.withAtLeastPages(300));
        assertEquals(loopHours, queries.totalReadingHours(), 1e-9);
    }

    @Test
    void summaryKeepsFirstOfEquallyExpensiveBooks() {
        CatalogProcessor processor = new CatalogProcessor();
        processor.processAll(List.of("Перша;А;10;100.00", "Друга;Б;20;100.00", "Третя;В;30;50.00"));
        assertEquals("Перша (А)", processor.mostExpensiveTitle());
        assertEquals(new PagePrice(60, 250.0), processor.summary().totals());
    }

    @Test
    void queriesSectionIsFormatted() {
        String text = QueriesFormatter.format(queries);
        assertTrue(text.contains("3) За форматом: друкована = 4, електронна = 3"), text);
        assertTrue(text.contains("4) Сторінки: n=7, сума=2300, середнє=328.57, мін=160, макс=512"), text);
        assertTrue(text.contains("    512  Сад Гетсиманський (Іван Багряний)"), text);
        assertTrue(QueriesFormatter.format(empty).contains("4) Сторінки: немає даних"));
    }
}
