package ua.lpnu.kzp.storage;

import java.util.ArrayList;
import java.util.List;

/**
 * Документний CSV-парсер на основі скінченного автомата.
 *
 * <p>Розбирає весь текст, а не окремі фізичні рядки: кома та перенесення рядка
 * всередині лапок належать значенню, поза лапками — розділяють поля та записи.
 * {@code split(",")} для цього не годиться, бо розрізає поле {@code "Карти, що говорять"}.</p>
 *
 * <p>Правила: роздільник полів — кома; записів — {@code \r\n}, {@code \n} або {@code \r};
 * значення в лапках може містити кому, перенесення рядка та подвоєну лапку {@code ""};
 * BOM на початку ігнорується; порожні рядки між записами пропускаються;
 * останнє перенесення рядка не створює порожнього запису.</p>
 */
public final class CsvParser {

    private CsvParser() {
    }

    /** Стан автомата. */
    private enum State {
        /** Початок поля: ще не прочитано жодного символу. */
        FIELD_START,
        /** Значення без лапок. */
        UNQUOTED,
        /** Значення в лапках. */
        QUOTED,
        /** Щойно прочитано лапку всередині значення в лапках: це або кінець, або {@code ""}. */
        QUOTE_IN_QUOTED
    }

    /**
     * Розбирає CSV-документ.
     *
     * @param text увесь текст документа
     * @return незмінний список записів, кожен — незмінний список значень полів
     * @throws DataStorageException якщо лапки не закрито, лапка стоїть усередині значення
     *                              без лапок або після закривальної лапки йде інший символ
     */
    public static List<List<String>> parseDocument(String text) throws DataStorageException {
        if (text == null) {
            throw new DataStorageException("CSV-документ не може бути null");
        }
        List<List<String>> records = new ArrayList<>();
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        State state = State.FIELD_START;
        int line = 1;
        int start = !text.isEmpty() && text.charAt(0) == '﻿' ? 1 : 0;
        for (int i = start; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (state) {
                case FIELD_START, UNQUOTED -> {
                    if (c == ',') {
                        fields.add(current.toString());
                        current.setLength(0);
                        state = State.FIELD_START;
                    } else if (c == '\r' || c == '\n') {
                        i = skipLf(text, i);
                        endRecord(records, fields, current, state);
                        line++;
                        state = State.FIELD_START;
                    } else if (c == '"') {
                        if (state == State.UNQUOTED) {
                            throw new DataStorageException(
                                    "Рядок %d: лапка всередині значення без лапок".formatted(line));
                        }
                        state = State.QUOTED;
                    } else {
                        current.append(c);
                        state = State.UNQUOTED;
                    }
                }
                case QUOTED -> {
                    if (c == '"') {
                        state = State.QUOTE_IN_QUOTED;
                    } else {
                        if (c == '\n' || c == '\r' && !(i + 1 < text.length() && text.charAt(i + 1) == '\n')) {
                            line++;
                        }
                        current.append(c);
                    }
                }
                case QUOTE_IN_QUOTED -> {
                    if (c == '"') {
                        current.append('"');
                        state = State.QUOTED;
                    } else if (c == ',') {
                        fields.add(current.toString());
                        current.setLength(0);
                        state = State.FIELD_START;
                    } else if (c == '\r' || c == '\n') {
                        i = skipLf(text, i);
                        endRecord(records, fields, current, state);
                        line++;
                        state = State.FIELD_START;
                    } else {
                        throw new DataStorageException(
                                "Рядок %d: після закривальної лапки очікується кома або кінець запису".formatted(line));
                    }
                }
                default -> throw new IllegalStateException(state.name());
            }
        }
        if (state == State.QUOTED) {
            throw new DataStorageException("Рядок %d: лапки не закрито до кінця файла".formatted(line));
        }
        if (state != State.FIELD_START || !fields.isEmpty()) {
            endRecord(records, fields, current, state);
        }
        return List.copyOf(records);
    }

    /** Пропускає {@code \n} після {@code \r}, щоб {@code \r\n} був одним роздільником. */
    private static int skipLf(String text, int i) {
        return text.charAt(i) == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n' ? i + 1 : i;
    }

    /* Завершує запис; порожній рядок (одне порожнє поле без лапок) пропускається. */
    private static void endRecord(List<List<String>> records, List<String> fields,
            StringBuilder current, State state) {
        boolean blankLine = fields.isEmpty() && current.length() == 0 && state == State.FIELD_START;
        if (!blankLine) {
            fields.add(current.toString());
            records.add(List.copyOf(fields));
        }
        fields.clear();
        current.setLength(0);
    }
}
