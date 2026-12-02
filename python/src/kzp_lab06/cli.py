"""Командний рядок: ``python -m kzp_lab06.cli вхід.csv звіт.txt``.

Коди завершення: 0 — успіх; 1 — помилка даних (``DataError``); 2 — хибні
аргументи (argparse); 3 — помилка файлової системи (``OSError``).
"""

import argparse
import sys
from pathlib import Path

from kzp_lab06.analysis import RECENT_FROM_YEAR, library_summary, make_summary
from kzp_lab06.errors import DataError
from kzp_lab06.loader import load_records
from kzp_lab06.reporting import format_details, format_report, write_report

EXIT_OK = 0
EXIT_DATA_ERROR = 1
EXIT_FILE_ERROR = 3


def build_parser() -> argparse.ArgumentParser:
    """Створює розбирач аргументів CLI."""
    parser = argparse.ArgumentParser(
        prog="kzp-lab06", description="Звіт за CSV-каталогом бібліотеки (варіант 1)."
    )
    parser.add_argument("input", type=Path, help="вхідний CSV (UTF-8)")
    parser.add_argument("output", type=Path, help="файл звіту")
    parser.add_argument(
        "--min-year", type=int, default=RECENT_FROM_YEAR, help="поріг відбору (типово 2020)"
    )
    parser.add_argument(
        "--stream", action="store_true", help="потокова обробка без завантаження всіх записів"
    )
    parser.add_argument(
        "--details", action="store_true", help="додати розділ ЛР7: час читання й підсумок"
    )
    return parser


def run(argv: list[str] | None = None) -> int:
    """Виконує CLI й повертає код завершення (не викликає ``sys.exit``)."""
    args = build_parser().parse_args(argv)
    if args.input.resolve() == args.output.resolve():
        print("Помилка: вхідний і вихідний файли збігаються", file=sys.stderr)
        return EXIT_FILE_ERROR
    try:
        if args.stream and not args.details:
            from kzp_lab06.streaming import stream_summary  # noqa: PLC0415

            summary = stream_summary(args.input, args.min_year)
            text = format_report(summary, args.input.name)
        else:
            records = load_records(args.input)
            text = format_report(make_summary(records, args.min_year), args.input.name)
            if args.details:
                text += format_details(records, library_summary(records))
        write_report(args.output, text)
    except DataError as error:
        print(f"Помилка даних: {error}", file=sys.stderr)
        return EXIT_DATA_ERROR
    except OSError as error:
        print(f"Помилка файла: {error}", file=sys.stderr)
        return EXIT_FILE_ERROR
    print(text, end="")
    print(f"Звіт записано у файл {args.output}")
    return EXIT_OK


def main() -> None:
    """Точка входу консольної команди ``kzp-lab06``."""
    # Консоль Windows може мати інше кодування: українські повідомлення виводяться в UTF-8.
    for stream in (sys.stdout, sys.stderr):
        if hasattr(stream, "reconfigure"):
            stream.reconfigure(encoding="utf-8")
    sys.exit(run())


if __name__ == "__main__":
    main()
