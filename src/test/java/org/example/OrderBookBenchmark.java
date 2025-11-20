package org.example;

import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.RunnerException;
import org.openjdk.jmh.runner.options.Options;
import org.openjdk.jmh.runner.options.OptionsBuilder;

import java.util.concurrent.TimeUnit;

/**
 * JMH Бенчмарк для измерения производительности операций OrderBook
 * 
 * Цель: проверить что обновления укладываются в <10μs на 99.9 процентиле
 * 
 * Тестируемые операции:
 * 1. Обновление одного уровня BID/ASK
 * 2. Обновление топ-10 уровней (типичный случай)
 * 3. Обновление всех 20 уровней (максимальная нагрузка)
 * 4. Чтение данных из памяти
 * 
 * Настройки JMH:
 * - Mode.AverageTime: измеряем среднее время выполнения
 * - NANOSECONDS: точность до наносекунд для HFT
 * - Warmup: 3 итерации по 1 секунде для прогрева JVM
 * - Measurement: 5 итераций для точной статистики
 * - Fork(1): один процесс для стабильности результатов
 */
@BenchmarkMode(Mode.AverageTime)        // Измеряем среднее время
@OutputTimeUnit(TimeUnit.NANOSECONDS)   // Результат в наносекундах
@State(Scope.Thread)                    // Состояние на поток
@Warmup(iterations = 3, time = 1)       // Прогрев JVM: 3 итерации по 1 сек
@Measurement(iterations = 5, time = 1)   // Измерение: 5 итераций по 1 сек
@Fork(1)                                // Один форк для стабильности
public class OrderBookBenchmark {

    private OffHeapOrderBook orderBook;  // Тестируемый OrderBook
    private long price;                  // Базовая цена для тестов
    private long quantity;               // Базовый объем для тестов

    /**
     * Инициализация перед бенчмарками
     * Создаем OrderBook и подготавливаем тестовые данные
     */
    @Setup
    public void setup() {
        orderBook = new OffHeapOrderBook("BBG004730N88"); // Сбербанк для тестов
        price = 25000000000L;     // 250.00 рублей в наносекундах
        quantity = 1000;          // Стандартный объем заявки
    }

    /**
     * Бенчмарк обновления одного BID уровня
     * Базовая операция - должна быть максимально быстрой
     * Ожидаемый результат: ~100-200 наносекунд
     */
    @Benchmark
    public void updateSingleBidLevel() {
        orderBook.updateBid(0, price, quantity);
    }

    /**
     * Бенчмарк обновления одного ASK уровня
     * Проверяем симметричность производительности BID/ASK
     * Ожидаемый результат: ~100-200 наносекунд
     */
    @Benchmark
    public void updateSingleAskLevel() {
        orderBook.updateAsk(0, price, quantity);
    }

    /**
     * Бенчмарк обновления топ-10 уровней
     * Типичный случай для активных инструментов
     * Ожидаемый результат: ~2-3 микросекунды
     */
    @Benchmark
    public void updateTop10Levels() {
        for (int i = 0; i < 10; i++) {
            // Имитируем реальный стакан с разными ценами и объемами
            orderBook.updateBid(i, price - i * 1000000, quantity + i * 10);
            orderBook.updateAsk(i, price + i * 1000000, quantity + i * 10);
        }
    }

    /**
     * Бенчмарк обновления всех 20 уровней
     * Максимальная нагрузка - полное обновление L2 стакана
     * Ожидаемый результат: ~4-6 микросекунд
     * КРИТИЧНО: должно быть <10μs для соответствия HFT требованиям
     */
    @Benchmark
    public void updateTop20Levels() {
        for (int i = 0; i < 20; i++) {
            // Полное обновление стакана с реалистичными данными
            orderBook.updateBid(i, price - i * 1000000, quantity + i * 10);
            orderBook.updateAsk(i, price + i * 1000000, quantity + i * 10);
        }
    }

    /**
     * Бенчмарк чтения лучшей BID цены
     * Проверяем скорость доступа к off-heap памяти
     * Ожидаемый результат: ~10-50 наносекунд
     */
    @Benchmark
    public long readBidPrice() {
        return orderBook.getBidPrice(0);
    }

    /**
     * Бенчмарк чтения лучшей ASK цены
     * Проверяем скорость чтения данных
     * Ожидаемый результат: ~10-50 наносекунд
     */
    @Benchmark
    public long readAskPrice() {
        return orderBook.getAskPrice(0);
    }

    /**
     * Бенчмарк расчета спреда
     * Комбинированная операция: чтение BID + чтение ASK + вычисление
     * Ожидаемый результат: ~20-100 наносекунд
     */
    @Benchmark
    public long calculateSpread() {
        return orderBook.getSpread();
    }

    /**
     * Главный метод для запуска бенчмарков
     * 
     * Использование:
     * java -cp target/HFT-1.0-SNAPSHOT.jar org.openjdk.jmh.Main OrderBookBenchmark
     * 
     * Или через Maven:
     * mvn exec:java -Dexec.mainClass="org.example.OrderBookBenchmark"
     */
    public static void main(String[] args) throws RunnerException {
        Options opt = new OptionsBuilder()
                .include(OrderBookBenchmark.class.getSimpleName())
                .build();

        new Runner(opt).run();
    }
}
