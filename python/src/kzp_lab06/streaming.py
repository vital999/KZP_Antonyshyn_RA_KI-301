"""Потокова обробка великого CSV (завдання із зірочкою).

Записи читаються генератором по одному, агрегати оновлюються на ходу, тому
пам'ять залежить від кількості різних жанрів і авторів, а не від кількості рядків.
"""

import csv
import itertools
import random
import tracemalloc
from collections import Counter
from collections.abc import Callable, Iterable
from pathlib import Path
from typing import Any

from kzp_lab06.analysis import RECENT_FROM_YEAR, make_summary
from kzp_lab06.errors import DataError
from kzp_lab06.loader import REQUIRED_FIELDS, Book, iter_records, load_records


def summarize_stream(
    records: Iterable[Book], min_year: int = RECENT_FROM_YEAR, *, track_duplicates: bool = True
) -> dict[str, Any]:
    """Обчислює той самий підсумок, що й ``make_summary``, за один прохід ітератора.

    Відібрані книжки зберігаються, бо вони потрапляють у звіт (їх небагато).
    Пошук дублікатів потребує множини вже бачених ключів, тобто пам'яті,
    пропорційної кількості різних книжок; з ``track_duplicates=False`` її немає,
    а поле ``duplicates`` у результаті — порожній список.
    """
    count = 0
    pages = 0
    longest: Book | None = None
    recent: list[Book] = []
    genres: Counter[str] = Counter()
    authors: set[str] = set()
    seen: set[tuple[str, str, int]] = set()
    duplicates: set[tuple[str, str, int]] = set()
    for book in records:
        count += 1
        pages += book["pages"]
        if longest is None or book["pages"] > longest["pages"]:
            longest = book
        if book["year"] >= min_year:
            recent.append(book)
        genres[book["genre"]] += 1
        authors.add(book["author"])
        if track_duplicates:
            key = (book["title"], book["author"], book["year"])
            if key in seen:
                duplicates.add(key)
            seen.add(key)
    return {
        "count": count,
        "total_pages": pages,
        "longest": longest,
        "min_year": min_year,
        "recent": recent,
        "by_genre": dict(sorted(genres.items())),
        "authors": sorted(authors),
        "duplicates": sorted(duplicates),
    }


def stream_summary(
    path: Path,
    min_year: int = RECENT_FROM_YEAR,
    limit: int | None = None,
    *,
    track_duplicates: bool = True,
) -> dict[str, Any]:
    """Читає файл потоково; ``limit`` обмежує кількість записів через ``itertools.islice``."""
    with path.open("r", encoding="utf-8", newline="") as source:
        try:
            records = itertools.islice(iter_records(source), limit)
            return summarize_stream(records, min_year, track_duplicates=track_duplicates)
        except UnicodeDecodeError as error:
            raise DataError(f"Файл {path.name} не в кодуванні UTF-8") from error


def generate_csv(path: Path, rows: int, seed: int = 6) -> None:
    """Створює великий тестовий CSV із ``rows`` записами (детерміновано за ``seed``)."""
    rng = random.Random(seed)
    genres = ["poetry", "novel", "story", "drama", "nonfiction"]
    with path.open("w", encoding="utf-8", newline="") as target:
        writer = csv.writer(target)
        writer.writerow(REQUIRED_FIELDS)
        for number in range(rows):
            writer.writerow(
                [
                    f"Книга {number}",
                    f"Автор {number % 997}",
                    rng.randint(1900, 2025),
                    rng.randint(20, 900),
                    genres[number % len(genres)],
                ]
            )


def measure(function: Callable[[], dict[str, Any]]) -> tuple[dict[str, Any], int]:
    """Виконує функцію й повертає її результат і пік виділеної пам'яті (байти)."""
    tracemalloc.start()
    try:
        result = function()
        _, peak = tracemalloc.get_traced_memory()
    finally:
        tracemalloc.stop()
    return result, peak


def compare(path: Path, min_year: int = RECENT_FROM_YEAR) -> dict[str, Any]:
    """Порівнює пам'ять базового (список) і потокового підходів на одному файлі."""
    basic, basic_peak = measure(lambda: make_summary(load_records(path), min_year))
    streamed, stream_peak = measure(lambda: stream_summary(path, min_year))
    _, lean_peak = measure(lambda: stream_summary(path, min_year, track_duplicates=False))
    return {
        "same": basic == streamed,
        "basic_peak": basic_peak,
        "stream_peak": stream_peak,
        "lean_peak": lean_peak,
    }


if __name__ == "__main__":
    import sys
    import tempfile

    rows = int(sys.argv[1]) if len(sys.argv) > 1 else 100_000
    with tempfile.TemporaryDirectory() as folder:
        big = Path(folder) / "big.csv"
        generate_csv(big, rows)
        result = compare(big)
    print(f"Записів: {rows}")
    print(f"Результати однакові: {'так' if result['same'] else 'ні'}")
    print(f"Пік пам'яті, список: {result['basic_peak'] / 2**20:8.2f} МіБ")
    print(f"Пік пам'яті, потік:  {result['stream_peak'] / 2**20:8.2f} МіБ")
    print(f"Потік без дублікатів: {result['lean_peak'] / 2**20:7.2f} МіБ")
