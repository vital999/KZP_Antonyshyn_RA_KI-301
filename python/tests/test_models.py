"""Тести об'єктної моделі ЛР7: властивості, підтипи, протокол, dataclass, спецметоди."""

import dataclasses
from collections.abc import Callable
from pathlib import Path

import pytest

from conftest import DATA
from kzp_lab06.analysis import library_summary, top_author, total_reading_time, unique_authors
from kzp_lab06.errors import DataError
from kzp_lab06.loader import load_records
from kzp_lab06.models import AudioBook, Book, LibrarySummary, PrintedBook, ReadingTimeAware

HEADER7 = "title,author,year,pages,genre,format,duration\n"


def printed(**changes: object) -> PrintedBook:
    """Друкована книжка з типовими полями."""
    fields = {
        "title": "Кобзар",
        "author": "Тарас Шевченко",
        "year": 1840,
        "pages": 368,
        "genre": "poetry",
    } | changes
    return PrintedBook(**fields)  # type: ignore[arg-type]


def audio(duration: int = 540) -> AudioBook:
    """Аудіокнига з типовими полями."""
    return AudioBook("Кобзар", "Тарас Шевченко", 1840, 368, "poetry", duration=duration)


def test_base_class_is_abstract() -> None:
    """Базовий Book не можна створити без реалізації reading_time()."""
    with pytest.raises(TypeError):
        Book("a", "b", 2000, 1, "x")  # type: ignore[abstract]


def test_properties_normalize_values() -> None:
    """Setter-и відкидають пробіли й переводять жанр у нижній регістр."""
    book = printed(title="  Кобзар ", genre=" Poetry ")
    assert (book.title, book.genre) == ("Кобзар", "poetry")


@pytest.mark.parametrize(
    ("field", "value", "message"),
    [
        ("year", 1449, "поле year має бути в межах 1450–2100, отримано 1449"),
        ("year", 2101, "поле year має бути в межах 1450–2100, отримано 2101"),
        ("pages", 0, "поле pages має бути в межах 1–100000, отримано 0"),
        ("author", "   ", "порожнє поле author"),
    ],
)
def test_setter_rejects_invalid_value(field: str, value: object, message: str) -> None:
    """Setter відхиляє значення поза межами; об'єкт лишається у попередньому стані."""
    book = printed()
    with pytest.raises(ValueError, match=message):
        setattr(book, field, value)
    assert book == printed()


def test_setter_accepts_boundaries_and_rejects_bool() -> None:
    """Граничні 1450/2100, 1 сторінка й 1 хвилина допустимі; bool — не число."""
    book = printed(year=1450, pages=1)
    book.year = 2100
    assert (book.year, book.pages) == (2100, 1)
    assert audio(duration=1).duration == 1
    with pytest.raises(TypeError):
        book.pages = True  # type: ignore[assignment]
    with pytest.raises(ValueError, match="duration"):
        audio(duration=0)


def test_subtypes_compute_reading_time_differently() -> None:
    """Друкована: сторінки × 2 хв; аудіо: тривалість. Одна операція — різні формули."""
    assert printed().reading_time() == pytest.approx(368 * 2 / 60)
    assert audio(540).reading_time() == pytest.approx(9.0)
    assert (printed().kind, audio().kind) == ("printed", "audio")


def test_equality_hash_and_duplicates() -> None:
    """Рівність — за класом і полями; номер рядка не впливає; різні підтипи не рівні."""
    assert printed() == PrintedBook("Кобзар", "Тарас Шевченко", 1840, 368, "poetry", line=99)
    assert len({printed(), printed(), audio()}) == 2
    assert printed() != audio()
    assert printed().key == audio().key
    assert audio(540) != audio(541)
    assert printed() != "Кобзар"


def test_ordering_and_text_forms() -> None:
    """Впорядкування за автором, назвою, роком; __str__ для людини, __repr__ для розробника."""
    books = [printed(author="Леся Українка", title="Лісова пісня", year=1911), printed()]
    assert [book.author for book in sorted(books)] == ["Леся Українка", "Тарас Шевченко"]
    assert printed() <= printed()
    assert str(printed()) == "Кобзар — Тарас Шевченко (1840)"
    assert repr(audio()) == (
        "AudioBook(title='Кобзар', author='Тарас Шевченко', year=1840, pages=368, "
        "genre='poetry', duration=540)"
    )


def test_protocol_and_duck_typing() -> None:
    """Обидва підтипи й сторонній клас задовольняють протокол; аналіз не дивиться на клас."""

    class Lecture:
        """Не книжка, але має назву, автора й час."""

        title = "Лекція"
        author = "Іванов Ю. С."

        def reading_time(self) -> float:
            return 1.5

    items = [printed(), audio(), Lecture()]
    assert all(isinstance(item, ReadingTimeAware) for item in items)
    assert total_reading_time(items) == pytest.approx(368 * 2 / 60 + 9 + 1.5)
    assert unique_authors(items) == {"Тарас Шевченко", "Іванов Ю. С."}
    assert top_author(items) == ("Тарас Шевченко", 2)


def test_frozen_dataclass_summary() -> None:
    """LibrarySummary незмінний, порівнюється за значеннями й має зрозумілий текст."""
    summary = library_summary([printed(), audio()])
    expected = LibrarySummary(
        count=2,
        printed=1,
        audio=1,
        top_author="Тарас Шевченко",
        top_author_books=2,
        total_hours=21.27,
    )
    assert summary == expected
    with pytest.raises(dataclasses.FrozenInstanceError):
        summary.count = 5  # type: ignore[misc]
    assert "топ автор: Тарас Шевченко (2)" in str(summary)


def test_summary_of_empty_input() -> None:
    """Порожній вхід: нулі й відсутній топ автор."""
    summary = library_summary([])
    assert summary == LibrarySummary(0, 0, 0, None, 0, 0)
    assert "топ автор: немає" in str(summary)


def test_loader_creates_both_subtypes() -> None:
    """data/library.csv дає об'єкти обох підтипів, дубль і граничні значення."""
    books = load_records(DATA / "library.csv")
    assert len(books) == 10
    assert {type(book).__name__ for book in books} == {"PrintedBook", "AudioBook"}
    assert books[2] == books[9]
    assert min(book.year for book in books) == 1450
    assert library_summary(books).top_author == "Іван Багряний"


@pytest.mark.parametrize(
    ("row", "message"),
    [
        ("Тигролови,Іван Багряний,1944,304,novel,audio,", "Рядок 2: порожнє поле duration"),
        (
            "Кобзар,Тарас Шевченко,1840,368,poetry,printed,60",
            "Рядок 2: тривалість задається лише для format=audio",
        ),
        ("Кобзар,Тарас Шевченко,1840,368,poetry,ebook,", "Рядок 2: невідомий формат «ebook»"),
        (
            "Тигролови,Іван Багряний,1944,304,novel,audio,0",
            "Рядок 2: поле duration має бути в межах 1–6000, отримано 0",
        ),
    ],
)
def test_loader_rejects_bad_subtype_rows(
    make_csv: Callable[[str], Path], row: str, message: str
) -> None:
    """Помилки формату й тривалості повідомляють номер рядка."""
    with pytest.raises(DataError, match=message):
        load_records(make_csv(HEADER7 + row + "\n"))


def test_broken_library_file() -> None:
    """Зразковий пошкоджений файл ЛР7."""
    with pytest.raises(DataError, match=r"^Рядок 3: порожнє поле duration$"):
        load_records(DATA / "library-broken.csv")
