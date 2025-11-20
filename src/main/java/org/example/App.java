package org.example;

/**
 * Главная точка входа в HFT парсер Tinkoff
 * 
 * Цель: ультранизкая задержка парсинга стакана <10μs
 * 
 * Алгоритм работы:
 * 1. Читает конфигурацию из application.yml
 * 2. Проверяет наличие токена API
 * 3. Создает streaming клиент для подключения к Tinkoff API
 * 4. Запускает сбор данных на заданное время
 * 5. Выводит статистику производительности
 */
public class App {
    public static void main(String[] args) {
        // Читаем конфигурацию из YAML файла
        ConfigReader config = new ConfigReader();
        
        // Проверяем наличие токена - без него работа невозможна
        String token = config.getString("token", "");
        if (token.isEmpty()) {
            System.err.println("ОШИБКА: Установите токен в src/main/resources/application.yml");
            System.err.println("Пример:");
            System.err.println("token: \"t.ваш_sandbox_токен_здесь\"");
            System.exit(1);
        }

        // Загружаем параметры торговли и производительности
        String instrumentId = config.getString("instrument_id", "BBG004730N88"); // По умолчанию Сбербанк
        int depth = config.getInt("depth", 20);           // Глубина стакана - 20 уровней
        int duration = config.getInt("duration", 30);     // Время сбора данных в секундах
        boolean sandbox = config.getBoolean("sandbox", true); // Режим песочницы для тестирования

        // Показываем конфигурацию пользователю
        config.printConfig();
        
        // Создаем клиент для подключения к Tinkoff Invest API
        TinkoffStreamingClient client = new TinkoffStreamingClient(token, instrumentId, depth, sandbox);
        
        try {
            // Запускаем сбор данных и измерение производительности
            client.start(duration);
        } catch (InterruptedException e) {
            // Обрабатываем прерывание потока корректно
            Thread.currentThread().interrupt();
            System.err.println("Прервано: " + e.getMessage());
        } finally {
            // Всегда закрываем соединения для освобождения ресурсов
            client.close();
        }
    }
}
