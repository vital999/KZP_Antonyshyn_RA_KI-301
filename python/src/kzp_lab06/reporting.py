"""Форматування підсумку в текст і запис звіту у файл."""

from pathlib import Path
from typing import Any


def format_report(summary: dict[str, Any], source: str = "") -> str:
    """Форматує підсумок у детермінований текстовий звіт.

    Порядок рядків фіксований, словники й множини виводяться відсортованими,
    тому той самий набір даних завжди дає той самий текст незалежно від ОС.
    """
    lines = ["=== Бібліотека: звіт (КЗП, ЛР6, варіант 1) ==="]
    if source:
        lines.append(f"Джерело: {source}")
    lines.append(f"Кількість книжок: {summary['count']}")
    lines.append(f"Сумарно сторінок: {summary['total_pages']}")
    longest = summary["longest"]
    lines.append(
        "Найдовша книга: "
        + (
            f"{longest['title']} — {longest['author']} ({longest['pages']} с.)"
            if longest
            else "немає"
        )
    )
    recent = summary["recent"]
    lines.append(f"Видані від {summary['min_year']} року: {len(recent)}")
    lines.extend(f"  {book['year']}  {book['title']} — {book['author']}" for book in recent)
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


def write_report(path: Path, text: str) -> None:
    """Записує звіт у файл UTF-8 з ``\\n`` як роздільником рядків, створюючи теки за потреби."""
    path.parent.mkdir(parents=True, exist_ok=True)
    # with гарантує закриття файла навіть у разі помилки запису.
    with path.open("w", encoding="utf-8", newline="\n") as target:
        target.write(text)
