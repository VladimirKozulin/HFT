package org.example;

import org.agrona.DirectBuffer;
import org.agrona.concurrent.UnsafeBuffer;
import org.HdrHistogram.Histogram;
import ru.tinkoff.piapi.contract.v1.MarketDataResponse;
import ru.tinkoff.piapi.contract.v1.OrderBook;

/**
 * Zero-copy парсер для MarketDataResponse от Tinkoff API
 * 
 * Ключевые принципы HFT парсинга:
 * 1. Zero-copy - данные не копируются, работаем с исходными буферами
 * 2. Zero-allocation - не создаем новые объекты в hot path
 * 3. Inline обработка - все операции выполняются в одном методе
 * 4. Точное измерение latency - фиксируем время до и после обработки
 * 
 * Измеряет задержку от получения пакета до обновления OrderBook
 * Цель: <10 микросекунд на 99.9 процентиле
 */
public class MarketDataParser {
    private final OffHeapOrderBook orderBook;      // Off-heap структура стакана
    private final Histogram latencyHistogram;      // Гистограмма для точного измерения latency
    private long updateCount = 0;                  // Счетчик обновлений для статистики

    /**
     * Создает парсер для указанного инструмента
     * 
     * @param instrumentId - FIGI инструмента для создания OrderBook
     */
    public MarketDataParser(String instrumentId) {
        this.orderBook = new OffHeapOrderBook(instrumentId);
        
        // HdrHistogram настроен на измерение до 1 часа с точностью 3 знака
        // Максимальное значение: 3600 секунд = 3,600,000,000,000 наносекунд
        // Точность: 3 значащих цифры (например, 1.23μs, 12.3μs, 123μs)
        this.latencyHistogram = new Histogram(3600000000000L, 3);
    }

    /**
     * Основной метод парсинга - КРИТИЧЕСКИЙ ДЛЯ ПРОИЗВОДИТЕЛЬНОСТИ
     * 
     * Алгоритм:
     * 1. Фиксируем время начала обработки (System.nanoTime())
     * 2. Проверяем наличие orderbook данных в response
     * 3. Извлекаем bids и asks без создания промежуточных объектов
     * 4. Конвертируем Quotation в long для быстрой работы
     * 5. Обновляем off-heap структуру напрямую
     * 6. Фиксируем время завершения и записываем latency
     * 
     * @param response - protobuf сообщение от Tinkoff API
     * @return latency обработки в наносекундах
     */
    public long parseAndUpdate(MarketDataResponse response) {
        // НАЧАЛО ИЗМЕРЕНИЯ - критично для точности latency
        long startNanos = System.nanoTime();

        // Проверяем наличие orderbook данных (protobuf может содержать разные типы)
        if (response.hasOrderbook()) {
            OrderBook ob = response.getOrderbook();
            
            // Обновляем BID уровни (заявки на покупку)
            // Ограничиваем до 20 уровней - стандарт для L2 данных
            int bidCount = Math.min(ob.getBidsCount(), 20);
            for (int i = 0; i < bidCount; i++) {
                var bid = ob.getBids(i);
                long price = quotationToLong(bid.getPrice());    // Конвертируем в long для скорости
                long quantity = bid.getQuantity();               // Объем уже в long
                orderBook.updateBid(i, price, quantity);        // Прямое обновление off-heap памяти
            }

            // Обновляем ASK уровни (заявки на продажу)
            int askCount = Math.min(ob.getAsksCount(), 20);
            for (int i = 0; i < askCount; i++) {
                var ask = ob.getAsks(i);
                long price = quotationToLong(ask.getPrice());
                long quantity = ask.getQuantity();
                orderBook.updateAsk(i, price, quantity);
            }
        }

        // КОНЕЦ ИЗМЕРЕНИЯ - вычисляем latency
        long latencyNanos = System.nanoTime() - startNanos;
        
        // Записываем результат в гистограмму для статистики
        latencyHistogram.recordValue(latencyNanos);
        updateCount++;

        return latencyNanos;
    }

    /**
     * Конвертирует Quotation (units + nano) в единый long для быстрой работы
     * 
     * Tinkoff API передает цены в формате:
     * - units: целая часть (рубли)
     * - nano: дробная часть (наносекунды от рубля, до 9 знаков)
     * 
     * Пример: 75.5234 рубля = units=75, nano=523400000
     * Результат: 75523400000 (все в наносекундах рубля)
     * 
     * Почему long: быстрые арифметические операции, нет floating point ошибок
     */
    private long quotationToLong(ru.tinkoff.piapi.contract.v1.Quotation quotation) {
        return quotation.getUnits() * 1_000_000_000L + quotation.getNano();
    }

    // Геттеры для доступа к данным и статистике
    
    public OffHeapOrderBook getOrderBook() {
        return orderBook;
    }

    public Histogram getLatencyHistogram() {
        return latencyHistogram;
    }

    public long getUpdateCount() {
        return updateCount;
    }

    /**
     * Выводит детальную статистику производительности
     * 
     * Ключевые метрики для HFT:
     * - Total updates: общее количество обработанных сообщений
     * - Min/Max: диапазон задержек
     * - Mean: средняя задержка
     * - 50th percentile: медиана (половина быстрее, половина медленнее)
     * - 99th percentile: 99% обновлений быстрее этого значения
     * - 99.9th percentile: ГЛАВНАЯ МЕТРИКА - только 0.1% медленнее
     */
    public void printStats() {
        System.out.println("=== Статистика производительности ===");
        System.out.println("Всего обновлений: " + updateCount);
        System.out.println("Мин. задержка: " + latencyHistogram.getMinValue() + " нс");
        System.out.println("Средняя задержка: " + String.format("%.2f", latencyHistogram.getMean()) + " нс");
        System.out.println("50-й процентиль: " + latencyHistogram.getValueAtPercentile(50.0) + " нс");
        System.out.println("99-й процентиль: " + latencyHistogram.getValueAtPercentile(99.0) + " нс");
        System.out.println("99.9-й процентиль: " + latencyHistogram.getValueAtPercentile(99.9) + " нс ← ЦЕЛЬ: <10000");
        System.out.println("Макс. задержка: " + latencyHistogram.getMaxValue() + " нс");
        
        // Дополнительная информация для анализа
        if (updateCount > 0) {
            double updatesPerSecond = updateCount / 30.0; // Предполагаем 30 секунд работы
            System.out.println("Частота обновлений: " + String.format("%.1f", updatesPerSecond) + " в секунду");
        }
    }
}
