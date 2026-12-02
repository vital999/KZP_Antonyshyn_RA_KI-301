"""Звіт за CSV-каталогом бібліотеки (КЗП, ЛР6–ЛР7, варіант 1).

Модулі: ``loader`` читає й перевіряє CSV, ``analysis`` обчислює показники,
``models`` — об'єктна модель (ЛР7), ``reporting`` форматує й записує звіт,
``cli`` — точка входу,
``streaming`` — потокова обробка великого файла (завдання із зірочкою).
"""

from kzp_lab06.analysis import make_summary
from kzp_lab06.errors import DataError
from kzp_lab06.loader import load_records
from kzp_lab06.models import AudioBook, Book, LibrarySummary, PrintedBook, ReadingTimeAware

__all__ = [
    "AudioBook",
    "Book",
    "DataError",
    "LibrarySummary",
    "PrintedBook",
    "ReadingTimeAware",
    "load_records",
    "make_summary",
]
__version__ = "1.6.0"
