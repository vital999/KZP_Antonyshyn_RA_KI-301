"""Тести читання й перевірки CSV."""

from collections.abc import Callable
from pathlib import Path

import pytest

from conftest import DATA, HEADER
from kzp_lab06.errors import DataError
from kzp_lab06.loader import load_records, parse_row


def test_valid_file_is_typed(make_csv: Callable[[str], Path]) -> None:
    """Числа стають int, текст очищається від пробілів, жанр — у нижньому регістрі."""
    path = make_csv(HEADER + " Кобзар ,Тарас Шевченко,1840, 368 ,Poetry\n")
    assert load_records(path) == [
        {
            "line": 2,
            "title": "Кобзар",
            "author": "Тарас Шевченко",
            "year": 1840,
            "pages": 368,
            "genre": "poetry",
        }
    ]


def test_sample_data_file() -> None:
    """Зразковий файл містить 12 записів, зокрема назву з комою й лапками."""
    records = load_records(DATA / "input.csv")
    assert len(records) == 12
    assert any(book["title"] == 'Intermezzo, "Fata morgana" та інші' for book in records)


def test_header_only_gives_empty_list(make_csv: Callable[[str], Path]) -> None:
    """Файл лише з заголовком — порожній, але коректний набір."""
    assert load_records(make_csv(HEADER)) == []
    assert load_records(DATA / "empty.csv") == []


def test_completely_empty_file_is_an_error(make_csv: Callable[[str], Path]) -> None:
    """Файл без заголовка — помилка, а не порожній звіт."""
    with pytest.raises(DataError, match="порожній файл без заголовка"):
        load_records(make_csv(""))


def test_bad_number_keeps_line_field_and_cause(make_csv: Callable[[str], Path]) -> None:
    """Помилка числа називає рядок і поле та зберігає ValueError як першопричину."""
    path = make_csv(
        HEADER
        + "Кобзар,Тарас Шевченко,1840,368,poetry\nЗахар Беркут,Іван Франко,тисяча,192,story\n"
    )
    with pytest.raises(DataError) as info:
        load_records(path)
    assert str(info.value) == "Рядок 3: поле year має бути цілим числом, отримано «тисяча»"
    assert isinstance(info.value.__cause__, ValueError)


def test_broken_sample_file() -> None:
    """Зразковий пошкоджений файл дає DataError з номером рядка."""
    with pytest.raises(DataError, match=r"^Рядок 3: поле year"):
        load_records(DATA / "broken.csv")


@pytest.mark.parametrize(
    ("row", "message"),
    [
        (
            "Кобзар,Тарас Шевченко,1840,0,poetry",
            "Рядок 2: поле pages має бути в межах 1–100000, отримано 0",
        ),
        (
            "Кобзар,Тарас Шевченко,1840,-5,poetry",
            "Рядок 2: поле pages має бути в межах 1–100000, отримано -5",
        ),
        (
            "Кобзар,Тарас Шевченко,3000,368,poetry",
            "Рядок 2: поле year має бути в межах 1450–2100, отримано 3000",
        ),
        ("Кобзар,,1840,368,poetry", "Рядок 2: порожнє поле author"),
        ("Кобзар,Тарас Шевченко,1840", "Рядок 2: відсутнє значення поля pages"),
        ("Кобзар,Тарас Шевченко,1840,368,poetry,зайве", "Рядок 2: зайві значення поза стовпцями"),
    ],
)
def test_invalid_rows(make_csv: Callable[[str], Path], row: str, message: str) -> None:
    """Недодатні сторінки, рік поза межами, порожні, відсутні та зайві значення."""
    with pytest.raises(DataError) as info:
        load_records(make_csv(HEADER + row + "\n"))
    assert str(info.value) == message


def test_boundary_values_are_accepted() -> None:
    """Граничні значення діапазонів допустимі."""
    row = {"title": "A", "author": "B", "year": "1450", "pages": "1", "genre": "x"}
    assert parse_row(row, 2)["year"] == 1450
    assert parse_row({**row, "year": "2100"}, 2)["year"] == 2100


@pytest.mark.parametrize(
    ("header", "message"),
    [
        ("title,author,year,genre\n", "Рядок 1: відсутні стовпці: pages"),
        ("title,author,year,pages,genre,year\n", "Рядок 1: повторені стовпці: year"),
    ],
)
def test_bad_header(make_csv: Callable[[str], Path], header: str, message: str) -> None:
    """Відсутній або повторений стовпець виявляється до читання записів."""
    with pytest.raises(DataError) as info:
        load_records(make_csv(header))
    assert str(info.value) == message


def test_extra_column_and_spaces_in_header(make_csv: Callable[[str], Path]) -> None:
    """Зайвий стовпець ігнорується, пробіли в заголовку відкидаються."""
    path = make_csv(
        "title, author ,year,pages,genre,isbn\nКобзар,Тарас Шевченко,1840,368,poetry,123\n"
    )
    assert load_records(path)[0]["author"] == "Тарас Шевченко"


def test_multiline_quoted_title(make_csv: Callable[[str], Path]) -> None:
    """Перенесення рядка в лапках належить значенню, а не розділяє записи."""
    path = make_csv(HEADER + '"Енеїда\nчастини I–VI",Іван Котляревський,1842,304,poetry\n')
    assert load_records(path)[0]["title"] == "Енеїда\nчастини I–VI"


def test_not_utf8_keeps_decode_error(tmp_path: Path) -> None:
    """Файл у CP1251 дає DataError з UnicodeDecodeError як першопричиною."""
    path = tmp_path / "cp1251.csv"
    path.write_bytes((HEADER + "Кобзар,Тарас Шевченко,1840,368,poetry\n").encode("cp1251"))
    with pytest.raises(DataError) as info:
        load_records(path)
    assert isinstance(info.value.__cause__, UnicodeDecodeError)


def test_missing_file_is_os_error(tmp_path: Path) -> None:
    """Відсутній файл — OSError, яку обробляє CLI, а не DataError."""
    with pytest.raises(FileNotFoundError):
        load_records(tmp_path / "немає.csv")
