package org.example;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit тесты для проверки корректности работы OrderBook операций
 * 
 * Тестируем критически важные операции HFT системы:
 * 1. Создание off-heap структур
 * 2. Обновление BID/ASK уровней
 * 3. Чтение данных из памяти
 * 4. Работу с множественными уровнями
 * 5. Очистку данных
 * 
 * Важно: тесты должны быть быстрыми, т.к. проверяют hot path код
 */
public class AppTest {
    
    /**
     * Тест создания OrderBook и проверки базовой функциональности
     * Проверяем что off-heap структура создается корректно
     */
    @Test
    public void testOrderBookCreation() {
        OffHeapOrderBook orderBook = new OffHeapOrderBook("TEST_FIGI");
        
        // Проверяем что объект создан
        assertNotNull(orderBook);
        
        // Проверяем что FIGI сохранился корректно
        assertEquals("TEST_FIGI", orderBook.getFigi());
    }

    /**
     * Тест обновления BID уровня (заявки на покупку)
     * Проверяем что данные корректно записываются в off-heap память
     */
    @Test
    public void testBidUpdate() {
        OffHeapOrderBook orderBook = new OffHeapOrderBook("TEST_FIGI");
        
        // Тестовые данные: цена 250.00 рублей, объем 1000
        long price = 25000000000L;    // 250.00 в наносекундах рубля
        long quantity = 1000;
        
        // Обновляем лучший BID (уровень 0)
        orderBook.updateBid(0, price, quantity);
        
        // Проверяем что данные записались корректно
        assertEquals(price, orderBook.getBidPrice(0));
        assertEquals(quantity, orderBook.getBidQuantity(0));
    }

    /**
     * Тест обновления ASK уровня (заявки на продажу)
     * Проверяем симметричность операций для BID и ASK
     */
    @Test
    public void testAskUpdate() {
        OffHeapOrderBook orderBook = new OffHeapOrderBook("TEST_FIGI");
        
        // Тестовые данные: цена 251.00 рублей (выше BID), объем 500
        long price = 25100000000L;
        long quantity = 500;
        
        // Обновляем лучший ASK (уровень 0)
        orderBook.updateAsk(0, price, quantity);
        
        // Проверяем корректность записи
        assertEquals(price, orderBook.getAskPrice(0));
        assertEquals(quantity, orderBook.getAskQuantity(0));
    }

    /**
     * Тест работы с множественными уровнями стакана
     * Проверяем что все 20 уровней работают корректно
     * Имитируем реальный стакан с убывающими BID и возрастающими ASK ценами
     */
    @Test
    public void testMultipleLevels() {
        OffHeapOrderBook orderBook = new OffHeapOrderBook("TEST_FIGI");
        
        // Заполняем все 20 уровней тестовыми данными
        for (int i = 0; i < 20; i++) {
            // BID: цены убывают от лучшей (250.00) до худшей (249.81)
            orderBook.updateBid(i, 25000000000L - i * 1000000, 1000 + i * 10);
            
            // ASK: цены возрастают от лучшей (251.00) до худшей (251.19)
            orderBook.updateAsk(i, 25100000000L + i * 1000000, 1000 + i * 10);
        }
        
        // Проверяем лучшие уровни (уровень 0)
        assertEquals(25000000000L, orderBook.getBidPrice(0));  // Лучший BID: 250.00
        assertEquals(25100000000L, orderBook.getAskPrice(0));  // Лучший ASK: 251.00
        
        // Проверяем худшие уровни (уровень 19)
        assertEquals(24981000000L, orderBook.getBidPrice(19)); // Худший BID: 249.81
        assertEquals(25119000000L, orderBook.getAskPrice(19)); // Худший ASK: 251.19
    }

    /**
     * Тест очистки OrderBook
     * Проверяем что clear() корректно обнуляет всю off-heap память
     */
    @Test
    public void testClear() {
        OffHeapOrderBook orderBook = new OffHeapOrderBook("TEST_FIGI");
        
        // Записываем тестовые данные
        orderBook.updateBid(0, 25000000000L, 1000);
        
        // Очищаем OrderBook
        orderBook.clear();
        
        // Проверяем что данные обнулились
        assertEquals(0, orderBook.getBidPrice(0));
        assertEquals(0, orderBook.getBidQuantity(0));
    }

    /**
     * Тест расчета спреда
     * Проверяем корректность вычисления разности между лучшими ASK и BID
     */
    @Test
    public void testSpreadCalculation() {
        OffHeapOrderBook orderBook = new OffHeapOrderBook("TEST_FIGI");
        
        // Устанавливаем лучшие уровни
        orderBook.updateBid(0, 25000000000L, 1000);   // BID: 250.00
        orderBook.updateAsk(0, 25100000000L, 500);    // ASK: 251.00
        
        // Проверяем спред: 251.00 - 250.00 = 1.00 рубль
        assertEquals(100000000L, orderBook.getSpread()); // 1.00 в наносекундах рубля
    }
}
