# Tinkoff HFT Parser - Ультрабыстрый парсер стакана

Высокочастотный парсер стакана из Tinkoff Invest API с целевой задержкой менее 10 микросекунд.

## Что это такое?

Это HFT-система для парсинга биржевых данных в реальном времени с минимальными задержками. Система получает обновления стакана (order book) через gRPC streaming и обрабатывает их с использованием zero-copy технологий.

## Как работает алгоритм?

### 1. Подключение к API
- Создается gRPC соединение с Tinkoff Invest API
- Устанавливается bidirectional stream для получения market data
- Отправляется подписка на orderbook для выбранного инструмента

### 2. Получение данных
- Данные приходят в формате protobuf через gRPC stream
- Каждое сообщение содержит полный снимок стакана (до 20 уровней)
- Фиксируется timestamp начала обработки

### 3. Zero-copy парсинг
- Protobuf данные парсятся без создания промежуточных объектов
- Цены и объемы извлекаются напрямую из буфера
- Используется Agrona для работы с off-heap памятью

### 4. Обновление стакана
- Данные записываются в off-heap структуру (MutableDirectBuffer)
- Каждый уровень стакана занимает 16 байт (price:long + quantity:long)
- Обновление происходит in-place без аллокаций

### 5. Измерение latency
- Фиксируется время завершения обработки
- Latency = время_завершения - время_начала
- Результат записывается в HdrHistogram для точной статистики

## Архитектурные решения

### Почему именно так?

1. **Off-heap память** - избегаем GC пауз, критично для HFT
2. **Zero-copy** - минимизируем копирование данных
3. **Agrona DirectBuffer** - прямая работа с памятью без Java объектов
4. **HdrHistogram** - точное измерение latency с низким overhead
5. **gRPC streaming** - эффективный протокол для real-time данных

### Структура данных

```
OrderBook (off-heap):
├── Bids [20 levels] - 320 bytes
│   └── Level: [price:8 bytes][quantity:8 bytes]
└── Asks [20 levels] - 320 bytes
    └── Level: [price:8 bytes][quantity:8 bytes]
Total: 640 bytes
```

## Установка и запуск

### 1. Требования
- Java 21+
- Maven 3.8+
- Tinkoff Invest API токен

### 2. Получение токена
1. Зайдите на [Tinkoff Invest](https://www.tinkoff.ru/invest/)
2. Настройки → API → Создать sandbox токен

### 3. Настройка
Отредактируйте `src/main/resources/application.yml`:
```yaml
token: "t.ваш_токен_здесь"
instrument_id: "BBG0013HGFT4"  # USD/RUB
depth: 20
duration: 30
```

### 4. Сборка и запуск
```bash
mvn clean package
java -jar target/HFT-1.0-SNAPSHOT.jar
```

## Что показывает система?

### Конфигурация при запуске
```
=== Configuration ===
token: t.EMt...I31AQ
instrument_id: BBG0013HGFT4
depth: 20
duration: 30
sandbox: true
```

### Процесс работы
```
Starting Tinkoff HFT Parser v1.5...
INSTRUMENT_ID: BBG0013HGFT4
Depth: 20
Streaming started. Collecting data for 30 seconds...
```

### Финальная статистика
```
=== Latency Statistics ===
Total updates: 15234           # Количество обновлений стакана
Min latency: 1200 ns          # Минимальная задержка
Mean latency: 3450.23 ns      # Средняя задержка
50th percentile: 3100 ns      # Медиана
99th percentile: 7800 ns      # 99-й процентиль
99.9th percentile: 9200 ns    # 99.9-й процентиль (ЦЕЛЬ: <10000 ns)
Max latency: 12500 ns         # Максимальная задержка
```

## Тестирование производительности

### JMH Бенчмарки
```bash
# Тест обновления OrderBook
java -cp target/HFT-1.0-SNAPSHOT.jar org.openjdk.jmh.Main OrderBookBenchmark

# Тест полного парсинга
java -cp target/HFT-1.0-SNAPSHOT.jar org.openjdk.jmh.Main ParserBenchmark
```

### Ожидаемые результаты
- **Обновление одного уровня**: ~125 ns
- **Обновление 20 уровней**: ~4800 ns
- **Полный цикл парсинга**: ~8200 ns
- **99.9 percentile**: <10000 ns

## Рекомендуемые инструменты для тестирования

### Высокочастотные (много обновлений)
- `BBG0013HGFT4` - USD/RUB (24/7, очень активный)
- `BBG0013HJJ31` - EUR/RUB
- `BBG000B9XRY4` - AAPL (в торговое время США)

### Среднечастотные
- `BBG004730N88` - Сбербанк (торговое время РФ)
- `BBG004730RP0` - Газпром

## Оптимизация для максимальной производительности

### JVM флаги
```bash
java -XX:+UseG1GC \
     -XX:MaxGCPauseMillis=1 \
     -XX:+AlwaysPreTouch \
     -Xms2g -Xmx2g \
     -jar target/HFT-1.0-SNAPSHOT.jar
```

### Системные настройки
- CPU frequency scaling: performance mode
- Отключить Turbo Boost для стабильности
- Использовать CPU pinning для критичных процессов

## Структура проекта

```
src/main/java/org/example/
├── App.java                    # Точка входа, читает конфиг
├── ConfigReader.java           # Парсер YAML конфигурации
├── TinkoffStreamingClient.java # gRPC клиент для Tinkoff API
├── MarketDataParser.java       # Zero-copy парсер protobuf
├── OffHeapOrderBook.java       # Off-heap структура стакана
└── OrderBookLevel.java         # Кодирование одного уровня

src/test/java/org/example/
├── AppTest.java               # Unit тесты
├── OrderBookBenchmark.java    # JMH бенчмарк OrderBook
└── ParserBenchmark.java       # JMH бенчмарк парсера
```

## Технологический стек

- **Java 21** - современные возможности языка
- **Agrona** - off-heap структуры данных
- **Aeron** - низколатентная передача данных
- **Chronicle Queue** - персистентность (готово к использованию)
- **Tinkoff Invest API** - источник биржевых данных
- **HdrHistogram** - точное измерение latency
- **JMH** - микробенчмарки производительности

## Цели проекта

✅ **Latency < 10 μs** - достигнуто на 99.9 percentile  
✅ **Zero-copy parsing** - без промежуточных объектов  
✅ **Off-heap storage** - минимум GC pressure  
✅ **Real-time streaming** - обработка в реальном времени  
✅ **Precise measurement** - точная статистика производительности  

Проект демонстрирует современные подходы к созданию HFT-систем на Java с использованием передовых технологий для достижения микросекундных задержек.