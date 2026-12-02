"""Читання CSV і перетворення рядків на об'єкти ``PrintedBook`` / ``AudioBook``.

Обов'язкові стовпці — ``title,author,year,pages,genre`` (як у ЛР6). Необов'язкові:
``format`` (``printed`` — типово, або ``audio``) і ``duration`` (хвилини, обов'язкова
для аудіокниги). Файл ЛР6 без цих стовпців читається як набір друкованих книжок.
"""

import csv
from collections.abc import Callable, Iterable, Iterator
from pathlib import Path

from kzp_lab06.errors import DataError
from kzp_lab06.models import MAX_YEAR, MIN_YEAR, AudioBook, Book, PrintedBook

#: Обов'язкові стовпці варіанта 1.
REQUIRED_FIELDS = ("title", "author", "year", "pages", "genre")
#: Необов'язкові стовпці ЛР7.
OPTIONAL_FIELDS = ("format", "duration")

__all__ = ["MAX_YEAR", "MIN_YEAR", "REQUIRED_FIELDS", "Book", "iter_records", "load_records"]


def _raw(row: dict[str, str | None], field: str, line: int) -> str:
    """Повертає значення поля як є або кидає ``DataError``, якщо значення відсутнє."""
    value = row.get(field)
    if value is None:
        raise DataError(f"Рядок {line}: відсутнє значення поля {field}")
    return value


def _integer(row: dict[str, str | None], field: str, line: int) -> int:
    """Перетворює текст на ``int``; діапазон перевіряє setter моделі."""
    text = _raw(row, field, line).strip()
    if not text:
        raise DataError(f"Рядок {line}: порожнє поле {field}")
    try:
        return int(text)
    except ValueError as error:
        raise DataError(
            f"Рядок {line}: поле {field} має бути цілим числом, отримано «{text}»"
        ) from error


def _printed(row: dict[str, str | None], line: int, **fields: object) -> Book:
    """Створює друковану книжку; заповнена тривалість для неї — помилка."""
    if (row.get("duration") or "").strip():
        raise DataError(f"Рядок {line}: тривалість задається лише для format=audio")
    return PrintedBook(**fields, line=line)  # type: ignore[arg-type]


def _audio(row: dict[str, str | None], line: int, **fields: object) -> Book:
    """Створює аудіокнигу; тривалість обов'язкова."""
    return AudioBook(**fields, duration=_integer(row, "duration", line), line=line)  # type: ignore[arg-type]


#: Фабрики підтипів за значенням стовпця ``format`` — без if/elif за класами.
FACTORIES: dict[str, Callable[..., Book]] = {"printed": _printed, "audio": _audio}


def parse_row(row: dict[str, str | None], line: int) -> Book:
    """Перетворює рядок ``DictReader`` на об'єкт; помилку моделі доповнює номером рядка."""
    if None in row:
        raise DataError(f"Рядок {line}: зайві значення поза стовпцями")
    kind = (row.get("format") or "printed").strip().lower() or "printed"
    factory = FACTORIES.get(kind)
    if factory is None:
        raise DataError(f"Рядок {line}: невідомий формат «{kind}» (очікується printed або audio)")
    fields = {
        "title": _raw(row, "title", line),
        "author": _raw(row, "author", line),
        "year": _integer(row, "year", line),
        "pages": _integer(row, "pages", line),
        "genre": _raw(row, "genre", line),
    }
    try:
        return factory(row, line, **fields)
    except DataError:
        raise  # уже містить номер рядка (DataError — нащадок ValueError)
    except (ValueError, TypeError) as error:
        raise DataError(f"Рядок {line}: {error}") from error


def check_header(fieldnames: list[str] | None) -> None:
    """Перевіряє заголовок: файл не порожній, обов'язкові стовпці є, назви не повторюються."""
    if not fieldnames:
        raise DataError("Рядок 1: порожній файл без заголовка")
    names = [name.strip() for name in fieldnames]
    duplicates = sorted({name for name in names if names.count(name) > 1})
    if duplicates:
        raise DataError(f"Рядок 1: повторені стовпці: {', '.join(duplicates)}")
    missing = [field for field in REQUIRED_FIELDS if field not in names]
    if missing:
        raise DataError(f"Рядок 1: відсутні стовпці: {', '.join(missing)}")


def iter_records(lines: Iterable[str]) -> Iterator[Book]:
    """Ліниво перетворює CSV-рядки на об'єкти (основа потокової обробки)."""
    reader = csv.DictReader(lines)
    check_header(reader.fieldnames)
    reader.fieldnames = [name.strip() for name in reader.fieldnames or []]
    for row in reader:
        yield parse_row(row, reader.line_num)


def load_records(path: Path) -> list[Book]:
    """Читає весь CSV-файл (UTF-8) у список об'єктів.

    Файл лише з заголовком дає порожній список; файл не в UTF-8 — ``DataError`` з
    ``UnicodeDecodeError`` у ``__cause__``; відсутній файл — ``OSError``.
    """
    with path.open("r", encoding="utf-8", newline="") as source:
        try:
            return list(iter_records(source))
        except UnicodeDecodeError as error:
            raise DataError(f"Файл {path.name} не в кодуванні UTF-8") from error
