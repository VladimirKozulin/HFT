package org.example;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for OrderBook operations
 */
public class AppTest {
    
    @Test
    public void testOrderBookCreation() {
        OffHeapOrderBook orderBook = new OffHeapOrderBook("TEST_FIGI");
        assertNotNull(orderBook);
        assertEquals("TEST_FIGI", orderBook.getFigi());
    }

    @Test
    public void testBidUpdate() {
        OffHeapOrderBook orderBook = new OffHeapOrderBook("TEST_FIGI");
        long price = 25000000000L;
        long quantity = 1000;
        
        orderBook.updateBid(0, price, quantity);
        
        assertEquals(price, orderBook.getBidPrice(0));
        assertEquals(quantity, orderBook.getBidQuantity(0));
    }

    @Test
    public void testAskUpdate() {
        OffHeapOrderBook orderBook = new OffHeapOrderBook("TEST_FIGI");
        long price = 25100000000L;
        long quantity = 500;
        
        orderBook.updateAsk(0, price, quantity);
        
        assertEquals(price, orderBook.getAskPrice(0));
        assertEquals(quantity, orderBook.getAskQuantity(0));
    }

    @Test
    public void testMultipleLevels() {
        OffHeapOrderBook orderBook = new OffHeapOrderBook("TEST_FIGI");
        
        for (int i = 0; i < 20; i++) {
            orderBook.updateBid(i, 25000000000L - i * 1000000, 1000 + i * 10);
            orderBook.updateAsk(i, 25100000000L + i * 1000000, 1000 + i * 10);
        }
        
        assertEquals(25000000000L, orderBook.getBidPrice(0));
        assertEquals(24981000000L, orderBook.getBidPrice(19));
        assertEquals(25100000000L, orderBook.getAskPrice(0));
        assertEquals(25119000000L, orderBook.getAskPrice(19));
    }

    @Test
    public void testClear() {
        OffHeapOrderBook orderBook = new OffHeapOrderBook("TEST_FIGI");
        orderBook.updateBid(0, 25000000000L, 1000);
        orderBook.clear();
        
        assertEquals(0, orderBook.getBidPrice(0));
        assertEquals(0, orderBook.getBidQuantity(0));
    }
}
