# Каталог книжок — КЗП, варіант 1

Навчальний проєкт з дисципліни «Кросплатформні засоби програмування»
(НУ «Львівська політехніка», кафедра ЕОМ).
Виконав: Антонишин Роман Андрійович, група КІ-301.

## Призначення

Консольна програма читає каталог книжок із CSV-файла, перевіряє кожен запис,
пропускає хибні рядки з поясненням і обчислює показники:

1. кількість коректних записів;
2. середню кількість сторінок;
3. найдорожчу книгу;
4. сумарну вартість каталогу.

Звіт виводиться в консоль і записується у файл.

## Формат вхідних даних

UTF-8, один запис у рядку, поля розділено `;`:

```
назва;автор;сторінки;ціна[;формат]
Кобзар;Тарас Шевченко;368;245.50
Лісова пісня;Леся Українка;160;75.00;electronic
```

- `сторінки` — ціле додатне число.
- `ціна` — невід'ємне число з крапкою.
- `формат` (необов'язковий, з ЛР3) — `printed`/`electronic` або `друкована`/`електронна`. Якщо поля немає, книжка друкована, тож файли ЛР1–ЛР2 читаються без змін.

## Збирання та запуск

Потрібна Java 21. Maven встановлювати не потрібно — використовується Maven Wrapper.

```
./mvnw clean verify          # Linux / macOS
mvnw.cmd clean verify        # Windows

java -jar target/book-catalog-1.3.0.jar --help
java -jar target/book-catalog-1.3.0.jar --version
java -jar target/book-catalog-1.3.0.jar --input data/input.csv --output report.txt
java -jar target/book-catalog-1.3.0.jar --input data/input-formats.csv --details
java -jar target/book-catalog-1.3.0.jar --input data/library.csv --queries
```

`--details` додає до звіту розділ з форматом, місцем зберігання й часом читання кожної книжки. Звичайний звіт без цього ключа не змінився з ЛР1.

## Приклад

```
=== Звіт по каталогу книжок ===
Коректних записів:           4
Середня кількість сторінок:  280.00
Найдорожча книга:            Кобзар (Тарас Шевченко), 245.50 грн
Сумарна вартість каталогу:   765.25 грн
Пропущено рядків: 5
  Рядок 4: ціна не може бути від'ємною
  Рядок 5: числове поле має помилковий формат
  Рядок 6: порожня назва або автор
  Рядок 7: порожній рядок
  Рядок 8: очікується 4 поля, отримано 3
```

## Структура

```
src/main/java/ua/lpnu/kzp/
  Main.java             аргументи командного рядка, читання/запис файлів
  Book.java             абстрактний sealed базовий тип: спільні поля й інваріанти,
                        фабрика fromCsv, будівник Book.Builder
  PrintedBook.java      підтип «друкована»: 2 хв на сторінку
  ElectronicBook.java   підтип «електронна»: 1.5 хв на сторінку + 6 хв на завантаження
  BookFormat.java       enum форматів: код CSV, підпис, створення підтипу
  DetailsFormatter.java розділ --details: поліморфний час читання, кількість за форматами
  CatalogQueries.java   п'ять запитів Stream API + пошук Optional (ЛР4)
  QueriesFormatter.java розділ --queries
  PagePrice.java        record «сторінки — ціна» для накопичення сум
  CatalogSummary.java   record з підсумковими показниками для звіту
  CatalogProcessor.java перетворює рядки на Book, збирає помилки, рахує підсумок
  ReportFormatter.java  текст звіту (Locale.ROOT, %n)
  BuildInfo.java        версія + номер збірки CI
src/test/java/ua/lpnu/kzp/   тести JUnit 5 (ЛР1 + ЛР2)
src/test/resources/          еталонний звіт v1.0.0 для перевірки сумісності
data/input.csv               приклад даних (коректні й хибні рядки)
ai/                          ролі агентів ШІ
.github/workflows/ci.yml     GitHub Actions: verify на Ubuntu, Windows, macOS
```

## Клас `Book` і правила валідації (ЛР2)

| Поле | Тип | Правило |
|---|---|---|
| `title` | `String` | не `null`, не порожній (пробіли по краях обрізаються) |
| `author` | `String` | не `null`, не порожній |
| `pages` | `int` | `> 0` |
| `price` | `double` | `>= 0`, скінченне число |

- Усі поля `private final`, сеттерів немає — об'єкт незмінний.
- Конструктор перевіряє інваріанти. `Book.fromCsv(line)` перевіряє лише структуру рядка й числовий формат, а предметні правила делегує конструктору, тож вони не дублюються.
- `Book.builder()...build()` теж викликає конструктор, тобто не обходить перевірок.

### Відмінності від ЛР1

- **ЛР1:** рядок розбирався масивом `String[]`, показники зберігалися в окремих змінних `CatalogProcessor`.
- **ЛР2:** кожен коректний рядок стає об'єктом `Book`, підсумок описує record `CatalogSummary`, суми накопичуються через record `PagePrice`.
- Формат CSV, показники й текст звіту не змінилися. Це перевіряє `CompatibilityTest`, який порівнює звіт з еталоном версії v1.0.0.

## Ієрархія книжок (ЛР3)

```
          Book (abstract sealed)
         /                      \
  PrintedBook (final)     ElectronicBook (final)
```

| Елемент | Що робить |
|---|---|
| `Book` | спільні поля `title`, `author`, `pages`, `price`, їхні інваріанти, `equals`/`hashCode`, абстрактні `format()` і `readingHours()` |
| `PrintedBook` | `readingHours()` = сторінки × 2 хв |
| `ElectronicBook` | `readingHours()` = 6 хв + сторінки × 1.5 хв |
| `BookFormat` | enum `PRINTED`/`ELECTRONIC`; `create(...)` створює потрібний підтип, тож `fromCsv` обходиться без `if` за типом |

- **Рівність:** однаковий клас і однакові чотири поля. Друкована й електронна книжки з однаковими даними не рівні.
- **Спадкування замість композиції:** друкована та електронна книжки *є різновидами* книжки й мають спільний стан та інваріанти.
- **Запечатаність:** `sealed ... permits` фіксує набір підтипів. `switch` у `DetailsFormatter.storageNote` перевіряється компілятором на вичерпність.

## Запити Stream API (ЛР4)

| № | Метод `CatalogQueries` | Конвеєр | Результат |
|---|---|---|---|
| 1 | `withAtLeastPages(300)` | `filter(pages >= n)` → `toList()` | `List<Book>` |
| 2 | `displayNames()` | `map(displayName)` → `distinct` → `sorted` → `toList()` | `List<String>` |
| 3 | `countByFormat()` | `groupingBy(format, EnumMap, counting())` | `Map<BookFormat, Long>` |
| 4 | `pageStatistics()` | `summarizingInt(pages)` | `IntSummaryStatistics` |
| 5 | `topByPages(5)` | `sorted(сторінки↓, назва, автор)` → `limit(5)` | `List<Book>` |
| — | `findByTitle(title)` | `filter(назва)` → `findFirst()` | `Optional<Book>` |

Порівняно з таблицею варіантів поля уточнено під наявну модель (рік і жанр у CSV відсутні, а формат файла змінювати не можна):
- фільтр «від 2020 року» → «від 300 сторінок»;
- групування «за жанром» → «за форматом».

Додатково (завдання із зірочкою) є дворівневе групування `countByFormatAndAuthor()`.

## Сховище та CSV-експорт (ЛР5)

```
java -jar target/book-catalog-1.4.0.jar --records data/records.csv [--export out.csv] [--json out.json]
java -jar target/book-catalog-1.4.0.jar --benchmark 20000
```

- `Repository<T>` (`ua.lpnu.kzp.storage`) — типобезпечне сховище: `add`, `addAll`, `all()` (незмінний знімок), `find(Predicate<? super T>)`. `CatalogProcessor` зберігає книжки в `Repository<Book>`.
- `@CsvColumn("назва")` (RUNTIME, FIELD) описує стовпець. `AnnotatedFields` знаходить анотовані поля рефлексією (з суперкласами), сортує їх за Java-іменем поля і кешує.
- `CsvExporter<T>` і `JsonExporter<T>` реалізують `Exporter<T>` і не знають жодного предметного класу. Запис: `Path` + `Files.writeString(..., UTF_8, TRUNCATE_EXISTING)`, роздільник записів `CRLF` (RFC 4180) — файл однаковий на всіх ОС.
- `CsvParser` — автомат над усім текстом: коми й перенесення всередині лапок, `""`, `\r\n`/`\n`/`\r`, BOM. `CsvImporter` перевіряє заголовок і кількість полів, а предметний розбір виконує `BookRecord.fromCsv`.
- Помилки — `DataStorageException` (checked) з первинною причиною в `getCause()`.

Запис варіанта 1 — `BookRecord(title, author, year, pages, genre)`; заголовок CSV — `автор,жанр,сторінки,назва,рік`; ключ відновлення — назва + автор. Дані: `data/records.csv` (8 записів, зокрема з комою й лапками та багаторядковий), `data/records-broken.csv` (хибне число), `data/records-empty.csv` (лише заголовок).

## Python-етап (ЛР6)

Тека [`python/`](python/) містить окремий пакет `kzp-lab06`. Він читає CSV бібліотеки (`title,author,year,pages,genre`) і будує звіт: відбір `year >= 2020`, кількість за жанром, множину авторів, сумарні сторінки й найдовшу книгу. Інструкції — у [`python/README.md`](python/README.md); CI — workflow `Python`.

```bash
cd python
python -m venv .venv && . .venv/bin/activate && pip install -e ".[dev]"
python -m kzp_lab06.cli data/input.csv reports/summary.txt
```

### Об'єктна модель (ЛР7)

`Book` → `PrintedBook` / `AudioBook` зі спільною операцією `reading_time()`, протокол `ReadingTimeAware`, незмінний `LibrarySummary` (`@dataclass(frozen=True)`). Звіт ЛР6 не змінився; розділ ЛР7 додає прапорець `--details`.
