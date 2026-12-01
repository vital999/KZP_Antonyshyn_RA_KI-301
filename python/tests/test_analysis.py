"""Тести функцій аналізу."""

import pytest

from kzp_lab06.analysis import (
    count_by_genre,
    find_duplicates,
    longest_book,
    make_summary,
    select_recent,
    summarize,
    total_pages,
    unique_authors,
)
from kzp_lab06.loader import Book


def book(title: str, author: str, year: int, pages: int, genre: str) -> Book:
    """Створює запис для тесту."""
    return Book(line=2, title=title, author=author, year=year, pages=pages, genre=genre)


KOBZAR = book("Кобзар", "Тарас Шевченко", 1840, 368, "poetry")
SAD = book("Сад Гетсиманський", "Іван Багряний", 1950, 512, "novel")
TYHROLOVY = book("Тигролови", "Іван Багряний", 1944, 304, "novel")
DID = book("Мій дід танцював краще за всіх", "Катерина Бабкіна", 2021, 256, "novel")
EDGE = book("Межа", "Автор", 2020, 512, "story")
RECORDS = [KOBZAR, SAD, TYHROLOVY, DID, EDGE]


def test_select_recent_includes_threshold() -> None:
    """Відбір year >= 2020 включає межу й зберігає порядок файла."""
    assert select_recent(RECORDS) == [DID, EDGE]
    assert select_recent(RECORDS, min_year=2021) == [DID]
    assert select_recent([]) == []


def test_count_by_genre_sorted_keys() -> None:
    """Словник кількостей має відсортовані ключі незалежно від порядку входу."""
    result = count_by_genre(list(reversed(RECORDS)))
    assert result == {"novel": 3, "poetry": 1, "story": 1}
    assert list(result) == ["novel", "poetry", "story"]
    assert count_by_genre([]) == {}


def test_unique_authors_removes_repeats() -> None:
    """Множина авторів не містить повторів."""
    assert unique_authors(RECORDS) == {
        "Тарас Шевченко",
        "Іван Багряний",
        "Катерина Бабкіна",
        "Автор",
    }


def test_totals_and_longest() -> None:
    """Сума сторінок і найдовша книга; серед рівних — перша у файлі."""
    assert total_pages(RECORDS) == 1952
    assert longest_book(RECORDS) is SAD
    assert total_pages([]) == 0
    assert longest_book([]) is None


def test_duplicates() -> None:
    """Дублікат за (назва, автор, рік) знаходиться один раз; інший рік — не дублікат."""
    copy = book("Кобзар", "Тарас Шевченко", 1840, 400, "poetry")
    other_year = book("Кобзар", "Тарас Шевченко", 1860, 368, "poetry")
    records = [*RECORDS, copy, copy, other_year]
    assert find_duplicates(records) == [("Кобзар", "Тарас Шевченко", 1840)]
    assert make_summary(records)["count"] == 8
    assert find_duplicates(RECORDS) == []


def test_summarize_with_args_kwargs_and_default() -> None:
    """*metrics, **labels і типове min_year=0."""
    assert summarize(RECORDS) == {"count": 5}
    assert summarize(RECORDS, "pages") == {"count": 5, "pages": 1952}
    assert summarize(RECORDS, "pages", "year", min_year=2020, pages="Сторінки") == {
        "count": 2,
        "Сторінки": 768,
        "year": 4041,
    }


def test_summarize_all_filtered_gives_zero() -> None:
    """Якщо всі записи відсіяно, визначена метрика дорівнює 0, а не відсутня."""
    assert summarize(RECORDS, "pages", min_year=3000) == {"count": 0, "pages": 0}


@pytest.mark.parametrize(("metrics", "labels"), [(("price",), {}), (("pages",), {"genre": "Жанр"})])
def test_summarize_rejects_unknown_metric(metrics: tuple[str, ...], labels: dict[str, str]) -> None:
    """Невідома метрика або підпис до неї — ValueError, а не мовчки неповний результат."""
    with pytest.raises(ValueError, match="Невідома метрика"):
        summarize(RECORDS, *metrics, **labels)


def test_make_summary_on_empty_input() -> None:
    """Порожній вхід дає нулі та порожні колекції."""
    assert make_summary([]) == {
        "count": 0,
        "total_pages": 0,
        "longest": None,
        "min_year": 2020,
        "recent": [],
        "by_genre": {},
        "authors": [],
        "duplicates": [],
    }
