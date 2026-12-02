"""Форматування підсумку в текст і безпечний запис звіту у файл."""

import os
import tempfile
from collections.abc import Sequence
from pathlib import Path
from types import TracebackType
from typing import IO, Any

from kzp_lab06.models import LibrarySummary, ReadingTimeAware


def format_report(summary: dict[str, Any], source: str = "") -> str:
    """Форматує підсумок у детермінований текстовий звіт (формат ЛР6 без змін)."""
    lines = ["=== Бібліотека: звіт (КЗП, ЛР6, варіант 1) ==="]
    if source:
        lines.append(f"Джерело: {source}")
    lines.append(f"Кількість книжок: {summary['count']}")
    lines.append(f"Сумарно сторінок: {summary['total_pages']}")
    longest = summary["longest"]
    lines.append(
        "Найдовша книга: "
        + (f"{longest.title} — {longest.author} ({longest.pages} с.)" if longest else "немає")
    )
    recent = summary["recent"]
    lines.append(f"Видані від {summary['min_year']} року: {len(recent)}")
    lines.extend(f"  {book.year}  {book.title} — {book.author}" for book in recent)
    lines.append("Кількість за жанром:")
    by_genre = summary["by_genre"]
    lines.extend(f"  {genre}: {count}" for genre, count in by_genre.items())
    if not by_genre:
        lines.append("  немає")
    authors = summary["authors"]
    lines.append(f"Автори ({len(authors)}): {', '.join(authors) if authors else 'немає'}")
    duplicates = summary["duplicates"]
    lines.append(
        "Дублікати: "
        + ("; ".join(f"{t} — {a} ({y})" for t, a, y in duplicates) if duplicates else "немає")
    )
    return "\n".join(lines) + "\n"


def format_details(records: Sequence[ReadingTimeAware], summary: LibrarySummary) -> str:
    """Розділ ЛР7 (``--details``): час читання кожної книжки та підсумок.

    Рядки впорядковано за часом (спадання), потім за назвою; ``reading_time()``
    викликається поліморфно, тип об'єкта не перевіряється.
    """
    lines = ["--- Час читання (ЛР7) ---"]
    ordered = sorted(records, key=lambda item: (-item.reading_time(), item.title))
    lines.extend(
        f"  {item.reading_time():6.2f} год  {item.title} — {item.author}" for item in ordered
    )
    if not ordered:
        lines.append("  немає")
    lines.append(f"Підсумок: {summary}")
    return "\n".join(lines) + "\n"


class ReportWriter:
    """Контекстний менеджер безпечного запису звіту (завдання із зірочкою).

    Текст пишеться у тимчасовий файл у тій самій теці. Якщо блок ``with`` завершився
    успішно, тимчасовий файл атомарно замінює цільовий (``os.replace``); якщо виник
    виняток — файл закривається й видаляється, а попередній звіт лишається без змін.
    Виняток не поглинається.
    """

    def __init__(self, path: Path) -> None:
        self.path = path
        self._file: IO[str] | None = None
        self._temp: Path | None = None

    @property
    def closed(self) -> bool:
        """``True``, якщо тимчасовий файл не відкритий."""
        return self._file is None or self._file.closed

    def __enter__(self) -> IO[str]:
        self.path.parent.mkdir(parents=True, exist_ok=True)
        descriptor, name = tempfile.mkstemp(
            prefix=f".{self.path.name}.", suffix=".tmp", dir=self.path.parent
        )
        self._temp = Path(name)
        self._file = os.fdopen(descriptor, "w", encoding="utf-8", newline="\n")
        return self._file

    def __exit__(
        self,
        exc_type: type[BaseException] | None,
        exc: BaseException | None,
        traceback: TracebackType | None,
    ) -> None:
        assert self._file is not None and self._temp is not None
        self._file.close()
        if exc_type is None:
            os.replace(self._temp, self.path)
        else:
            self._temp.unlink(missing_ok=True)


def write_report(path: Path, text: str) -> None:
    """Записує звіт у UTF-8 з ``\\n`` через ``ReportWriter`` (атомарна заміна файла)."""
    with ReportWriter(path) as target:
        target.write(text)
