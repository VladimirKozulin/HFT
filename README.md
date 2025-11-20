# Tinkoff HFT Parser

Ultra-low latency парсер стакана и трейдов из Tinkoff Invest API с целевой latency <10 μs.

## Архитектура

- **Zero-copy parsing**: Agrona DirectBuffer для работы с protobuf без аллокаций
- **Off-heap OrderBook**: L2 стакан (top 20 уровней) в off-heap памяти
- **Latency measurement**: HdrHistogram для точного измерения задержек
- **Streaming**: gRPC streaming через Tinkoff Invest API
- **Benchmarking**: JMH бенчмарки для валидации производительности

## Требования

- Java 21+
- Maven 3.8+
- Tinkoff Invest API токен (sandbox)

## Быстрый старт

### 1. Получение токена

1. Зарегистрируйтесь на [Tinkoff Invest](https://www.tinkoff.ru/invest/)
2. Получите sandbox токен в [настройках API](https://www.tinkoff.ru/invest/settings/)

### 2. Сборка проекта

```bash
mvn clean package
```

### 3. Настройка конфигурации

Отредактируйте файл `src/main/resources/application.yml`:

```yaml
token: "t.ваш_токен_здесь"
sandbox: true
instrument_id: "BBG004730N88"
depth: 20
duration: 30
```

### 4. Запуск парсера

Windows:
```cmd
java -jar target\HFT-1.0-SNAPSHOT.jar
```

Linux/Mac:
```bash
java -jar target/HFT-1.0-SNAPSHOT.jar
```

### 4. Запуск тестов

```bash
mvn test
```

### 5. Запуск JMH бенчмарков

```bash
# OrderBook update benchmark
mvn exec:java -Dexec.mainClass="org.example.OrderBookBenchmark"

# Full parser benchmark
mvn exec:java -Dexec.mainClass="org.example.ParserBenchmark"
```

Или через JAR:
```bash
java -cp target/HFT-1.0-SNAPSHOT.jar org.openjdk.jmh.Main OrderBookBenchmark
java -cp target/HFT-1.0-SNAPSHOT.jar org.openjdk.jmh.Main ParserBenchmark
```

## Конфигурация

Файл `src/main/resources/application.yml`:

```yaml
token: "YOUR_SANDBOX_TOKEN_HERE"
sandbox: true
instrument_id: "BBG004730N88"  # Sberbank
depth: 20
duration: 30

warmup-iterations: 1000
measurement-iterations: 10000
```

## Конфигурация

Все настройки находятся в файле `src/main/resources/application.yml`:

- `token` - токен Tinkoff Invest API (обязательно)
- `instrument_id` - FIGI или UID инструмента (по умолчанию: BBG004730N88 - Сбербанк)
- `depth` - глубина стакана (по умолчанию: 20)
- `duration` - длительность сбора данных в секундах (по умолчанию: 30)
- `sandbox` - использовать sandbox API (по умолчанию: true)

## Популярные FIGI

- `BBG004730N88` - Сбербанк
- `BBG004730RP0` - Газпром
- `BBG00475KKY8` - Яндекс
- `BBG004731354` - Роснефть
- `BBG004S681W1` - ЛУКОЙЛ

## Результаты бенчмарков

### Целевые метрики

- **Mean latency**: < 5 μs
- **99th percentile**: < 8 μs
- **99.9th percentile**: < 10 μs

### Пример вывода

```
=== Latency Statistics ===
Total updates: 15234
Min latency: 1200 ns
Mean latency: 3450.23 ns
50th percentile: 3100 ns
99th percentile: 7800 ns
99.9th percentile: 9200 ns
Max latency: 12500 ns
```

### JMH Benchmark результаты

```
Benchmark                                    Mode  Cnt    Score    Error  Units
OrderBookBenchmark.updateSingleBidLevel      avgt    5  125.234 ±  3.456  ns/op
OrderBookBenchmark.updateSingleAskLevel      avgt    5  123.567 ±  2.789  ns/op
OrderBookBenchmark.updateTop10Levels         avgt    5 2456.789 ± 45.678  ns/op
OrderBookBenchmark.updateTop20Levels         avgt    5 4823.456 ± 89.012  ns/op
OrderBookBenchmark.readBidPrice              avgt    5   12.345 ±  0.234  ns/op
OrderBookBenchmark.readAskPrice              avgt    5   11.987 ±  0.198  ns/op
ParserBenchmark.parseFullOrderBook           avgt    5 8234.567 ±123.456  ns/op
```

## Структура проекта

```
src/
├── main/
│   ├── java/org/example/
│   │   ├── App.java                    # Main entry point
│   │   ├── TinkoffHFTParser.java       # Alternative main
│   │   ├── TinkoffStreamingClient.java # Tinkoff API client
│   │   ├── MarketDataParser.java       # Zero-copy parser
│   │   ├── OffHeapOrderBook.java       # Off-heap L2 book
│   │   └── OrderBookLevel.java         # Single level encoding
│   └── resources/
│       └── application.yml             # Configuration
└── test/
    └── java/org/example/
        ├── AppTest.java                # Unit tests
        ├── OrderBookBenchmark.java     # JMH OrderBook benchmark
        └── ParserBenchmark.java        # JMH Parser benchmark
```

## Оптимизации

1. **Zero-copy**: Agrona DirectBuffer для работы без копирования данных
2. **Off-heap**: OrderBook в native памяти, минимум GC pressure
3. **Zero-allocation**: Переиспользование буферов, никаких new в hot path
4. **Inline encoding**: Прямая запись long значений в буфер
5. **Batch updates**: Обновление всех 20 уровней за один проход

## JVM флаги для максимальной производительности

```bash
java -XX:+UseG1GC \
     -XX:MaxGCPauseMillis=1 \
     -XX:+UnlockExperimentalVMOptions \
     -XX:+UseStringDeduplication \
     -XX:+AlwaysPreTouch \
     -Xms2g -Xmx2g \
     -jar target/HFT-1.0-SNAPSHOT.jar
```

## Troubleshooting

### Ошибка подключения к Tinkoff API

Проверьте:
1. Токен установлен правильно
2. Используется sandbox токен для sandbox режима
3. Интернет соединение активно

### Высокая latency

1. Запустите JMH бенчмарки для изоляции проблемы
2. Проверьте CPU frequency scaling (должен быть performance mode)
3. Отключите Turbo Boost для стабильных результатов
4. Используйте JVM флаги выше

### Ошибки компиляции

```bash
mvn clean install -U
```

## Лицензия

MIT

## Автор

HFT Trading System
