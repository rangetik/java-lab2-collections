# Лабораторна робота 2 - Gradle та Java Collections Framework

**Студент:** Жила Іван Дмитрович, група ІМ-42, номер у списку групи - 12.

## Опис проєкту
Аналізатор логів веб-сервера у форматі Common Log Format.
Клас `ua.kpi.comsys.collections.LogAnalyzer`:
- `getUniqueIps(List<String>)` - множина унікальних IP-адрес;
- `getTopIps(List<String>, int topN)` - topN найчастіших IP за спаданням частоти; при однаковій частоті - за алфавітом.

Рядки, що не відповідають формату CLF (зокрема з некоректною IPv4-адресою), ігноруються.
Використано лише стандартні колекції `java.util` (`HashSet`, `HashMap`, `ArrayList`).

## Розрахунок варіанта
V = N mod 3, де N = 12 (порядковий номер у списку групи).
V = 12 mod 3 = **0** -> «Аналізатор логів серверів».

## Збірка
- Gradle (Kotlin DSL) через Gradle Wrapper
- Версії залежностей - у `gradle/libs.versions.toml` (Version Catalog)
- JUnit 5, звіт покриття - JaCoCo

## Вимоги
- JDK 25

## Запуск тестів
Windows:
```
.\gradlew test
```
Linux / macOS:
```
./gradlew test
```
Повна збірка: `./gradlew build`

Звіти:
- тести - `build/reports/tests/test/index.html`
- покриття - `build/reports/jacoco/test/html/index.html`