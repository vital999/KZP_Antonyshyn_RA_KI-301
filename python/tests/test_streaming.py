"""Тести потокової обробки (завдання із зірочкою)."""

import types
from pathlib import Path

from conftest import DATA
from kzp_lab06.analysis import make_summary
from kzp_lab06.loader import iter_records, load_records
from kzp_lab06.streaming import compare, generate_csv, stream_summary


def test_iter_records_is_lazy() -> None:
    """iter_records — генератор: рядки читаються лише під час ітерації."""
    with (DATA / "input.csv").open(encoding="utf-8", newline="") as source:
        records = iter_records(source)
        assert isinstance(records, types.GeneratorType)
        assert next(records)["title"] == "Кобзар"


def test_stream_equals_basic_on_sample() -> None:
    """Потоковий підсумок дорівнює базовому."""
    path = DATA / "input.csv"
    assert stream_summary(path) == make_summary(load_records(path))


def test_limit_uses_islice() -> None:
    """limit обмежує кількість прочитаних записів."""
    assert stream_summary(DATA / "input.csv", limit=3)["count"] == 3


def test_large_file_same_result_and_less_memory(tmp_path: Path) -> None:
    """На 20 000 записів результат однаковий, а пік пам'яті потоку менший."""
    big = tmp_path / "big.csv"
    generate_csv(big, 20_000)
    result = compare(big)
    assert result["same"]
    assert result["stream_peak"] < result["basic_peak"]
    assert result["lean_peak"] < result["stream_peak"]
