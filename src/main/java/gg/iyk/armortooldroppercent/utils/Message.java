package gg.iyk.armortooldroppercent.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import gg.iyk.armortooldroppercent.Config;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class Message {

    private static final Map<String, String> DEFAULT_MESSAGES = new HashMap<>();

    static {
        DEFAULT_MESSAGES.put("gear-protected", "<color:#00b6f9>Gear></color> You kept <green>{protected_items}</green> after dying.");
        DEFAULT_MESSAGES.put("no-gear-protected", "<color:#00b6f9>Gear></color> <red>All of your gear gear was dropped on death.</red>");
    }

    public static boolean generateMessagesFile(File messageFile) {
        try {
            YamlConfiguration config = new YamlConfiguration();

            // Add header comment
            config.options().header("ArmorToolDropPercent Messages Configuration\n" +
                    "Available placeholders:\n" +
                    "  {protected_items} - List of protected items\n" +
                    "Use MiniMessage format for colors and styling. See https://docs.advntr.dev/minimessage/ for syntax.");
            // Set default messages
            for (Map.Entry<String, String> entry : DEFAULT_MESSAGES.entrySet()) {
                config.set("messages." + entry.getKey(), entry.getValue());
            }
            config.save(messageFile);
            return true;
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    }

    public static void send(Player player, String messageKey, Map<String, String> placeholders) {
        String message = getMessage(messageKey);
        if (message == null || message.isEmpty()) {
            return;
        }
        // Replace placeholders
        if (placeholders != null) {
            for (Map.Entry<String, String> entry : placeholders.entrySet()) {
                message = message.replace("{" + entry.getKey() + "}", entry.getValue());
            }
        }
        // Use MiniMessage to parse and send
        MiniMessage miniMessage = MiniMessage.miniMessage();
        Component component = miniMessage.deserialize(message);
        player.sendMessage(component);
    }

    public static void send(Player player, String messageKey) {
        send(player, messageKey, null);
    }

    public static String getMessage(String key) {
        if (Config.messageConfig == null) {
            return DEFAULT_MESSAGES.get(key);
        }
        String message = Config.messageConfig.getString("messages." + key);
        return message != null ? message : DEFAULT_MESSAGES.get(key);
    }

    // Deprecated: use MiniMessage instead
    public static String colorize(String message) {
        return message;
    }
}
