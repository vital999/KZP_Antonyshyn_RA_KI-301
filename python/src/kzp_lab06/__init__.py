"""Звіт за CSV-каталогом бібліотеки (КЗП, ЛР6, варіант 1).

Модулі: ``loader`` читає й перевіряє CSV, ``analysis`` обчислює показники,
``reporting`` форматує й записує звіт, ``cli`` — точка входу,
``streaming`` — потокова обробка великого файла (завдання із зірочкою).
"""

from kzp_lab06.analysis import make_summary
from kzp_lab06.errors import DataError
from kzp_lab06.loader import load_records

__all__ = ["DataError", "load_records", "make_summary"]
__version__ = "1.5.0"
