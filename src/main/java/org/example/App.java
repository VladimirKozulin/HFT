package org.example;

/**
 * Main entry point for Tinkoff HFT Parser
 * Ultra-low latency order book parser with <10μs target
 */
public class App {
    public static void main(String[] args) {
        ConfigReader config = new ConfigReader();
        
        String token = config.getString("token", "");
        if (token.isEmpty()) {
            System.err.println("ERROR: Set token in src/main/resources/application.yml");
            System.err.println("Example:");
            System.err.println("tinkoff:");
            System.err.println("  token: \"t.your_sandbox_token_here\"");
            System.exit(1);
        }

        String instrumentId = config.getString("instrument_id", "BBG004730N88");
        int depth = config.getInt("depth", 20);
        int duration = config.getInt("duration", 30);
        boolean sandbox = config.getBoolean("sandbox", true);

        config.printConfig();
        
        TinkoffStreamingClient client = new TinkoffStreamingClient(token, instrumentId, depth, sandbox);
        
        try {
            client.start(duration);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Interrupted: " + e.getMessage());
        } finally {
            client.close();
        }
    }
}
