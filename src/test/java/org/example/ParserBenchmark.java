package org.example;

import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.RunnerException;
import org.openjdk.jmh.runner.options.Options;
import org.openjdk.jmh.runner.options.OptionsBuilder;
import ru.tinkoff.piapi.contract.v1.*;

import java.util.concurrent.TimeUnit;

/**
 * JMH Benchmark for full parsing pipeline
 * Simulates real MarketDataResponse parsing
 */
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@State(Scope.Thread)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(1)
public class ParserBenchmark {

    private MarketDataParser parser;
    private MarketDataResponse response;

    @Setup
    public void setup() {
        parser = new MarketDataParser("BBG004730N88");
        
        // Create realistic MarketDataResponse
        OrderBook.Builder obBuilder = OrderBook.newBuilder()
                .setFigi("BBG004730N88")
                .setDepth(20)
                .setIsConsistent(true);

        // Add 20 bid levels
        for (int i = 0; i < 20; i++) {
            obBuilder.addBids(Order.newBuilder()
                    .setPrice(Quotation.newBuilder()
                            .setUnits(250 - i)
                            .setNano(500000000)
                            .build())
                    .setQuantity(1000 + i * 100)
                    .build());
        }

        // Add 20 ask levels
        for (int i = 0; i < 20; i++) {
            obBuilder.addAsks(Order.newBuilder()
                    .setPrice(Quotation.newBuilder()
                            .setUnits(251 + i)
                            .setNano(500000000)
                            .build())
                    .setQuantity(1000 + i * 100)
                    .build());
        }

        response = MarketDataResponse.newBuilder()
                .setOrderbook(obBuilder.build())
                .build();
    }

    @Benchmark
    public long parseFullOrderBook() {
        return parser.parseAndUpdate(response);
    }

    public static void main(String[] args) throws RunnerException {
        Options opt = new OptionsBuilder()
                .include(ParserBenchmark.class.getSimpleName())
                .build();

        new Runner(opt).run();
    }
}
