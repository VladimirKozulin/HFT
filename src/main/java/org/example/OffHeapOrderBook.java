package org.example;

import org.agrona.MutableDirectBuffer;
import org.agrona.concurrent.UnsafeBuffer;

import java.nio.ByteBuffer;

/**
 * Ультрабыстрый off-heap L2 OrderBook с топ-20 уровнями
 * 
 * Архитектурные решения для HFT:
 * 1. Off-heap память - избегаем GC пауз, критично для latency
 * 2. Фиксированный размер - предсказуемое использование памяти
 * 3. Прямой доступ к байтам - минимальный overhead
 * 4. Inline операции - все в одном классе без вызовов
 * 5. Zero-copy дизайн - данные не копируются
 * 
 * Структура памяти:
 * [BID_LEVELS: 20 * 16 bytes][ASK_LEVELS: 20 * 16 bytes] = 640 bytes total
 * Каждый уровень: [price: 8 bytes][quantity: 8 bytes] = 16 bytes
 */
public class OffHeapOrderBook {
    // Константы для структуры данных
    private static final int MAX_LEVELS = 20;                              // Максимум уровней L2 данных
    private static final int BIDS_OFFSET = 0;                              // Начало секции BID
    private static final int ASKS_OFFSET = MAX_LEVELS * OrderBookLevel.SIZE; // Начало секции ASK
    private static final int TOTAL_SIZE = 2 * MAX_LEVELS * OrderBookLevel.SIZE; // Общий размер: 640 байт

    private final MutableDirectBuffer buffer;  // Agrona буфер для прямого доступа к памяти
    private final String figi;                 // FIGI инструмента для идентификации

    /**
     * Создает off-heap OrderBook для указанного инструмента
     * 
     * Использует ByteBuffer.allocateDirect() для выделения памяти вне Java heap:
     * - Не участвует в GC (Garbage Collection)
     * - Прямой доступ к native памяти
     * - Предсказуемая производительность
     * 
     * @param instrumentId - FIGI инструмента
     */
    public OffHeapOrderBook(String instrumentId) {
        this.figi = instrumentId;
        
        // Выделяем direct memory вне Java heap
        ByteBuffer byteBuffer = ByteBuffer.allocateDirect(TOTAL_SIZE);
        
        // Оборачиваем в Agrona UnsafeBuffer для быстрого доступа
        this.buffer = new UnsafeBuffer(byteBuffer);
    }

    /**
     * Обновляет BID уровень (заявка на покупку)
     * 
     * BID уровни хранятся в начале буфера, отсортированы по убыванию цены:
     * Level 0: самая высокая цена покупки (лучший BID)
     * Level 1: вторая по высоте цена
     * ...
     * Level 19: самая низкая цена покупки
     * 
     * @param level - номер уровня (0-19)
     * @param price - цена в формате long (наносекунды рубля)
     * @param quantity - объем заявки
     */
    public void updateBid(int level, long price, long quantity) {
        if (level >= MAX_LEVELS) return; // Защита от выхода за границы
        
        int offset = BIDS_OFFSET + level * OrderBookLevel.SIZE;
        OrderBookLevel.encode(buffer, offset, price, quantity);
    }

    /**
     * Обновляет ASK уровень (заявка на продажу)
     * 
     * ASK уровни хранятся во второй половине буфера, отсортированы по возрастанию цены:
     * Level 0: самая низкая цена продажи (лучший ASK)
     * Level 1: вторая по низости цена
     * ...
     * Level 19: самая высокая цена продажи
     * 
     * @param level - номер уровня (0-19)
     * @param price - цена в формате long
     * @param quantity - объем заявки
     */
    public void updateAsk(int level, long price, long quantity) {
        if (level >= MAX_LEVELS) return;
        
        int offset = ASKS_OFFSET + level * OrderBookLevel.SIZE;
        OrderBookLevel.encode(buffer, offset, price, quantity);
    }

    // Методы чтения данных - используются для анализа и тестирования
    
    /**
     * Получает цену BID уровня
     * @param level - номер уровня (0 = лучший BID)
     * @return цена в наносекундах рубля или 0 если уровень не существует
     */
    public long getBidPrice(int level) {
        if (level >= MAX_LEVELS) return 0;
        int offset = BIDS_OFFSET + level * OrderBookLevel.SIZE;
        return OrderBookLevel.getPrice(buffer, offset);
    }

    /**
     * Получает объем BID уровня
     */
    public long getBidQuantity(int level) {
        if (level >= MAX_LEVELS) return 0;
        int offset = BIDS_OFFSET + level * OrderBookLevel.SIZE;
        return OrderBookLevel.getQuantity(buffer, offset);
    }

    /**
     * Получает цену ASK уровня
     * @param level - номер уровня (0 = лучший ASK)
     * @return цена в наносекундах рубля
     */
    public long getAskPrice(int level) {
        if (level >= MAX_LEVELS) return 0;
        int offset = ASKS_OFFSET + level * OrderBookLevel.SIZE;
        return OrderBookLevel.getPrice(buffer, offset);
    }

    /**
     * Получает объем ASK уровня
     */
    public long getAskQuantity(int level) {
        if (level >= MAX_LEVELS) return 0;
        int offset = ASKS_OFFSET + level * OrderBookLevel.SIZE;
        return OrderBookLevel.getQuantity(buffer, offset);
    }

    /**
     * Возвращает FIGI инструмента
     */
    public String getFigi() {
        return figi;
    }

    /**
     * Очищает весь OrderBook, заполняя нулями
     * Используется для сброса состояния или в тестах
     */
    public void clear() {
        buffer.setMemory(0, TOTAL_SIZE, (byte) 0);
    }

    /**
     * Возвращает текущий спред (разность между лучшими ASK и BID)
     * Полезно для анализа ликвидности инструмента
     * 
     * @return спред в наносекундах рубля или -1 если данных нет
     */
    public long getSpread() {
        long bestBid = getBidPrice(0);
        long bestAsk = getAskPrice(0);
        
        if (bestBid == 0 || bestAsk == 0) return -1; // Нет данных
        
        return bestAsk - bestBid;
    }
}
