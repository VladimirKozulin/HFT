package org.example;

import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.RunnerException;
import org.openjdk.jmh.runner.options.Options;
import org.openjdk.jmh.runner.options.OptionsBuilder;

import java.util.concurrent.TimeUnit;

/**
 * JMH Benchmark for OrderBook update latency
 * Target: <10μs on 99.9 percentile
 */
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@State(Scope.Thread)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(1)
public class OrderBookBenchmark {

    private OffHeapOrderBook orderBook;
    private long price;
    private long quantity;

    @Setup
    public void setup() {
        orderBook = new OffHeapOrderBook("BBG004730N88");
        price = 25000000000L; // 250.00 RUB
        quantity = 1000;
    }

    @Benchmark
    public void updateSingleBidLevel() {
        orderBook.updateBid(0, price, quantity);
    }

    @Benchmark
    public void updateSingleAskLevel() {
        orderBook.updateAsk(0, price, quantity);
    }

    @Benchmark
    public void updateTop10Levels() {
        for (int i = 0; i < 10; i++) {
            orderBook.updateBid(i, price + i * 1000000, quantity - i * 10);
            orderBook.updateAsk(i, price + i * 1000000, quantity - i * 10);
        }
    }

    @Benchmark
    public void updateTop20Levels() {
        for (int i = 0; i < 20; i++) {
            orderBook.updateBid(i, price + i * 1000000, quantity - i * 10);
            orderBook.updateAsk(i, price + i * 1000000, quantity - i * 10);
        }
    }

    @Benchmark
    public long readBidPrice() {
        return orderBook.getBidPrice(0);
    }

    @Benchmark
    public long readAskPrice() {
        return orderBook.getAskPrice(0);
    }

    public static void main(String[] args) throws RunnerException {
        Options opt = new OptionsBuilder()
                .include(OrderBookBenchmark.class.getSimpleName())
                .build();

        new Runner(opt).run();
    }
}
