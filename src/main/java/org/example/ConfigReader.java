package org.example;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Map;

/**
 * Простой парсер YAML конфигурации для application.yml
 * 
 * Почему свой парсер, а не библиотека:
 * - Минимальные зависимости для HFT системы
 * - Быстрая загрузка без overhead библиотек
 * - Полный контроль над парсингом
 * - Избегаем reflection и сложных объектов
 */
public class ConfigReader {
    // Храним конфигурацию в простой Map для быстрого доступа
    private final Map<String, String> config = new HashMap<>();

    public ConfigReader() {
        loadConfig();
    }

    /**
     * Загружает конфигурацию из application.yml
     * Парсит только простые key: value пары, игнорирует комментарии
     */
    private void loadConfig() {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("application.yml");
             BufferedReader reader = new BufferedReader(new InputStreamReader(is))) {
            
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                
                // Пропускаем пустые строки и комментарии
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                
                // Парсим только строки с двоеточием (key: value)
                if (line.contains(":")) {
                    String[] parts = line.split(":", 2);
                    String key = parts[0].trim();
                    String value = parts[1].trim().replaceAll("\"", ""); // Убираем кавычки
                    
                    // Удаляем inline комментарии из значения
                    if (value.contains("#")) {
                        value = value.substring(0, value.indexOf("#")).trim();
                    }
                    
                    config.put(key, value);
                }
            }
        } catch (IOException e) {
            System.err.println("Не удалось загрузить application.yml: " + e.getMessage());
        }
    }

    /**
     * Получает строковое значение по ключу с дефолтным значением
     */
    public String getString(String key, String defaultValue) {
        return config.getOrDefault(key, defaultValue);
    }

    /**
     * Получает целочисленное значение с безопасным парсингом
     */
    public int getInt(String key, int defaultValue) {
        String value = config.get(key);
        if (value == null) return defaultValue;
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return defaultValue; // Возвращаем дефолт при ошибке парсинга
        }
    }

    /**
     * Получает булево значение
     */
    public boolean getBoolean(String key, boolean defaultValue) {
        String value = config.get(key);
        if (value == null) return defaultValue;
        return Boolean.parseBoolean(value);
    }

    /**
     * Выводит конфигурацию с маскировкой токена для безопасности
     */
    public void printConfig() {
        System.out.println("=== Конфигурация ===");
        config.forEach((key, value) -> {
            if (key.equals("token")) {
                // Маскируем токен для безопасности в логах
                System.out.println(key + ": " + maskToken(value));
            } else {
                System.out.println(key + ": " + value);
            }
        });
    }

    /**
     * Маскирует токен, показывая только первые и последние символы
     * Важно для безопасности - токен не должен попадать в логи полностью
     */
    private String maskToken(String token) {
        if (token == null || token.length() < 10) return "***";
        return token.substring(0, 5) + "..." + token.substring(token.length() - 5);
    }
}