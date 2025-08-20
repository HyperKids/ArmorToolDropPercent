package gg.iyk.armortooldroppercent;

import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import gg.iyk.armortooldroppercent.utils.Message;

import java.util.*;

public final class ArmorToolDropPercent extends JavaPlugin implements Listener {

    private final Map<UUID, ProtectedItems> pendingItems = new HashMap<>();

    @Override
    public void onEnable() {
        // Initialize configuration
        Config.initialize(this);

        // Register events
        getServer().getPluginManager().registerEvents(this, this);

        getLogger().info("ArmorToolDropPercent has been enabled!");
    }

    @Override
    public void onDisable() {
        Config.saveAll();
        getLogger().info("ArmorToolDropPercent has been disabled!");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("armordrop")) {
            if (!sender.hasPermission("armordrop.admin")) {
                sender.sendMessage(Message.colorize("&cYou don't have permission to use this command!"));
                return true;
            }

            if (args.length == 0) {
                sender.sendMessage(Message.colorize("&6ArmorToolDropPercent &7v" + getDescription().getVersion()));
                sender.sendMessage(Message.colorize("&7Protection: &a" + Config.protectionPercent + "% &7(Round up: " + Config.roundUp + ")"));
                sender.sendMessage(Message.colorize("&7Use &f/armordrop reload &7to reload configuration"));
                return true;
            }

            if (args[0].equalsIgnoreCase("reload")) {
                Config.reloadConfigs();
                sender.sendMessage(Message.colorize("&aConfiguration reloaded successfully!"));
                return true;
            }
        }
        return false;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();

        // Check bypass permission
        if (player.hasPermission("armordrop.bypass")) {
            return;
        }

        List<ItemStack> drops = event.getDrops();
        if (drops.isEmpty()) {
            return;
        }

        // Get equipped armor pieces (before death, from player's armor slots)
        List<ItemStack> equippedArmor = getEquippedArmor(player);

        // Get best tools from drops
        Map<ToolType, ItemStack> bestTools = getBestTools(drops);

        // Calculate items to protect
        int armorToKeep = Config.calculateItemsToKeep(equippedArmor.size());
        int toolsToKeep = Config.calculateItemsToKeep(bestTools.size());

        // Protect armor and tools
        List<ItemStack> protectedArmor = protectItems(equippedArmor, armorToKeep);
        List<ItemStack> protectedTools = protectItems(new ArrayList<>(bestTools.values()), toolsToKeep);

        // Remove protected items from drops - they'll be kept on respawn
        removeProtectedFromDrops(drops, protectedArmor);
        removeProtectedFromDrops(drops, protectedTools);

        // Store protected items for respawn
        if (!protectedArmor.isEmpty() || !protectedTools.isEmpty()) {
            storeProtectedItems(player, protectedArmor, protectedTools);
        }

        // Send messages if enabled
        if (Config.enableMessages) {
            sendProtectionMessages(player, protectedArmor, protectedTools);
        }
    }

    private List<ItemStack> getArmorFromDrops(List<ItemStack> drops) {
        List<ItemStack> armor = new ArrayList<>();
        for (ItemStack item : drops) {
            if (item != null && isArmorPiece(item.getType())) {
                armor.add(item);
            }
        }
        return armor;
    }

    private boolean isArmorPiece(Material material) {
        return isHelmet(material) || isChestplate(material) || isLeggings(material) || isBoots(material);
    }

    // Store protected items in player's persistent data container for respawn
    private void storeProtectedItems(Player player, List<ItemStack> protectedArmor, List<ItemStack> protectedTools) {
        pendingItems.put(player.getUniqueId(), new ProtectedItems(protectedArmor, protectedTools));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();

        ProtectedItems items = pendingItems.remove(playerId);
        if (items != null) {
            // Give back items after a small delay to ensure respawn is complete
            new BukkitRunnable() {
                @Override
                public void run() {
                    if (player.isOnline()) {
                        giveBackProtectedItems(player, items.armor, items.tools);
                    }
                }
            }.runTaskLater(this, 1L);
        }
    }

    // Helper class to store protected items
    private static class ProtectedItems {
        final List<ItemStack> armor;
        final List<ItemStack> tools;

        ProtectedItems(List<ItemStack> armor, List<ItemStack> tools) {
            this.armor = new ArrayList<>(armor);
            this.tools = new ArrayList<>(tools);
        }
    }

    private void giveBackProtectedItems(Player player, List<ItemStack> protectedArmor, List<ItemStack> protectedTools) {
        // Re-equip protected armor
        ItemStack[] currentArmor = new ItemStack[4];
        for (ItemStack armor : protectedArmor) {
            if (isHelmet(armor.getType())) {
                currentArmor[3] = armor;
            } else if (isChestplate(armor.getType())) {
                currentArmor[2] = armor;
            } else if (isLeggings(armor.getType())) {
                currentArmor[1] = armor;
            } else if (isBoots(armor.getType())) {
                currentArmor[0] = armor;
            }
        }
        player.getInventory().setArmorContents(currentArmor);

        // Add protected tools to inventory
        for (ItemStack tool : protectedTools) {
            Map<Integer, ItemStack> leftover = player.getInventory().addItem(tool);
            // If inventory is full, drop at player location
            for (ItemStack item : leftover.values()) {
                if (item != null) {
                    player.getWorld().dropItemNaturally(player.getLocation(), item);
                }
            }
        }
    }

    private List<ItemStack> getEquippedArmor(Player player) {
        List<ItemStack> armor = new ArrayList<>();
        ItemStack[] armorContents = player.getInventory().getArmorContents();

        for (ItemStack item : armorContents) {
            if (item != null && item.getType() != Material.AIR) {
                armor.add(item.clone());
            }
        }
        return armor;
    }

    private Map<ToolType, ItemStack> getBestTools(List<ItemStack> drops) {
        Map<ToolType, ItemStack> bestTools = new HashMap<>();

        for (ItemStack item : drops) {
            if (item == null || item.getType() == Material.AIR) continue;

            ToolType toolType = getToolType(item.getType());
            if (toolType != null) {
                ItemStack current = bestTools.get(toolType);
                if (current == null || isToolBetter(item, current)) {
                    bestTools.put(toolType, item.clone());
                }
            }
        }

        return bestTools;
    }

    private ToolType getToolType(Material material) {
        String name = material.name();

        if (name.endsWith("_SWORD")) return ToolType.SWORD;
        if (name.endsWith("_AXE")) return ToolType.AXE;
        if (name.endsWith("_PICKAXE")) return ToolType.PICKAXE;
        if (name.endsWith("_SHOVEL") || name.endsWith("_SPADE")) return ToolType.SHOVEL;

        return null;
    }

    private boolean isToolBetter(ItemStack newTool, ItemStack currentTool) {
        // Simple comparison based on material ordinal (diamond > iron > stone, etc.)
        // You could make this more sophisticated by checking enchantments
        return getToolTier(newTool.getType()) > getToolTier(currentTool.getType());
    }

    private int getToolTier(Material material) {
        String name = material.name();
        if (name.startsWith("NETHERITE_")) return 5;
        if (name.startsWith("DIAMOND_")) return 4;
        if (name.startsWith("IRON_")) return 3;
        if (name.startsWith("GOLDEN_")) return 2; // Remove GOLD_ prefix as it's not used in modern MC
        if (name.startsWith("STONE_")) return 1;
        if (name.startsWith("WOODEN_")) return 0; // Remove WOOD_ prefix as it's not used in modern MC
        return 0;
    }

    private List<ItemStack> protectItems(List<ItemStack> items, int countToKeep) {
        if (countToKeep >= items.size()) {
            return new ArrayList<>(items);
        }

        List<ItemStack> itemsCopy = new ArrayList<>(items);
        Collections.shuffle(itemsCopy);

        return itemsCopy.subList(0, countToKeep);
    }

    private void removeProtectedFromDrops(List<ItemStack> drops, List<ItemStack> protectedItems) {
        for (ItemStack protectedItem : protectedItems) {
            // Use iterator to safely remove items while iterating
            drops.removeIf(drop -> {
                if (drop == null || protectedItem == null) return false;
                // For exact matching, we need to compare the actual item instances
                // since we're dealing with the same items from the player's inventory
                return drop.getType() == protectedItem.getType() &&
                       drop.getAmount() >= protectedItem.getAmount() &&
                       Objects.equals(drop.getItemMeta(), protectedItem.getItemMeta());
            });
        }
    }

    private void addProtectedItems(Player player, List<ItemStack> protectedArmor, List<ItemStack> protectedTools) {
        // Re-equip protected armor
        ItemStack[] currentArmor = player.getInventory().getArmorContents();
        for (ItemStack armor : protectedArmor) {
            if (isHelmet(armor.getType())) {
                currentArmor[3] = armor;
            } else if (isChestplate(armor.getType())) {
                currentArmor[2] = armor;
            } else if (isLeggings(armor.getType())) {
                currentArmor[1] = armor;
            } else if (isBoots(armor.getType())) {
                currentArmor[0] = armor;
            }
        }
        player.getInventory().setArmorContents(currentArmor);

        // Add protected tools to inventory
        for (ItemStack tool : protectedTools) {
            HashMap<Integer, ItemStack> leftover = player.getInventory().addItem(tool);
            // If inventory is full, drop at player location
            for (ItemStack item : leftover.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), item);
            }
        }
    }

    private boolean isHelmet(Material material) {
        return material.name().endsWith("_HELMET");
    }

    private boolean isChestplate(Material material) {
        return material.name().endsWith("_CHESTPLATE");
    }

    private boolean isLeggings(Material material) {
        return material.name().endsWith("_LEGGINGS");
    }

    private boolean isBoots(Material material) {
        return material.name().endsWith("_BOOTS");
    }

    private void sendProtectionMessages(Player player, List<ItemStack> protectedArmor, List<ItemStack> protectedTools) {
        if (protectedArmor.isEmpty() && protectedTools.isEmpty()) {
            Message.send(player, "no-gear-protected");
            return;
        }

        // Build a simple list of all protected items
        List<String> protectedItems = new ArrayList<>();

        // Add protected armor to the list
        for (ItemStack armor : protectedArmor) {
            protectedItems.add(getItemDisplayName(armor));
        }

        // Add protected tools to the list
        for (ItemStack tool : protectedTools) {
            protectedItems.add(getItemDisplayName(tool));
        }

        // Create a simple comma-separated list
        String protectedList = String.join(", ", protectedItems);

        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("protected_items", protectedList);

        Message.send(player, "gear-protected", placeholders);
    }

    private String getItemDisplayName(ItemStack item) {
        if (item.hasItemMeta() && item.getItemMeta().hasDisplayName()) {
            return item.getItemMeta().getDisplayName();
        }

        // Convert material name to readable format
        String name = item.getType().name().toLowerCase().replace('_', ' ');
        String[] words = name.split(" ");
        StringBuilder result = new StringBuilder();

        for (String word : words) {
            if (result.length() > 0) result.append(" ");
            result.append(word.substring(0, 1).toUpperCase()).append(word.substring(1));
        }

        return result.toString();
    }

    private enum ToolType {
        SWORD, AXE, PICKAXE, SHOVEL
    }
}
