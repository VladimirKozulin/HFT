# Примеры использования Tinkoff HFT Parser

## Базовое использование

### 1. Запуск с дефолтными настройками (Сбербанк, 30 секунд)

Windows:
```cmd
set TINKOFF_TOKEN=t.xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx
run.bat
```

Linux/Mac:
```bash
export TINKOFF_TOKEN=t.xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx
./run.sh
```

### 2. Запуск для конкретного инструмента

Яндекс на 60 секунд:
```cmd
set TINKOFF_TOKEN=t.xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx
set INSTRUMENT_ID=BBG00475KKY8
set DURATION=60
run.bat
```

### 3. Запуск с глубиной стакана 10 уровней

```cmd
set TINKOFF_TOKEN=t.xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx
set DEPTH=10
run.bat
```

## Запуск бенчмарков

### OrderBook Benchmark

Измеряет скорость обновления off-heap структуры:

```bash
mvn clean package
java -jar target/HFT-1.0-SNAPSHOT.jar org.openjdk.jmh.Main OrderBookBenchmark
```

Ожидаемый результат:
```
Benchmark                                    Mode  Cnt    Score    Error  Units
OrderBookBenchmark.updateSingleBidLevel      avgt    5  125.234 ±  3.456  ns/op
OrderBookBenchmark.updateTop20Levels         avgt    5 4823.456 ± 89.012  ns/op
```

### Parser Benchmark

Измеряет полный цикл парсинга protobuf → OrderBook:

```bash
java -jar target/HFT-1.0-SNAPSHOT.jar org.openjdk.jmh.Main ParserBenchmark
```

Ожидаемый результат:
```
Benchmark                              Mode  Cnt     Score     Error  Units
ParserBenchmark.parseFullOrderBook     avgt    5  8234.567 ±123.456  ns/op
```

## Продвинутое использование

### Запуск с оптимизированными JVM флагами

```bash
java -XX:+UseG1GC \
     -XX:MaxGCPauseMillis=1 \
     -XX:+UnlockExperimentalVMOptions \
     -XX:+AlwaysPreTouch \
     -XX:+UseStringDeduplication \
     -XX:+DisableExplicitGC \
     -Xms4g -Xmx4g \
     -XX:+UseNUMA \
     -jar target/HFT-1.0-SNAPSHOT.jar
```

### Запуск с профилированием

Async-profiler:
```bash
java -agentpath:/path/to/libasyncProfiler.so=start,event=cpu,file=profile.html \
     -jar target/HFT-1.0-SNAPSHOT.jar
```

JFR (Java Flight Recorder):
```bash
java -XX:StartFlightRecording=duration=60s,filename=recording.jfr \
     -jar target/HFT-1.0-SNAPSHOT.jar
```

### Запуск с GC логами

```bash
java -Xlog:gc*:file=gc.log:time,uptime,level,tags \
     -jar target/HFT-1.0-SNAPSHOT.jar
```

## Интеграция в свой код

### Пример 1: Простое использование

```java
public class MyTrader {
    public static void main(String[] args) throws InterruptedException {
        String token = System.getenv("TINKOFF_TOKEN");
        TinkoffStreamingClient client = new TinkoffStreamingClient(
            token, 
            "BBG004730N88",  // FIGI
            20,              // depth
            true             // sandbox
        );
        
        client.start(30);  // 30 seconds
        
        MarketDataParser parser = client.getParser();
        parser.printStats();
        
        client.close();
    }
}
```

### Пример 2: Доступ к OrderBook

```java
TinkoffStreamingClient client = new TinkoffStreamingClient(token, figi, 20, true);

// Start in background
new Thread(() -> {
    try {
        client.start(60);
    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
    }
}).start();

// Access OrderBook in real-time
OffHeapOrderBook orderBook = client.getParser().getOrderBook();

while (true) {
    long bestBid = orderBook.getBidPrice(0);
    long bestAsk = orderBook.getAskPrice(0);
    long spread = bestAsk - bestBid;
    
    System.out.printf("Spread: %d (Bid: %d, Ask: %d)%n", spread, bestBid, bestAsk);
    
    Thread.sleep(100);
}
```

### Пример 3: Кастомная обработка

```java
public class CustomParser extends MarketDataParser {
    public CustomParser(String figi) {
        super(figi);
    }
    
    @Override
    public long parseAndUpdate(MarketDataResponse response) {
        long latency = super.parseAndUpdate(response);
        
        // Custom logic
        if (latency > 10_000) {  // > 10 μs
            System.err.println("High latency detected: " + latency + " ns");
        }
        
        return latency;
    }
}
```

## Популярные инструменты (FIGI)

### Российские акции

| Тикер | FIGI | Название |
|-------|------|----------|
| SBER | BBG004730N88 | Сбербанк |
| GAZP | BBG004730RP0 | Газпром |
| YNDX | BBG00475KKY8 | Яндекс |
| ROSN | BBG004731354 | Роснефть |
| LKOH | BBG004S681W1 | ЛУКОЙЛ |
| GMKN | BBG004731032 | Норникель |
| NVTK | BBG004731489 | Новатэк |
| MGNT | BBG004RVFCY3 | Магнит |
| TATN | BBG004RVFFC0 | Татнефть |
| MTSS | BBG004S681B4 | МТС |

### Валютные пары

| Пара | INSTRUMENT_ID (FIGI) |
|------|------|
| USD/RUB | BBG0013HGFT4 |
| EUR/RUB | BBG0013HJJ31 |
| CNY/RUB | BBG0013HRTL0 |

## Тестирование производительности

### Тест 1: Latency под нагрузкой

```bash
# Запустить на 5 минут с высокочастотным инструментом
set INSTRUMENT_ID=BBG004730N88
set DURATION=300
run.bat
```

Проверить:
- 99.9 percentile < 10 μs
- Mean latency < 5 μs
- Нет GC пауз > 1ms

### Тест 2: Стабильность

```bash
# Запустить на 1 час
set DURATION=3600
run.bat
```

Проверить:
- Latency не растет со временем
- Memory usage стабилен
- Нет memory leaks

### Тест 3: Множественные инструменты

Запустить несколько инстансов параллельно:

```bash
# Terminal 1
set INSTRUMENT_ID=BBG004730N88
run.bat

# Terminal 2
set INSTRUMENT_ID=BBG004730RP0
run.bat

# Terminal 3
set INSTRUMENT_ID=BBG00475KKY8
run.bat
```

## Troubleshooting

### Проблема: Высокая latency (>10 μs)

Решения:
1. Проверить CPU frequency scaling:
   ```bash
   # Linux
   cat /sys/devices/system/cpu/cpu*/cpufreq/scaling_governor
   # Должно быть "performance"
   ```

2. Отключить Turbo Boost для стабильности:
   ```bash
   # Linux
   echo 1 | sudo tee /sys/devices/system/cpu/intel_pstate/no_turbo
   ```

3. Использовать CPU pinning:
   ```bash
   taskset -c 0 java -jar target/HFT-1.0-SNAPSHOT.jar
   ```

### Проблема: GC паузы

Решения:
1. Увеличить heap:
   ```bash
   java -Xms4g -Xmx4g -jar target/HFT-1.0-SNAPSHOT.jar
   ```

2. Использовать ZGC (Java 21):
   ```bash
   java -XX:+UseZGC -Xms4g -Xmx4g -jar target/HFT-1.0-SNAPSHOT.jar
   ```

3. Проверить GC логи:
   ```bash
   java -Xlog:gc* -jar target/HFT-1.0-SNAPSHOT.jar
   ```

### Проблема: Connection timeout

Решения:
1. Проверить токен:
   ```bash
   echo %TINKOFF_TOKEN%
   ```

2. Проверить sandbox режим в коде

3. Проверить firewall/proxy настройки

## Мониторинг в production

### Метрики для отслеживания

1. **Latency percentiles**:
   - p50, p99, p99.9, p99.99
   - Должны быть стабильны

2. **Update rate**:
   - Updates per second
   - Должен соответствовать market activity

3. **Memory usage**:
   - Heap usage
   - Off-heap usage
   - Должен быть стабилен

4. **GC metrics**:
   - GC pause time
   - GC frequency
   - Должны быть минимальны

### Интеграция с Prometheus

```java
// TODO: Add Prometheus metrics export
```

## Дальнейшее развитие

1. **Chronicle Queue integration** - персистентность данных
2. **Aeron IPC** - межпроцессное взаимодействие
3. **Multiple instruments** - параллельная обработка
4. **Trade parsing** - парсинг сделок
5. **Market replay** - воспроизведение исторических данных
