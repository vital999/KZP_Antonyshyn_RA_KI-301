# kzp-lab06 — звіт за CSV-каталогом бібліотеки (КЗП, ЛР6, варіант 1)

Python-застосунок читає CSV із книжками, перетворює рядки на типізовані записи, будує звіт (відбір, словник, множина) і записує його у файл.

## Встановлення

```bash
python -m venv .venv
# Windows: .venv\Scripts\activate    macOS/Ubuntu: source .venv/bin/activate
python -m pip install -e ".[dev]"
```

Потрібен Python 3.11 або новіший.

## Запуск

```bash
python -m kzp_lab06.cli data/input.csv reports/summary.txt
kzp-lab06 data/input.csv reports/summary.txt --min-year 2020   # після встановлення пакета
kzp-lab06 data/input.csv reports/summary.txt --stream          # потокова обробка
python -m kzp_lab06.streaming 200000                           # порівняння пам'яті
```

Коди завершення:

| Код | Значення |
|---|---|
| 0 | успіх |
| 1 | помилка даних (`DataError`) |
| 2 | хибні аргументи |
| 3 | помилка файла (немає вхідного файла, вхід і вихід збігаються) |

## Формат CSV

UTF-8, роздільник — кома, перший рядок — заголовок:

```
title,author,year,pages,genre
"Intermezzo, ""Fata morgana"" та інші",Михайло Коцюбинський,1910,224,story
```

| Поле | Тип | Правило |
|---|---|---|
| `title`, `author` | `str` | не порожні, пробіли на краях відкидаються |
| `year` | `int` | 1450…2100 |
| `pages` | `int` | 1…100000 |
| `genre` | `str` | нижній регістр |

Додаткові правила:
- зайві стовпці ігноруються;
- відсутній або повторений стовпець — помилка;
- файл лише з заголовком — порожній набір;
- файл без заголовка — помилка.

## Модулі

```
src/kzp_lab06/
├── __init__.py   # мінімальний публічний API
├── errors.py     # DataError
├── loader.py     # DictReader, перевірка заголовка, перетворення типів
├── analysis.py   # відбір year >= 2020, кількість за жанром, автори, підсумок, summarize(*args, **kwargs)
├── reporting.py  # детермінований текст і запис через with
├── cli.py        # argparse, коди завершення, межа помилок
└── streaming.py  # генератор + itertools.islice, tracemalloc (завдання із зірочкою)
```

## Перевірки

```bash
python -m pytest
ruff check .
ruff format --check .
python -m build --wheel
```
