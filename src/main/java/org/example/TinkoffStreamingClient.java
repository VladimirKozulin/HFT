package org.example;

import ru.tinkoff.piapi.core.InvestApi;
import ru.tinkoff.piapi.core.stream.MarketDataSubscriptionService;
import ru.tinkoff.piapi.core.stream.StreamProcessor;
import ru.tinkoff.piapi.contract.v1.*;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Tinkoff Invest API streaming client v1.5
 * Connects to sandbox and subscribes to order book updates
 */
public class TinkoffStreamingClient {
    private final InvestApi api;
    private final MarketDataParser parser;
    private final String instrumentId;
    private final int depth;
    private MarketDataSubscriptionService subscriptionService;

    public TinkoffStreamingClient(String token, String instrumentId, int depth, boolean sandbox) {
        this.instrumentId = instrumentId;
        this.depth = depth;
        this.parser = new MarketDataParser(instrumentId);
        
        if (sandbox) {
            this.api = InvestApi.createSandbox(token);
        } else {
            this.api = InvestApi.create(token);
        }
    }

    public void start(int durationSeconds) throws InterruptedException {
        System.out.println("Starting Tinkoff HFT Parser v1.5...");
        System.out.println("INSTRUMENT_ID: " + instrumentId);
        System.out.println("Depth: " + depth);
        
        CountDownLatch latch = new CountDownLatch(1);
        
        // Create stream processor for handling incoming market data
        StreamProcessor<MarketDataResponse> streamProcessor = response -> {
            parser.parseAndUpdate(response);
        };
        
        // Error callback
        java.util.function.Consumer<Throwable> onErrorCallback = error -> {
            System.err.println("Stream error: " + error.getMessage());
            latch.countDown();
        };

        // Create new stream
        subscriptionService = api.getMarketDataStreamService().newStream(
            "orderbook_stream", 
            streamProcessor, 
            onErrorCallback
        );

        // Subscribe to orderbook
        subscriptionService.subscribeOrderbook(java.util.List.of(instrumentId), depth);

        System.out.println("Streaming started. Collecting data for " + durationSeconds + " seconds...");
        
        // Wait for specified duration
        boolean finished = latch.await(durationSeconds, TimeUnit.SECONDS);
        
        if (!finished) {
            // Unsubscribe
            subscriptionService.unsubscribeOrderbook(java.util.List.of(instrumentId), depth);
        }
        
        parser.printStats();
    }

    public MarketDataParser getParser() {
        return parser;
    }

    public void close() {
        if (subscriptionService != null) {
            subscriptionService.cancel();
        }
        if (api != null) {
            // API cleanup if needed
        }
    }
}