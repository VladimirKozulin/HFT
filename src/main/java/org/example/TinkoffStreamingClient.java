package org.example;

import ru.tinkoff.piapi.core.InvestApi;
import ru.tinkoff.piapi.core.stream.MarketDataSubscriptionService;
import ru.tinkoff.piapi.core.stream.StreamProcessor;
import ru.tinkoff.piapi.contract.v1.*;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Клиент для streaming подключения к Tinkoff Invest API v1.5
 * 
 * Основные задачи:
 * 1. Установка gRPC соединения с Tinkoff API
 * 2. Создание bidirectional stream для real-time данных
 * 3. Подписка на обновления стакана (orderbook)
 * 4. Передача данных в парсер для обработки
 * 
 * Почему именно streaming:
 * - Минимальная задержка получения данных
 * - Эффективное использование сетевых ресурсов
 * - Автоматическое переподключение при сбоях
 * - Поддержка backpressure для контроля нагрузки
 */
public class TinkoffStreamingClient {
    private final InvestApi api;                    // API клиент Tinkoff
    private final MarketDataParser parser;          // Парсер для обработки данных
    private final String instrumentId;              // FIGI инструмента для подписки
    private final int depth;                        // Глубина стакана (количество уровней)
    private MarketDataSubscriptionService subscriptionService; // Сервис управления подписками

    /**
     * Создает клиент для подключения к Tinkoff API
     * 
     * @param token - токен доступа к API
     * @param instrumentId - FIGI инструмента (например, BBG0013HGFT4 для USD/RUB)
     * @param depth - глубина стакана (обычно 20 для максимальной информации)
     * @param sandbox - использовать sandbox API (true для тестирования)
     */
    public TinkoffStreamingClient(String token, String instrumentId, int depth, boolean sandbox) {
        this.instrumentId = instrumentId;
        this.depth = depth;
        this.parser = new MarketDataParser(instrumentId);
        
        // Выбираем sandbox или production API в зависимости от режима
        if (sandbox) {
            this.api = InvestApi.createSandbox(token);  // Песочница для тестирования
        } else {
            this.api = InvestApi.create(token);         // Боевое API для реальной торговли
        }
    }

    /**
     * Запускает сбор данных на указанное время
     * 
     * Алгоритм:
     * 1. Создает stream processor для обработки входящих данных
     * 2. Устанавливает error callback для обработки ошибок
     * 3. Создает новый stream с уникальным ID
     * 4. Подписывается на orderbook указанного инструмента
     * 5. Ждет указанное время, собирая статистику
     * 6. Отписывается и выводит результаты
     */
    public void start(int durationSeconds) throws InterruptedException {
        System.out.println("Запуск Tinkoff HFT Parser v1.5...");
        System.out.println("ИНСТРУМЕНТ: " + instrumentId);
        System.out.println("Глубина стакана: " + depth);
        
        // CountDownLatch для синхронизации завершения работы
        CountDownLatch latch = new CountDownLatch(1);
        
        // Создаем обработчик входящих market data сообщений
        // Лямбда для минимального overhead - каждая наносекунда важна в HFT
        StreamProcessor<MarketDataResponse> streamProcessor = response -> {
            parser.parseAndUpdate(response); // Передаем данные в zero-copy парсер
        };
        
        // Обработчик ошибок stream соединения
        java.util.function.Consumer<Throwable> onErrorCallback = error -> {
            System.err.println("Ошибка stream: " + error.getMessage());
            latch.countDown(); // Сигнализируем о завершении при ошибке
        };

        // Создаем новый stream с уникальным ID для этой сессии
        subscriptionService = api.getMarketDataStreamService().newStream(
            "orderbook_stream",  // Уникальный ID stream
            streamProcessor,     // Обработчик данных
            onErrorCallback     // Обработчик ошибок
        );

        // Подписываемся на orderbook указанного инструмента
        // List.of() используется т.к. API поддерживает подписку на несколько инструментов
        subscriptionService.subscribeOrderbook(java.util.List.of(instrumentId), depth);

        System.out.println("Streaming запущен. Сбор данных " + durationSeconds + " секунд...");
        
        // Ждем указанное время или завершения по ошибке
        boolean finished = latch.await(durationSeconds, TimeUnit.SECONDS);
        
        // Если время истекло (не было ошибки), корректно отписываемся
        if (!finished) {
            subscriptionService.unsubscribeOrderbook(java.util.List.of(instrumentId), depth);
        }
        
        // Выводим финальную статистику производительности
        parser.printStats();
    }

    /**
     * Возвращает парсер для доступа к статистике и данным
     */
    public MarketDataParser getParser() {
        return parser;
    }

    /**
     * Закрывает соединения и освобождает ресурсы
     * Важно вызывать в finally блоке для предотвращения утечек
     */
    public void close() {
        if (subscriptionService != null) {
            subscriptionService.cancel(); // Отменяем все подписки и закрываем stream
        }
        if (api != null) {
            // API автоматически управляет ресурсами gRPC соединений
        }
    }
}