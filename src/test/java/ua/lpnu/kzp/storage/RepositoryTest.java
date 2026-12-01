package ua.lpnu.kzp.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

/** Тести параметризованого сховища {@link Repository}. */
class RepositoryTest {

    @Test
    void addAndSnapshotKeepInsertionOrder() {
        Repository<String> repository = new Repository<>();
        assertTrue(repository.isEmpty());
        repository.add("б");
        repository.add("а");
        assertEquals(List.of("б", "а"), repository.all());
        assertEquals(2, repository.size());
    }

    @Test
    void snapshotIsImmutableAndDetached() {
        Repository<String> repository = new Repository<>();
        repository.add("x");
        List<String> snapshot = repository.all();
        assertThrows(UnsupportedOperationException.class, () -> snapshot.add("y"));
        repository.add("z");
        assertEquals(List.of("x"), snapshot);
        assertEquals(List.of("x", "z"), repository.all());
    }

    @Test
    void findAcceptsPredicateOfSupertype() {
        Repository<Integer> repository = new Repository<>();
        repository.addAll(List.of(5, 12, 7, 20));
        Predicate<Object> evenText = value -> value.toString().endsWith("0") || value.toString().endsWith("2");
        assertEquals(List.of(12, 20), repository.find(evenText));
        assertEquals(List.of(), repository.find(value -> value > 100));
    }

    @Test
    void nullItemsAreRejectedWithoutPartialAdd() {
        Repository<String> repository = new Repository<>();
        assertThrows(NullPointerException.class, () -> repository.add(null));
        assertThrows(NullPointerException.class, () -> repository.addAll(Arrays.asList("a", null)));
        assertTrue(repository.isEmpty());
        assertThrows(NullPointerException.class, () -> repository.find(null));
    }
}
