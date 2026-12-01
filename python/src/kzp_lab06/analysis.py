"""Обчислення над записами: відбір, агрегування, унікальні значення, підсумок.

Функції повертають дані, а не текст, і не працюють із файлами.
"""

from collections import Counter
from collections.abc import Sequence
from typing import Any

from kzp_lab06.loader import Book

#: Поріг відбору варіанта 1: книжки, видані не раніше цього року.
RECENT_FROM_YEAR = 2020


def select_recent(records: Sequence[Book], min_year: int = RECENT_FROM_YEAR) -> list[Book]:
    """Повертає книжки з ``year >= min_year`` у порядку файла."""
    return [book for book in records if book["year"] >= min_year]


def count_by_genre(records: Sequence[Book]) -> dict[str, int]:
    """Рахує книжки за жанром; ключі впорядковано за алфавітом (стабільний звіт)."""
    genres = {book["genre"] for book in records}
    return {genre: sum(1 for book in records if book["genre"] == genre) for genre in sorted(genres)}


def unique_authors(records: Sequence[Book]) -> set[str]:
    """Повертає множину авторів (повтори зникають)."""
    return {book["author"] for book in records}


def total_pages(records: Sequence[Book]) -> int:
    """Повертає сумарну кількість сторінок (0 для порожнього входу)."""
    return sum(book["pages"] for book in records)


def longest_book(records: Sequence[Book]) -> Book | None:
    """Повертає книжку з найбільшою кількістю сторінок або ``None``.

    Серед рівних обирається перша у файлі: ``max`` повертає перший максимальний елемент.
    """
    return max(records, key=lambda book: book["pages"], default=None)


def find_duplicates(records: Sequence[Book]) -> list[tuple[str, str, int]]:
    """Повертає ключі (назва, автор, рік), що трапляються більше одного разу, за алфавітом."""
    # Counter рахує за один прохід: keys.count(key) у циклі дав би O(n²) на великому файлі.
    counts = Counter((book["title"], book["author"], book["year"]) for book in records)
    return sorted(key for key, number in counts.items() if number > 1)


def summarize(
    records: Sequence[Book],
    *metrics: str,
    min_year: int = 0,
    **labels: str,
) -> dict[str, Any]:
    """Обчислює суми вибраних числових метрик для книжок із ``year >= min_year``.

    ``metrics`` — назви числових полів (``"pages"``, ``"year"``), ``labels`` —
    підписи для них у результаті. Невідома метрика або підпис до неї — ``ValueError``;
    якщо всі записи відсіяно, визначені метрики дорівнюють 0.
    """
    numeric = {"pages", "year"}
    unknown = [name for name in (*metrics, *labels) if name not in numeric]
    if unknown:
        raise ValueError(f"Невідома метрика: {', '.join(unknown)}")
    selected = [book for book in records if book["year"] >= min_year]
    result: dict[str, Any] = {"count": len(selected)}
    for metric in metrics:
        result[labels.get(metric, metric)] = sum(book[metric] for book in selected)
    return result


def make_summary(records: Sequence[Book], min_year: int = RECENT_FROM_YEAR) -> dict[str, Any]:
    """Збирає всі показники звіту варіанта 1 в один словник."""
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
