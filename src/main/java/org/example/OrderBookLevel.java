package org.example;

import org.agrona.DirectBuffer;
import org.agrona.MutableDirectBuffer;
import org.agrona.concurrent.UnsafeBuffer;

/**
 * Off-heap representation of a single order book level
 * Layout: [price:long][quantity:long]
 */
public class OrderBookLevel {
    private static final int PRICE_OFFSET = 0;
    private static final int QUANTITY_OFFSET = 8;
    public static final int SIZE = 16;

    public static void encode(MutableDirectBuffer buffer, int offset, long price, long quantity) {
        buffer.putLong(offset + PRICE_OFFSET, price);
        buffer.putLong(offset + QUANTITY_OFFSET, quantity);
    }

    public static long getPrice(DirectBuffer buffer, int offset) {
        return buffer.getLong(offset + PRICE_OFFSET);
    }

    public static long getQuantity(DirectBuffer buffer, int offset) {
        return buffer.getLong(offset + QUANTITY_OFFSET);
    }
}
