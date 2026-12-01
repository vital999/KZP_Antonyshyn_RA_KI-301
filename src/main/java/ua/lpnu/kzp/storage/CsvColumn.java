package ua.lpnu.kzp.storage;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Позначає поле, яке експортується, і задає назву його CSV-стовпця.
 *
 * <p>{@link RetentionPolicy#RUNTIME} залишає анотацію в class-файлі й доступною
 * рефлексії під час виконання; {@link ElementType#FIELD} дозволяє ставити її лише
 * над полем. Сама анотація нічого не виконує — її читає {@link AnnotatedFields}.</p>
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface CsvColumn {

    /**
     * Повертає заголовок CSV-стовпця.
     *
     * @return назва стовпця в першому рядку CSV
     */
    String value();
}
