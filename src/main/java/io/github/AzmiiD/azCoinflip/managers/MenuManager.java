package io.github.AzmiiD.azCoinflip.managers;

import io.github.AzmiiD.azCoinflip.AzCoinflip;
import io.github.AzmiiD.azCoinflip.models.Coinflip;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.*;

/**
 * Manages GUI menus (no heads/tails selection)
 */
public class MenuManager implements Listener {

    private final AzCoinflip plugin;
    private final Map<UUID, String> openMenus = new HashMap<>();
    private final Set<UUID> awaitingCustomAmount = new HashSet<>();

    public MenuManager(AzCoinflip plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        // Reload menu configurations if needed
    }

    public void openMainMenu(Player player) {
        Inventory inv = Bukkit.createInventory(null, 54, plugin.getMessageUtil().colorize("&8&lDeluxeConflip &7» &fActive Games"));

        List<Coinflip> games = plugin.getCoinflipManager().getActiveGames();
        int slot = 10;

        for (Coinflip game : games) {
            if (game.getState() == Coinflip.GameState.WAITING) {
                ItemStack item = createPlayerHead(game.getCreatorName());
                ItemMeta meta = item.getItemMeta();
                meta.setDisplayName(plugin.getMessageUtil().colorize("&b" + game.getCreatorName() + "'s Game"));

                List<String> lore = new ArrayList<>();
                lore.add(plugin.getMessageUtil().colorize("&7Amount: &6$" + String.format("%.2f", game.getAmount())));
                lore.add("");
                lore.add(plugin.getMessageUtil().colorize("&aClick to join!"));
                meta.setLore(lore);

                item.setItemMeta(meta);
                inv.setItem(slot, item);

                slot++;
                if (slot == 17) slot = 19;
                if (slot == 26) slot = 28;
                if (slot == 35) slot = 37;
                if (slot >= 44) break;
            }
        }

        // Create game button
        ItemStack createButton = new ItemStack(Material.EMERALD);
        ItemMeta createMeta = createButton.getItemMeta();
        createMeta.setDisplayName(plugin.getMessageUtil().colorize("&a&lCreate Coinflip"));
        List<String> createLore = new ArrayList<>();
        createLore.add(plugin.getMessageUtil().colorize("&7Click to create a new coinflip!"));
        createMeta.setLore(createLore);
        createButton.setItemMeta(createMeta);
        inv.setItem(49, createButton);

        openMenus.put(player.getUniqueId(), "main");
        player.openInventory(inv);
    }

    public void openAmountMenu(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27, plugin.getMessageUtil().colorize("&8&lSelect Bet Amount"));

        List<Integer> presets = plugin.getConfigManager().getConfig().getIntegerList("economy.presets");
        if (presets == null || presets.isEmpty()) presets = Arrays.asList(1000, 10000, 100000);

        int[] slots = {10, 13, 16};
        for (int i = 0; i < Math.min(presets.size(), slots.length); i++) {
            int amount = presets.get(i);
            ItemStack item = new ItemStack(Material.GOLD_INGOT);
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName(plugin.getMessageUtil().colorize("&6$" + amount));
            meta.setLore(Collections.singletonList(plugin.getMessageUtil().colorize("&7Click to bet this amount")));
            item.setItemMeta(meta);
            inv.setItem(slots[i], item);
        }

        // Custom amount button
        ItemStack custom = new ItemStack(Material.ANVIL);
        ItemMeta cMeta = custom.getItemMeta();
        cMeta.setDisplayName(plugin.getMessageUtil().colorize("&bCustom Amount"));
        cMeta.setLore(Arrays.asList(
                plugin.getMessageUtil().colorize("&7Enter a custom amount in chat"),
                plugin.getMessageUtil().colorize("&8Type 'cancel' to abort")
        ));
        custom.setItemMeta(cMeta);
        inv.setItem(22, custom);

        openMenus.put(player.getUniqueId(), "amount");
        player.openInventory(inv);
    }

    public void openAnimationMenu(Player player, Coinflip game) {
        Inventory inv = Bukkit.createInventory(null, 27, plugin.getMessageUtil().colorize("&8&lFlipping..."));

        openMenus.put(player.getUniqueId(), "animation:" + game.getGameId());
        player.openInventory(inv);

        // Start animation
        animateCoinFlip(player, inv);
    }

    private void animateCoinFlip(Player player, Inventory inv) {
        int duration = plugin.getConfigManager().getConfig().getInt("animation.duration", 5);
        String soundName = plugin.getConfigManager().getConfig().getString("animation.sound", "BLOCK_NOTE_BLOCK_BELL");

        final int[] tick = {0};

        Bukkit.getScheduler().runTaskTimer(plugin, task -> {
            if (!player.getOpenInventory().getTopInventory().equals(inv)) {
                task.cancel();
                return;
            }

            // Clear inventory
            inv.clear();

            // Alternate between gold and iron
            Material material = (tick[0] % 2 == 0) ? Material.GOLD_INGOT : Material.IRON_INGOT;
            ItemStack coin = new ItemStack(material);
            ItemMeta meta = coin.getItemMeta();
            meta.setDisplayName(plugin.getMessageUtil().colorize("&e&lFlipping..."));
            coin.setItemMeta(meta);

            inv.setItem(13, coin);
            player.updateInventory();

            // Play sound
            try {
                Sound sound = Sound.valueOf(soundName);
                player.playSound(player.getLocation(), sound, 0.5f, 1.0f + (tick[0] * 0.1f));
            } catch (Exception e) {
                // Sound not available
            }

            // Particles
            try {
                String particleName = plugin.getConfigManager().getConfig().getString("animation.particles", "FIREWORK_SPARK");
                Particle particle = Particle.valueOf(particleName);
                player.spawnParticle(particle, player.getLocation().add(0, 2, 0), 5, 0.5, 0.5, 0.5, 0.01);
            } catch (Exception e) {
                // Particle not available
            }

            tick[0]++;

            if (tick[0] >= duration * 4) {
                task.cancel();
            }
        }, 0L, 5L);
    }

    public void openResultMenu(Player player, Coinflip game, boolean won) {
        Inventory inv = Bukkit.createInventory(null, 27, plugin.getMessageUtil().colorize(won ? "&a&lYOU WON!" : "&c&lYOU LOST!"));

        Material resultMaterial = won ? Material.EMERALD_BLOCK : Material.REDSTONE_BLOCK;
        ItemStack result = new ItemStack(resultMaterial);
        ItemMeta meta = result.getItemMeta();
        meta.setDisplayName(plugin.getMessageUtil().colorize(won ? "&a&lVICTORY!" : "&c&lDEFEAT!"));

        List<String> lore = new ArrayList<>();
        if (won) {
            double taxPercent = plugin.getConfigManager().getConfig().getDouble("economy.tax-percent", 5);
            double winnings = (game.getAmount() * 2) * (1 - taxPercent / 100.0);
            lore.add(plugin.getMessageUtil().colorize("&7You won: &6$" + String.format("%.2f", winnings)));
        } else {
            lore.add(plugin.getMessageUtil().colorize("&7You lost: &6$" + String.format("%.2f", game.getAmount())));
        }
        lore.add("");
        lore.add(plugin.getMessageUtil().colorize("&7Opponent: &b" +
                (game.getCreator().equals(player.getUniqueId()) ? game.getOpponentName() : game.getCreatorName())));
        meta.setLore(lore);
        result.setItemMeta(meta);

        inv.setItem(13, result);

        openMenus.put(player.getUniqueId(), "result");
        player.openInventory(inv);

        // Auto close after 5 seconds
        Bukkit.getScheduler().runTaskLater(plugin, () -> player.closeInventory(), 100L);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;

        Player player = (Player) event.getWhoClicked();
        String menu = openMenus.get(player.getUniqueId());
        if (menu == null) return;

        event.setCancelled(true);

        if (menu.equals("main")) {
            handleMainMenuClick(player, event);
        } else if (menu.equals("amount")) {
            handleAmountMenuClick(player, event);
        } else if (menu.startsWith("animation:")) {
            // Do nothing during animation
        } else if (menu.equals("result")) {
            player.closeInventory();
        }
    }

    private void handleMainMenuClick(Player player, InventoryClickEvent event) {
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || !clicked.hasItemMeta()) return;

        if (clicked.getType() == Material.EMERALD) {
            openAmountMenu(player);
        } else if (clicked.getType() == Material.PLAYER_HEAD || clicked.getType().name().contains("SKULL")) {
            // Join game - find which game by matching creator name
            String displayName = clicked.getItemMeta().getDisplayName();
            for (Coinflip game : plugin.getCoinflipManager().getActiveGames()) {
                if (displayName.contains(game.getCreatorName())) {
                    player.closeInventory();
                    plugin.getCoinflipManager().joinGame(player, game.getGameId());
                    return;
                }
            }
        }
    }

    private void handleAmountMenuClick(Player player, InventoryClickEvent event) {
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || !clicked.hasItemMeta()) return;

        if (clicked.getType() == Material.GOLD_INGOT) {
            String name = clicked.getItemMeta().getDisplayName();
            // Extract digits
            String digits = name.replaceAll("[^0-9]", "");
            if (!digits.isEmpty()) {
                double amount = Double.parseDouble(digits);
                player.closeInventory();
                plugin.getCoinflipManager().createGame(player, amount);
            }
        } else if (clicked.getType() == Material.ANVIL) {
            player.closeInventory();
            awaitingCustomAmount.add(player.getUniqueId());
            player.sendMessage(plugin.getMessageUtil().colorize("&7Type the amount you want to bet in chat. &8(Type 'cancel' to abort)"));
        }
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        if (!awaitingCustomAmount.contains(player.getUniqueId())) return;

        event.setCancelled(true);
        String msg = event.getMessage().trim();
        if (msg.equalsIgnoreCase("cancel")) {
            awaitingCustomAmount.remove(player.getUniqueId());
            player.sendMessage(plugin.getMessageUtil().colorize("&eBet creation cancelled."));
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(msg.replaceAll(",", ""));
        } catch (NumberFormatException e) {
            player.sendMessage(plugin.getMessageUtil().getMessage("invalid-amount"));
            return;
        }

        awaitingCustomAmount.remove(player.getUniqueId());
        // Ensure economy interaction on main thread
        Bukkit.getScheduler().runTask(plugin, () -> plugin.getCoinflipManager().createGame(player, amount));
    }

    private ItemStack createPlayerHead(String playerName) {
        ItemStack skull = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) skull.getItemMeta();
        try {
            meta.setOwner(playerName);
        } catch (Throwable ignored) {}
        skull.setItemMeta(meta);
        return skull;
    }
}
