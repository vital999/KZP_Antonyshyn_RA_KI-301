"""Читання CSV і перетворення рядків на типізовані записи."""

import csv
from collections.abc import Iterable, Iterator
from pathlib import Path
from typing import TypedDict

from kzp_lab06.errors import DataError

#: Обов'язкові стовпці варіанта 1 у порядку, в якому вони описані в REPORT.
REQUIRED_FIELDS = ("title", "author", "year", "pages", "genre")

MIN_YEAR = 1450
MAX_YEAR = 2100


class Book(TypedDict):
    """Типізований запис книжки після перевірки."""

    line: int
    title: str
    author: str
    year: int
    pages: int
    genre: str


def _text(row: dict[str, str | None], field: str, line: int) -> str:
    """Повертає непорожнє текстове значення поля без пробілів на краях."""
    value = row.get(field)
    if value is None:
        raise DataError(f"Рядок {line}: відсутнє значення поля {field}")
    value = value.strip()
    if not value:
        raise DataError(f"Рядок {line}: порожнє поле {field}")
    return value


def _integer(row: dict[str, str | None], field: str, line: int, low: int, high: int) -> int:
    """Перетворює поле на ціле число в межах ``low..high`` з контекстом помилки."""
    text = _text(row, field, line)
    try:
        number = int(text)
    except ValueError as error:
        raise DataError(
            f"Рядок {line}: поле {field} має бути цілим числом, отримано «{text}»"
        ) from error
    if not low <= number <= high:
        raise DataError(
            f"Рядок {line}: поле {field} має бути в межах {low}–{high}, отримано {number}"
        )
    return number


def parse_row(row: dict[str, str | None], line: int) -> Book:
    """Перевіряє один рядок ``DictReader`` і повертає типізований запис.

    Зайві значення в рядку (більше, ніж стовпців) — помилка; назва жанру
    нормалізується до нижнього регістру, щоб «Novel» і «novel» були одним жанром.
    """
    if None in row:
        raise DataError(f"Рядок {line}: зайві значення поза стовпцями")
    return Book(
        line=line,
        title=_text(row, "title", line),
        author=_text(row, "author", line),
        year=_integer(row, "year", line, MIN_YEAR, MAX_YEAR),
        pages=_integer(row, "pages", line, 1, 100_000),
        genre=_text(row, "genre", line).lower(),
    )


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
    """Ліниво розбирає CSV-рядки: по одному запису за раз (основа потокової обробки).

    Номер рядка береться з ``reader.line_num``, тому для значення в лапках із
    перенесенням рядка помилка вказує на останній фізичний рядок запису.
    """
    reader = csv.DictReader(lines)
    check_header(reader.fieldnames)
    reader.fieldnames = [name.strip() for name in reader.fieldnames or []]
    for row in reader:
        yield parse_row(row, reader.line_num)


def load_records(path: Path) -> list[Book]:
    """Читає весь CSV-файл (UTF-8) у список записів.

    Файл лише з заголовком дає порожній список. Файл не в UTF-8 —
    ``DataError`` з ``UnicodeDecodeError`` як першопричиною; відсутній файл —
    ``OSError`` (його обробляє CLI).
    """
    with path.open("r", encoding="utf-8", newline="") as source:
        try:
            return list(iter_records(source))
        except UnicodeDecodeError as error:
            raise DataError(f"Файл {path.name} не в кодуванні UTF-8") from error
