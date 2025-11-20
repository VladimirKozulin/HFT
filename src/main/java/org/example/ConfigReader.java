package org.example;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Map;

/**
 * Simple YAML config reader for application.yml
 */
public class ConfigReader {
    private final Map<String, String> config = new HashMap<>();

    public ConfigReader() {
        loadConfig();
    }

    private void loadConfig() {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("application.yml");
             BufferedReader reader = new BufferedReader(new InputStreamReader(is))) {
            
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                
                if (line.contains(":")) {
                    String[] parts = line.split(":", 2);
                    String key = parts[0].trim();
                    String value = parts[1].trim().replaceAll("\"", "");
                    
                    // Remove comments from value
                    if (value.contains("#")) {
                        value = value.substring(0, value.indexOf("#")).trim();
                    }
                    
                    config.put(key, value);
                }
            }
        } catch (IOException e) {
            System.err.println("Failed to load application.yml: " + e.getMessage());
        }
    }

    public String getString(String key, String defaultValue) {
        return config.getOrDefault(key, defaultValue);
    }

    public int getInt(String key, int defaultValue) {
        String value = config.get(key);
        if (value == null) return defaultValue;
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public boolean getBoolean(String key, boolean defaultValue) {
        String value = config.get(key);
        if (value == null) return defaultValue;
        return Boolean.parseBoolean(value);
    }

    public void printConfig() {
        System.out.println("=== Configuration ===");
        config.forEach((key, value) -> {
            if (key.equals("token")) {
                System.out.println(key + ": " + maskToken(value));
            } else {
                System.out.println(key + ": " + value);
            }
        });
    }

    private String maskToken(String token) {
        if (token == null || token.length() < 10) return "***";
        return token.substring(0, 5) + "..." + token.substring(token.length() - 5);
    }
}