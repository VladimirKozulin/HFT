package org.example;

import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.RunnerException;
import org.openjdk.jmh.runner.options.Options;
import org.openjdk.jmh.runner.options.OptionsBuilder;
import ru.tinkoff.piapi.contract.v1.*;

import java.util.concurrent.TimeUnit;

/**
 * JMH Бенчмарк для полного цикла парсинга MarketDataResponse
 * 
 * Тестирует весь pipeline обработки данных от Tinkoff API:
 * 1. Получение protobuf сообщения MarketDataResponse
 * 2. Извлечение OrderBook данных
 * 3. Парсинг всех BID и ASK уровней
 * 4. Конвертация Quotation в long
 * 5. Обновление off-heap OrderBook
 * 6. Измерение latency и запись в гистограмму
 * 
 * Это наиболее реалистичный тест производительности,
 * имитирующий реальные данные от биржи.
 * 
 * КРИТИЧНО: результат должен быть <10μs для HFT требований
 */
@BenchmarkMode(Mode.AverageTime)        // Измеряем среднее время полного цикла
@OutputTimeUnit(TimeUnit.NANOSECONDS)   // Результат в наносекундах
@State(Scope.Thread)                    // Состояние на поток
@Warmup(iterations = 3, time = 1)       // Прогрев JVM
@Measurement(iterations = 5, time = 1)   // Точные измерения
@Fork(1)                                // Один процесс для стабильности
public class ParserBenchmark {

    private MarketDataParser parser;      // Тестируемый парсер
    private MarketDataResponse response;  // Подготовленное protobuf сообщение

    /**
     * Подготовка реалистичного MarketDataResponse для тестирования
     * 
     * Создаем полный OrderBook с 20 BID и 20 ASK уровнями,
     * имитирующий реальные данные от Tinkoff API:
     * - Реалистичные цены (250-270 рублей)
     * - Разные объемы на каждом уровне
     * - Правильная структура protobuf сообщения
     */
    @Setup
    public void setup() {
        parser = new MarketDataParser("BBG004730N88"); // Сбербанк для тестов
        
        // Создаем builder для OrderBook с реалистичными параметрами
        OrderBook.Builder obBuilder = OrderBook.newBuilder()
                .setFigi("BBG004730N88")    // FIGI Сбербанка
                .setDepth(20)               // Глубина стакана
                .setIsConsistent(true);     // Флаг консистентности данных

        // Добавляем 20 BID уровней (заявки на покупку)
        // Цены убывают: 250.50, 249.50, 248.50, ... 231.50
        for (int i = 0; i < 20; i++) {
            obBuilder.addBids(Order.newBuilder()
                    .setPrice(Quotation.newBuilder()
                            .setUnits(250 - i)         // Целая часть цены
                            .setNano(500000000)        // 0.5 рубля в наносекундах
                            .build())
                    .setQuantity(1000 + i * 100)       // Объем увеличивается с уровнем
                    .build());
        }

        // Добавляем 20 ASK уровней (заявки на продажу)
        // Цены возрастают: 251.50, 252.50, 253.50, ... 270.50
        for (int i = 0; i < 20; i++) {
            obBuilder.addAsks(Order.newBuilder()
                    .setPrice(Quotation.newBuilder()
                            .setUnits(251 + i)         // Цены выше BID
                            .setNano(500000000)        // 0.5 рубля
                            .build())
                    .setQuantity(1000 + i * 100)       // Объем увеличивается
                    .build());
        }

        // Создаем финальное MarketDataResponse сообщение
        response = MarketDataResponse.newBuilder()
                .setOrderbook(obBuilder.build())
                .build();
    }

    /**
     * Основной бенчмарк: парсинг полного OrderBook
     * 
     * Измеряет время выполнения полного цикла:
     * - Парсинг protobuf данных
     * - Обработка всех 40 уровней (20 BID + 20 ASK)
     * - Конвертация цен из Quotation в long
     * - Обновление off-heap памяти
     * - Измерение latency
     * 
     * Ожидаемый результат: 6-10 микросекунд
     * ЦЕЛЬ: <10000 наносекунд (10 микросекунд)
     * 
     * @return latency парсинга в наносекундах
     */
    @Benchmark
    public long parseFullOrderBook() {
        return parser.parseAndUpdate(response);
    }

    /**
     * Бенчмарк только извлечения OrderBook из MarketDataResponse
     * Измеряет overhead protobuf десериализации
     */
    @Benchmark
    public OrderBook extractOrderBook() {
        if (response.hasOrderbook()) {
            return response.getOrderbook();
        }
        return null;
    }

    /**
     * Бенчмарк конвертации одной Quotation в long
     * Измеряет производительность преобразования цен
     */
    @Benchmark
    public long convertQuotation() {
        Quotation quotation = Quotation.newBuilder()
                .setUnits(250)
                .setNano(500000000)
                .build();
        
        return quotation.getUnits() * 1_000_000_000L + quotation.getNano();
    }

    /**
     * Главный метод для запуска бенчмарков парсера
     * 
     * Использование:
     * java -cp target/HFT-1.0-SNAPSHOT.jar org.openjdk.jmh.Main ParserBenchmark
     */
    public static void main(String[] args) throws RunnerException {
        Options opt = new OptionsBuilder()
                .include(ParserBenchmark.class.getSimpleName())
                .build();

        new Runner(opt).run();
    }
}
