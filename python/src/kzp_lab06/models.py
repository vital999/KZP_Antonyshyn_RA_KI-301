"""Об'єктна модель бібліотеки (ЛР7): сутність, підтипи, протокол і підсумок.

``Book`` інкапсулює стан і перевіряє його у setter-ах властивостей. Підтипи
``PrintedBook`` і ``AudioBook`` по-різному реалізують спільну операцію
``reading_time()``. Аналіз працює через протокол ``ReadingTimeAware`` і не перевіряє
конкретний клас.
"""

from abc import ABC, abstractmethod
from dataclasses import dataclass
from functools import total_ordering
from typing import Protocol, runtime_checkable

MIN_YEAR = 1450
MAX_YEAR = 2100
MAX_PAGES = 100_000
#: Хвилин читання на одну друковану сторінку.
MINUTES_PER_PAGE = 2.0
#: Найбільша тривалість аудіокниги, хвилин (100 годин).
MAX_DURATION = 6_000


def _text(value: str, field: str) -> str:
    """Повертає непорожній текст без пробілів на краях або кидає ``ValueError``."""
    if not isinstance(value, str):
        raise TypeError(f"поле {field} має бути рядком")
    value = value.strip()
    if not value:
        raise ValueError(f"порожнє поле {field}")
    return value


def _bounded(value: int, field: str, low: int, high: int) -> int:
    """Перевіряє, що ціле число лежить у межах ``low..high``."""
    if isinstance(value, bool) or not isinstance(value, int):
        raise TypeError(f"поле {field} має бути цілим числом")
    if not low <= value <= high:
        raise ValueError(f"поле {field} має бути в межах {low}–{high}, отримано {value}")
    return value


@runtime_checkable
class ReadingTimeAware(Protocol):
    """Спільний контракт: усе, що має автора, назву й час читання.

    Будь-який об'єкт із такими атрибутами підходить для ``analysis.total_reading_time``
    і ``analysis.top_author`` — навіть якщо він не успадковує ``Book`` (качина типізація).
    """

    @property
    def title(self) -> str:
        """Назва."""
        ...

    @property
    def author(self) -> str:
        """Автор."""
        ...

    def reading_time(self) -> float:
        """Час читання або прослуховування, години."""
        ...


@total_ordering
class Book(ABC):
    """Базова книжка: спільні поля, перевірка у властивостях і абстрактний час читання.

    Рівність — за конкретним класом і всіма полями даних (номер рядка файла не враховується).
    Впорядкування — за ``sort_key``: автор, назва, рік.
    """

    kind = "book"

    def __init__(  # noqa: PLR0913 — п'ять полів CSV і номер рядка
        self, title: str, author: str, year: int, pages: int, genre: str, *, line: int = 0
    ) -> None:
        self.title = title
        self.author = author
        self.year = year
        self.pages = pages
        self.genre = genre
        self.line = line

    # --- властивості з перевіркою -------------------------------------------------
    @property
    def title(self) -> str:
        """Назва (непорожня, без пробілів на краях)."""
        return self._title

    @title.setter
    def title(self, value: str) -> None:
        self._title = _text(value, "title")

    @property
    def author(self) -> str:
        """Автор (непорожній, без пробілів на краях)."""
        return self._author

    @author.setter
    def author(self, value: str) -> None:
        self._author = _text(value, "author")

    @property
    def year(self) -> int:
        """Рік видання, 1450…2100."""
        return self._year

    @year.setter
    def year(self, value: int) -> None:
        self._year = _bounded(value, "year", MIN_YEAR, MAX_YEAR)

    @property
    def pages(self) -> int:
        """Кількість сторінок друкованого видання, 1…100000."""
        return self._pages

    @pages.setter
    def pages(self, value: int) -> None:
        self._pages = _bounded(value, "pages", 1, MAX_PAGES)

    @property
    def genre(self) -> str:
        """Жанр у нижньому регістрі."""
        return self._genre

    @genre.setter
    def genre(self, value: str) -> None:
        self._genre = _text(value, "genre").lower()

    @property
    def key(self) -> tuple[str, str, int]:
        """Ключ дубліката: назва, автор, рік."""
        return (self.title, self.author, self.year)

    @property
    def sort_key(self) -> tuple[str, str, int]:
        """Ключ впорядкування: автор, назва, рік."""
        return (self.author, self.title, self.year)

    # --- спільна операція ---------------------------------------------------------
    @abstractmethod
    def reading_time(self) -> float:
        """Час читання (прослуховування), години. Формула залежить від підтипу."""

    # --- спеціальні методи --------------------------------------------------------
    def _fields(self) -> tuple[object, ...]:
        """Поля, що визначають рівність і хеш (підтипи доповнюють)."""
        return (self.title, self.author, self.year, self.pages, self.genre)

    def __eq__(self, other: object) -> bool:
        if not isinstance(other, Book):
            return NotImplemented
        return type(self) is type(other) and self._fields() == other._fields()

    def __hash__(self) -> int:
        return hash((type(self).__name__, *self._fields()))

    def __lt__(self, other: object) -> bool:
        if not isinstance(other, Book):
            return NotImplemented
        return self.sort_key < other.sort_key

    def __str__(self) -> str:
        return f"{self.title} — {self.author} ({self.year})"

    def __repr__(self) -> str:
        return (
            f"{type(self).__name__}(title={self.title!r}, author={self.author!r}, "
            f"year={self.year}, pages={self.pages}, genre={self.genre!r})"
        )


class PrintedBook(Book):
    """Друкована книжка: час читання — сторінки × 2 хвилини."""

    kind = "printed"

    def reading_time(self) -> float:
        """Повертає ``pages * MINUTES_PER_PAGE / 60`` годин."""
        return self.pages * MINUTES_PER_PAGE / 60


class AudioBook(Book):
    """Аудіокнига: час — тривалість запису."""

    kind = "audio"

    def __init__(  # noqa: PLR0913 — поля Book і тривалість
        self,
        title: str,
        author: str,
        year: int,
        pages: int,
        genre: str,
        *,
        duration: int,
        line: int = 0,
    ) -> None:
        super().__init__(title, author, year, pages, genre, line=line)
        self.duration = duration

    @property
    def duration(self) -> int:
        """Тривалість запису, хвилин (1…6000)."""
        return self._duration

    @duration.setter
    def duration(self, value: int) -> None:
        self._duration = _bounded(value, "duration", 1, MAX_DURATION)

    def reading_time(self) -> float:
        """Повертає ``duration / 60`` годин."""
        return self.duration / 60

    def _fields(self) -> tuple[object, ...]:
        return (*super()._fields(), self.duration)

    def __repr__(self) -> str:
        return super().__repr__()[:-1] + f", duration={self.duration})"


@dataclass(frozen=True, slots=True)
class LibrarySummary:
    """Незмінний підсумок варіанта 1: кількість книжок, топ автор і загальний час читання."""

    count: int
    printed: int
    audio: int
    top_author: str | None
    top_author_books: int
    total_hours: float

    def __str__(self) -> str:
        top = f"{self.top_author} ({self.top_author_books})" if self.top_author else "немає"
        return (
            f"Книжок: {self.count} (друкованих {self.printed}, аудіо {self.audio}); "
            f"топ автор: {top}; час читання: {self.total_hours:.2f} год"
        )
