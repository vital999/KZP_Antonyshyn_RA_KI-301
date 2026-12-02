"""Тести звіту, запису файла та CLI."""

from collections.abc import Callable
from pathlib import Path

import pytest

from conftest import DATA, HEADER
from kzp_lab06.analysis import make_summary
from kzp_lab06.cli import EXIT_DATA_ERROR, EXIT_FILE_ERROR, EXIT_OK, run
from kzp_lab06.loader import load_records
from kzp_lab06.reporting import ReportWriter, format_report, write_report

EXPECTED_EMPTY = """=== Бібліотека: звіт (КЗП, ЛР6, варіант 1) ===
Кількість книжок: 0
Сумарно сторінок: 0
Найдовша книга: немає
Видані від 2020 року: 0
Кількість за жанром:
  немає
Автори (0): немає
Дублікати: немає
"""


def test_report_of_empty_input() -> None:
    """Звіт для порожнього набору — стабільний текст із нулями."""
    assert format_report(make_summary([])) == EXPECTED_EMPTY


def test_report_is_independent_of_input_order(make_csv: Callable[[str], Path]) -> None:
    """Переставлені рядки дають той самий розділ жанрів і авторів."""
    rows = DATA.joinpath("input.csv").read_text(encoding="utf-8").splitlines()
    shuffled = make_csv("\n".join([rows[0], *reversed(rows[1:])]) + "\n", "shuffled.csv")
    original = format_report(make_summary(load_records(DATA / "input.csv")))
    reordered = format_report(make_summary(load_records(shuffled)))
    section = original.index("Кількість за жанром")
    assert original[section:] == reordered[section:]


def test_sample_report_values() -> None:
    """Ключові рядки звіту для зразкових даних."""
    text = format_report(make_summary(load_records(DATA / "input.csv")), "input.csv")
    assert "Джерело: input.csv\n" in text
    assert "Кількість книжок: 12\n" in text
    assert "Сумарно сторінок: 3616\n" in text
    assert "Найдовша книга: Сад Гетсиманський — Іван Багряний (512 с.)\n" in text
    assert "  novel: 7\n" in text
    assert "Видані від 2020 року: 2\n" in text


def test_write_report_utf8_and_creates_folders(tmp_path: Path) -> None:
    """Звіт записується в UTF-8 з \\n, батьківські теки створюються."""
    output = tmp_path / "звіти" / "summary.txt"
    write_report(output, "Готово\nДругий рядок\n")
    assert output.read_bytes() == "Готово\nДругий рядок\n".encode()


def test_cli_success(tmp_path: Path, capsys: pytest.CaptureFixture[str]) -> None:
    """Успішний запуск: код 0, звіт у файлі збігається з виводом."""
    output = tmp_path / "summary.txt"
    assert run([str(DATA / "input.csv"), str(output)]) == EXIT_OK
    printed = capsys.readouterr().out
    assert printed.startswith(output.read_text(encoding="utf-8"))


def test_cli_stream_gives_same_report(tmp_path: Path) -> None:
    """Режим --stream дає той самий файл звіту."""
    basic, streamed = tmp_path / "a.txt", tmp_path / "b.txt"
    assert run([str(DATA / "input.csv"), str(basic)]) == EXIT_OK
    assert run([str(DATA / "input.csv"), str(streamed), "--stream"]) == EXIT_OK
    assert basic.read_bytes() == streamed.read_bytes()


def test_cli_data_error(tmp_path: Path, capsys: pytest.CaptureFixture[str]) -> None:
    """Пошкоджений CSV: код 1, повідомлення в stderr, файл звіту не створено."""
    output = tmp_path / "summary.txt"
    assert run([str(DATA / "broken.csv"), str(output)]) == EXIT_DATA_ERROR
    assert "Помилка даних: Рядок 3: поле year" in capsys.readouterr().err
    assert not output.exists()


def test_cli_file_errors(make_csv: Callable[[str], Path], tmp_path: Path) -> None:
    """Відсутній вхід і збіг вхідного з вихідним файлом — код 3."""
    assert run([str(tmp_path / "немає.csv"), str(tmp_path / "out.txt")]) == EXIT_FILE_ERROR
    same = make_csv(HEADER)
    assert run([str(same), str(same)]) == EXIT_FILE_ERROR
    assert same.read_text(encoding="utf-8") == HEADER


def test_cli_bad_arguments() -> None:
    """Хибні аргументи — код 2 від argparse."""
    with pytest.raises(SystemExit) as info:
        run(["тільки-один-аргумент"])
    assert info.value.code == 2


def test_report_equals_lab06_reference(tmp_path: Path) -> None:
    """Об'єктна модель дає звіт, побайтово рівний збереженому звіту ЛР6."""
    output = tmp_path / "summary.txt"
    assert run([str(DATA / "input.csv"), str(output)]) == EXIT_OK
    reference = Path(__file__).parent / "data" / "expected-report-lab06.txt"
    assert output.read_bytes() == reference.read_bytes()


def test_cli_details_section(tmp_path: Path) -> None:
    """--details додає розділ ЛР7 після незмінного звіту."""
    output = tmp_path / "details.txt"
    assert run([str(DATA / "library.csv"), str(output), "--details"]) == EXIT_OK
    text = output.read_text(encoding="utf-8")
    assert text.index("Дублікати:") < text.index("--- Час читання (ЛР7) ---")
    assert "  17.07 год  Сад Гетсиманський — Іван Багряний\n" in text
    assert text.endswith(
        "Підсумок: Книжок: 10 (друкованих 6, аудіо 4); топ автор: Іван Багряний (2); "
        "час читання: 73.03 год\n"
    )


def test_report_writer_cleans_up_on_exception(tmp_path: Path) -> None:
    """Під час винятку файл закривається, тимчасовий файл видаляється, старий звіт цілий."""
    output = tmp_path / "summary.txt"
    output.write_text("старий звіт\n", encoding="utf-8")
    writer = ReportWriter(output)
    with pytest.raises(RuntimeError, match="збій"), writer as target:
        target.write("новий, неповний")
        raise RuntimeError("збій")
    assert writer.closed
    assert output.read_text(encoding="utf-8") == "старий звіт\n"
    assert [path.name for path in tmp_path.iterdir()] == ["summary.txt"]


def test_report_writer_replaces_on_success(tmp_path: Path) -> None:
    """Успішний блок атомарно замінює файл."""
    output = tmp_path / "summary.txt"
    output.write_text("старий звіт\n", encoding="utf-8")
    with ReportWriter(output) as target:
        target.write("новий звіт\n")
    assert output.read_text(encoding="utf-8") == "новий звіт\n"
    assert len(list(tmp_path.iterdir())) == 1
