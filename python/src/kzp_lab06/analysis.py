"""Обчислення над об'єктами книжок: відбір, агрегування, унікальні значення, підсумок.

Функції звертаються до атрибутів і спільного методу ``reading_time()``; жодна не
перевіряє конкретний підтип.
"""

from collections import Counter
from collections.abc import Iterable, Sequence
from typing import Any

from kzp_lab06.models import Book, LibrarySummary, ReadingTimeAware

#: Поріг відбору варіанта 1: книжки, видані не раніше цього року.
RECENT_FROM_YEAR = 2020


def select_recent(records: Sequence[Book], min_year: int = RECENT_FROM_YEAR) -> list[Book]:
    """Повертає книжки з ``year >= min_year`` у порядку файла."""
    return [book for book in records if book.year >= min_year]


def count_by_genre(records: Sequence[Book]) -> dict[str, int]:
    """Рахує книжки за жанром; ключі впорядковано за алфавітом."""
    counts = Counter(book.genre for book in records)
    return {genre: counts[genre] for genre in sorted(counts)}


def unique_authors(records: Iterable[ReadingTimeAware]) -> set[str]:
    """Повертає множину авторів."""
    return {book.author for book in records}


def total_pages(records: Sequence[Book]) -> int:
    """Повертає сумарну кількість сторінок."""
    return sum(book.pages for book in records)


def longest_book(records: Sequence[Book]) -> Book | None:
    """Повертає книжку з найбільшою кількістю сторінок (першу серед рівних) або ``None``."""
    return max(records, key=lambda book: book.pages, default=None)


def find_duplicates(records: Sequence[Book]) -> list[tuple[str, str, int]]:
    """Повертає ключі (назва, автор, рік), що трапляються більше одного разу."""
    counts = Counter(book.key for book in records)
    return sorted(key for key, number in counts.items() if number > 1)


def total_reading_time(records: Iterable[ReadingTimeAware]) -> float:
    """Сумарний час читання — поліморфний виклик ``reading_time()`` для кожного об'єкта."""
    return sum(item.reading_time() for item in records)


def top_author(records: Iterable[ReadingTimeAware]) -> tuple[str | None, int]:
    """Повертає автора з найбільшою кількістю книжок (за рівності — перший за алфавітом)."""
    counts = Counter(item.author for item in records)
    if not counts:
        return None, 0
    author = min(counts, key=lambda name: (-counts[name], name))
    return author, counts[author]


def summarize(
    records: Sequence[Book],
    *metrics: str,
    min_year: int = 0,
    **labels: str,
) -> dict[str, Any]:
    """Суми вибраних числових метрик (``pages``, ``year``) для книжок із ``year >= min_year``."""
    numeric = {"pages", "year"}
    unknown = [name for name in (*metrics, *labels) if name not in numeric]
    if unknown:
        raise ValueError(f"Невідома метрика: {', '.join(unknown)}")
    selected = [book for book in records if book.year >= min_year]
    result: dict[str, Any] = {"count": len(selected)}
    for metric in metrics:
        result[labels.get(metric, metric)] = sum(getattr(book, metric) for book in selected)
    return result


def make_summary(records: Sequence[Book], min_year: int = RECENT_FROM_YEAR) -> dict[str, Any]:
    """Збирає всі показники звіту ЛР6 в один словник (формат звіту не змінився)."""
    return {
        "count": len(records),
        "total_pages": total_pages(records),
        "longest": longest_book(records),
        "min_year": min_year,
        "recent": select_recent(records, min_year),
        "by_genre": count_by_genre(records),
        "authors": sorted(unique_authors(records)),
        "duplicates": find_duplicates(records),
    }


def library_summary(records: Sequence[Book]) -> LibrarySummary:
    """Будує незмінний підсумок ЛР7: кількість, підтипи, топ автор і час читання."""
    kinds = Counter(book.kind for book in records)
    author, books = top_author(records)
    return LibrarySummary(
        count=len(records),
        printed=kinds["printed"],
        audio=kinds["audio"],
        top_author=author,
        top_author_books=books,
        total_hours=round(total_reading_time(records), 2),
    )
