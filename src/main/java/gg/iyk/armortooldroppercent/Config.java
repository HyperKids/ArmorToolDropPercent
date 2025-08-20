package gg.iyk.armortooldroppercent;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import gg.iyk.armortooldroppercent.utils.Message;

import java.io.File;
import java.io.IOException;

public class Config {

    public static YamlConfiguration messageConfig = null;
    private static File configFile;
    private static File messageFile;
    private static ArmorToolDropPercent plugin;

    // Config values with defaults
    public static double protectionPercent = 75.0;
    public static boolean roundUp = false;
    public static boolean enableMessages = true;

    public static void initialize(ArmorToolDropPercent pluginInstance) {
        plugin = pluginInstance;

        // Ensure config directory exists
        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }

        // Setup main config file
        configFile = new File(plugin.getDataFolder(), "config.yml");

        // Setup message config file
        messageFile = new File(plugin.getDataFolder(), "messages.yml");

        // Create config.yml if it doesn't exist
        if (!configFile.exists()) {
            plugin.getLogger().info("Generating config.yml for the first time...");
            generateConfigFile();
        }

        // Create messages.yml file if it doesn't exist
        if (!messageFile.exists()) {
            plugin.getLogger().info("Generating messages.yml for the first time...");
            if (Message.generateMessagesFile(messageFile)) {
                plugin.getLogger().info("Successfully generated messages.yml");
            } else {
                plugin.getLogger().warning("Failed to generate messages.yml");
            }
        }

        // Load configurations
        reloadConfigs();
    }

    private static void generateConfigFile() {
        try {
            FileConfiguration config = plugin.getConfig();

            // Set default values
            config.set("protection.percent", 75.0);
            config.set("protection.round-up", false);
            config.set("messages.enabled", true);

            // Add comments
            config.options().header("ArmorToolDropPercent Configuration\n\n" +
                    "protection.percent: Percentage of gear to protect (0-100)\n" +
                    "protection.round-up: Whether to round up when calculating items to keep\n" +
                    "  - true: Round up (e.g., 2.3 becomes 3)\n" +
                    "  - false: Round down (e.g., 2.7 becomes 2)\n" +
                    "messages.enabled: Whether to send chat messages when gear is protected");

            plugin.saveConfig();
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to generate config.yml");
            e.printStackTrace();
        }
    }

    public static void reloadConfigs() {
        // Reload main config
        plugin.reloadConfig();
        FileConfiguration config = plugin.getConfig();

        // Load config values
        protectionPercent = Math.max(0.0, Math.min(100.0, config.getDouble("protection.percent", 75.0)));
        roundUp = config.getBoolean("protection.round-up", false);
        enableMessages = config.getBoolean("messages.enabled", true);

        // Reload message config
        messageConfig = new YamlConfiguration();
        try {
            if (messageFile.exists()) {
                messageConfig.load(messageFile);
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to load messages.yml: " + e.getMessage());
        }

        plugin.getLogger().info("Configuration reloaded - Protection: " + protectionPercent + "%, Round up: " + roundUp);
    }

    public static void saveAll() {
        try {
            plugin.saveConfig();
            if (messageConfig != null && messageFile != null) {
                messageConfig.save(messageFile);
            }
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to save configuration files");
            e.printStackTrace();
        }
    }

    public static int calculateItemsToKeep(int totalItems) {
        if (totalItems == 0) return 0;

        double itemsToKeep = (protectionPercent / 100.0) * totalItems;

        if (roundUp) {
            return (int) Math.ceil(itemsToKeep);
        } else {
            return (int) Math.floor(itemsToKeep);
        }
    }
}
