package ua.lpnu.kzp.storage;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * Типобезпечне сховище об'єктів у пам'яті.
 *
 * <p>Параметр типу {@code T} перевіряється компілятором: {@code Repository<BookRecord>}
 * приймає лише {@code BookRecord}, тому під час читання приведення типів не потрібні.
 * Внутрішній список назовні не видається: {@link #all()} повертає незмінний знімок.</p>
 *
 * @param <T> тип записів сховища
 */
public final class Repository<T> {

    private final List<T> items = new ArrayList<>();

    /** Створює порожнє сховище. */
    public Repository() {
        // Початковий стан — порожній список.
    }

    /**
     * Додає непорожній запис до сховища.
     *
     * @param item запис
     * @throws NullPointerException якщо {@code item == null}
     */
    public void add(T item) {
        items.add(Objects.requireNonNull(item, "item"));
    }

    /**
     * Додає всі записи колекції в порядку її обходу.
     *
     * @param source записи, жоден з яких не {@code null}
     * @throws NullPointerException якщо колекція або один із записів {@code null};
     *                              у цьому разі сховище не змінюється
     */
    public void addAll(Collection<? extends T> source) {
        // List.copyOf відкидає null до зміни сховища — додавання «все або нічого».
        items.addAll(List.copyOf(source));
    }

    /**
     * Повертає незмінний знімок усіх записів у порядку додавання.
     *
     * @return знімок, який не змінюється разом зі сховищем
     */
    public List<T> all() {
        return List.copyOf(items);
    }

    /**
     * Повертає записи, що задовольняють умову, у порядку додавання.
     *
     * <p>{@code Predicate<? super T>} дозволяє передати умову для {@code T} або будь-якого
     * його супертипу, наприклад {@code Predicate<Object>}.</p>
     *
     * @param condition умова відбору
     * @return незмінний список знайдених записів
     */
    public List<T> find(Predicate<? super T> condition) {
        Objects.requireNonNull(condition, "condition");
        return items.stream().filter(condition).toList();
    }

    /** @return кількість записів */
    public int size() {
        return items.size();
    }

    /** @return {@code true}, якщо записів немає */
    public boolean isEmpty() {
        return items.isEmpty();
    }
}
