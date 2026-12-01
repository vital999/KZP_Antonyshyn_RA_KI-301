"""Спільні фікстури тестів."""

from collections.abc import Callable
from pathlib import Path

import pytest

HEADER = "title,author,year,pages,genre\n"
DATA = Path(__file__).resolve().parent.parent / "data"


@pytest.fixture
def make_csv(tmp_path: Path) -> Callable[[str], Path]:
    """Повертає функцію, що записує текст CSV у тимчасовий файл UTF-8."""

    def write(text: str, name: str = "input.csv") -> Path:
        path = tmp_path / name
        path.write_text(text, encoding="utf-8", newline="")
        return path

    return write
