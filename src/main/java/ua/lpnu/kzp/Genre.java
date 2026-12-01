package ua.lpnu.kzp;

/**
 * Жанр книжки для записів {@link BookRecord} (ЛР5, варіант 1).
 *
 * <p>У CSV зберігається ім'я константи ({@code POETRY}), а українська назва
 * використовується лише у звітах.</p>
 */
public enum Genre {
    /** Поезія. */
    POETRY("поезія"),
    /** Роман. */
    NOVEL("роман"),
    /** Повість або оповідання. */
    STORY("повість"),
    /** Драма. */
    DRAMA("драма"),
    /** Документальна література. */
    NONFICTION("документалістика");

    private final String label;

    Genre(String label) {
        this.label = label;
    }

    /** @return українська назва жанру */
    public String label() {
        return label;
    }
}
