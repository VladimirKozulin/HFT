package org.example;

import org.agrona.DirectBuffer;
import org.agrona.concurrent.UnsafeBuffer;
import org.HdrHistogram.Histogram;
import ru.tinkoff.piapi.contract.v1.MarketDataResponse;
import ru.tinkoff.piapi.contract.v1.OrderBook;

/**
 * Zero-copy parser for Tinkoff MarketDataResponse
 * Measures latency from packet arrival to OrderBook update
 */
public class MarketDataParser {
    private final OffHeapOrderBook orderBook;
    private final Histogram latencyHistogram;
    private long updateCount = 0;

    public MarketDataParser(String instrumentId) {
        this.orderBook = new OffHeapOrderBook(instrumentId);
        this.latencyHistogram = new Histogram(3600000000000L, 3);
    }

    public long parseAndUpdate(MarketDataResponse response) {
        long startNanos = System.nanoTime();

        if (response.hasOrderbook()) {
            OrderBook ob = response.getOrderbook();
            
            // Update bids
            int bidCount = Math.min(ob.getBidsCount(), 20);
            for (int i = 0; i < bidCount; i++) {
                var bid = ob.getBids(i);
                long price = quotationToLong(bid.getPrice());
                long quantity = bid.getQuantity();
                orderBook.updateBid(i, price, quantity);
            }

            // Update asks
            int askCount = Math.min(ob.getAsksCount(), 20);
            for (int i = 0; i < askCount; i++) {
                var ask = ob.getAsks(i);
                long price = quotationToLong(ask.getPrice());
                long quantity = ask.getQuantity();
                orderBook.updateAsk(i, price, quantity);
            }
        }

        long latencyNanos = System.nanoTime() - startNanos;
        latencyHistogram.recordValue(latencyNanos);
        updateCount++;

        return latencyNanos;
    }

    private long quotationToLong(ru.tinkoff.piapi.contract.v1.Quotation quotation) {
        // Convert Quotation to long (units * 1_000_000_000 + nano)
        return quotation.getUnits() * 1_000_000_000L + quotation.getNano();
    }

    public OffHeapOrderBook getOrderBook() {
        return orderBook;
    }

    public Histogram getLatencyHistogram() {
        return latencyHistogram;
    }

    public long getUpdateCount() {
        return updateCount;
    }

    public void printStats() {
        System.out.println("=== Latency Statistics ===");
        System.out.println("Total updates: " + updateCount);
        System.out.println("Min latency: " + latencyHistogram.getMinValue() + " ns");
        System.out.println("Mean latency: " + String.format("%.2f", latencyHistogram.getMean()) + " ns");
        System.out.println("50th percentile: " + latencyHistogram.getValueAtPercentile(50.0) + " ns");
        System.out.println("99th percentile: " + latencyHistogram.getValueAtPercentile(99.0) + " ns");
        System.out.println("99.9th percentile: " + latencyHistogram.getValueAtPercentile(99.9) + " ns");
        System.out.println("Max latency: " + latencyHistogram.getMaxValue() + " ns");
    }
}
