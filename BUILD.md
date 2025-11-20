# Инструкция по сборке и запуску

## Быстрый старт

### 1. Проверка Java версии
```bash
java -version
# Должна быть Java 21 или выше
```

### 2. Сборка проекта
```bash
mvn clean package
```

### 3. Получение токена Tinkoff
1. Зарегистрируйтесь на [Tinkoff Invest](https://www.tinkoff.ru/invest/)
2. Перейдите в [настройки API](https://www.tinkoff.ru/invest/settings/)
3. Создайте sandbox токен

### 4. Запуск парсера

**Windows:**
```cmd
set TINKOFF_TOKEN=t.ваш_токен_здесь
set INSTRUMENT_ID=BBG004730N88
run.bat
```

**Linux/Mac:**
```bash
export TINKOFF_TOKEN=t.ваш_токен_здесь
export INSTRUMENT_ID=BBG004730N88
./run.sh
```

### 5. Запуск бенчмарков
```bash
# Windows
benchmark.bat

# Linux/Mac
./benchmark.sh
```

## Ожидаемый результат

```
Starting Tinkoff HFT Parser v1.5...
INSTRUMENT_ID: BBG004730N88
Depth: 20
Streaming started. Collecting data for 30 seconds...

=== Latency Statistics ===
Total updates: 15234
Min latency: 1200 ns
Mean latency: 3450.23 ns
50th percentile: 3100 ns
99th percentile: 7800 ns
99.9th percentile: 9200 ns  ← ЦЕЛЬ: <10000 ns
Max latency: 12500 ns
```

## Устранение проблем

### Ошибка компиляции
```bash
mvn clean install -U
```

### Ошибка подключения к API
- Проверьте токен
- Убедитесь что используете sandbox токен
- Проверьте интернет соединение

### Высокая latency
- Используйте JVM флаги из README.md
- Проверьте CPU frequency scaling
- Отключите Turbo Boost

## Структура проекта после сборки

```
target/
├── HFT-1.0-SNAPSHOT.jar          ← Основной JAR
├── classes/                      ← Скомпилированные классы
└── maven-archiver/
```

## Готово!

Проект полностью настроен и готов к использованию. Все зависимости включены в JAR файл.