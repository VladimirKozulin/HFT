package org.example;

import org.agrona.MutableDirectBuffer;
import org.agrona.concurrent.UnsafeBuffer;

import java.nio.ByteBuffer;

/**
 * Ultra-fast off-heap L2 OrderBook with top 20 levels
 * Zero-copy, zero-allocation design
 */
public class OffHeapOrderBook {
    private static final int MAX_LEVELS = 20;
    private static final int BIDS_OFFSET = 0;
    private static final int ASKS_OFFSET = MAX_LEVELS * OrderBookLevel.SIZE;
    private static final int TOTAL_SIZE = 2 * MAX_LEVELS * OrderBookLevel.SIZE;

    private final MutableDirectBuffer buffer;
    private final String figi;

    public OffHeapOrderBook(String instrumentId) {
        this.figi = instrumentId;
        ByteBuffer byteBuffer = ByteBuffer.allocateDirect(TOTAL_SIZE);
        this.buffer = new UnsafeBuffer(byteBuffer);
    }

    public void updateBid(int level, long price, long quantity) {
        if (level >= MAX_LEVELS) return;
        int offset = BIDS_OFFSET + level * OrderBookLevel.SIZE;
        OrderBookLevel.encode(buffer, offset, price, quantity);
    }

    public void updateAsk(int level, long price, long quantity) {
        if (level >= MAX_LEVELS) return;
        int offset = ASKS_OFFSET + level * OrderBookLevel.SIZE;
        OrderBookLevel.encode(buffer, offset, price, quantity);
    }

    public long getBidPrice(int level) {
        if (level >= MAX_LEVELS) return 0;
        int offset = BIDS_OFFSET + level * OrderBookLevel.SIZE;
        return OrderBookLevel.getPrice(buffer, offset);
    }

    public long getBidQuantity(int level) {
        if (level >= MAX_LEVELS) return 0;
        int offset = BIDS_OFFSET + level * OrderBookLevel.SIZE;
        return OrderBookLevel.getQuantity(buffer, offset);
    }

    public long getAskPrice(int level) {
        if (level >= MAX_LEVELS) return 0;
        int offset = ASKS_OFFSET + level * OrderBookLevel.SIZE;
        return OrderBookLevel.getPrice(buffer, offset);
    }

    public long getAskQuantity(int level) {
        if (level >= MAX_LEVELS) return 0;
        int offset = ASKS_OFFSET + level * OrderBookLevel.SIZE;
        return OrderBookLevel.getQuantity(buffer, offset);
    }

    public String getFigi() {
        return figi;
    }

    public void clear() {
        buffer.setMemory(0, TOTAL_SIZE, (byte) 0);
    }
}
