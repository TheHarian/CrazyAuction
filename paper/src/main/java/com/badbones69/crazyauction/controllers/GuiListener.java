package com.badbones69.crazyauction.controllers;

import com.badbones69.crazyauction.CrazyAuction;
import com.badbones69.crazyauction.Methods;
import com.badbones69.crazyauction.api.*;
import com.badbones69.crazyauction.api.builders.ItemBuilder;
import com.badbones69.crazyauction.api.enums.Category;
import com.badbones69.crazyauction.api.FileManager.Files;
import com.badbones69.crazyauction.api.enums.Messages;
import com.badbones69.crazyauction.api.enums.Reasons;
import com.badbones69.crazyauction.api.events.AuctionBuyEvent;
import com.badbones69.crazyauction.api.events.AuctionCancelledEvent;
import com.badbones69.crazyauction.currency.VaultSupport;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class GuiListener implements Listener {

    private static final CrazyAuction plugin = CrazyAuction.get();

    private static final Map<UUID, Category> shopCategory = new HashMap<>(); // Category Type
    private static final Map<UUID, List<Integer>> List = new HashMap<>();
    private static final Map<UUID, String> IDs = new HashMap<>();

    public static void openShop(Player player, Category cat, int page) {
        Methods.updateAuction();

        FileConfiguration config = Files.CONFIG.getFile();
        FileConfiguration data = Files.DATA.getFile();
        List<ItemStack> items = new ArrayList<>();
        List<Integer> ID = new ArrayList<>();

        if (!data.contains("Items")) {
            data.set("Items.Clear", null);

            Files.DATA.saveFile();
        }

        if (cat != null) {
            shopCategory.put(player.getUniqueId(), cat);
        } else {
            shopCategory.put(player.getUniqueId(), Category.NONE);
        }

        if (data.contains("Items")) {
            for (String i : data.getConfigurationSection("Items").getKeys(false)) {
                ItemBuilder itemBuilder = ItemBuilder.convertItemStack(data.getString("Items." + i + ".Item"));

                List<String> lore = new ArrayList<>(itemBuilder.getUpdatedLore());

                if (itemBuilder != null && data.contains("Items." + i + ".Item") && (cat.getItems().contains(itemBuilder.getItemStack().getType()) || cat == Category.NONE)) {
                    String sellerName = data.getString("Items." + i + ".SellerName");

                    String price = Methods.getPrice(i, false);
                    String time = Methods.convertToTime(data.getLong("Items." + i + ".Time-Till-Expire"));

                    String format = String.format(Locale.ENGLISH, "%,d", Long.parseLong(price));

                    for (String l : config.getStringList("Settings.GUISettings.SellingItemLore")) {
                        lore.add(l.replace("%Price%", format).replace("%price%", format)
                                .replace("%Seller%", sellerName != null ? sellerName : "N/A").replace("%seller%", sellerName != null ? sellerName : "N/A")
                                .replace("%Time%", time).replace("%time%", time));
                    }

                    itemBuilder.setLore(lore);

                    items.add(itemBuilder.build());

                    ID.add(data.getInt("Items." + i + ".StoreID"));
                }
            }
        }

        int maxPage = Methods.getMaxPage(items);
        for (; page > maxPage; page--);

        Inventory inv = plugin.getServer().createInventory(null, 54, Methods.color(config.getString("Settings.GUIName") + " #" + page));
        List<String> options = new ArrayList<>();

        options.add("SellingItems");
        options.add("ExpiredItems");
        options.add("PreviousPage");
        options.add("Refresh");
        options.add("NextPage");
        options.add("Category1");
        options.add("Category2");

        options.add("WhatIsThis.SellingShop");

        for (String o : options) {
            if (config.contains("Settings.GUISettings.OtherSettings." + o + ".Toggle")) {
                if (!config.getBoolean("Settings.GUISettings.OtherSettings." + o + ".Toggle")) {
                    continue;
                }
            }

            String id = config.getString("Settings.GUISettings.OtherSettings." + o + ".Item");
            String name = config.getString("Settings.GUISettings.OtherSettings." + o + ".Name");
            int slot = config.getInt("Settings.GUISettings.OtherSettings." + o + ".Slot");
            String cName = Methods.color(config.getString("Settings.GUISettings.Category-Settings." + shopCategory.get(player.getUniqueId()).getName() + ".Name"));

            ItemBuilder itemBuilder = new ItemBuilder().setMaterial(id).setName(name).setAmount(1);

            List<String> lore = new ArrayList<>(itemBuilder.getUpdatedLore());

            if (config.contains("Settings.GUISettings.OtherSettings." + o + ".Lore")) {
                for (String l : config.getStringList("Settings.GUISettings.OtherSettings." + o + ".Lore")) {
                    lore.add(l.replace("%Category%", cName).replace("%category%", cName));
                }

                inv.setItem(slot - 1, itemBuilder.setLore(lore).build());
            } else {
                inv.setItem(slot - 1, itemBuilder.setLore(lore).build());
            }
        }

        for (ItemStack item : Methods.getPage(items, page)) {
            int slot = inv.firstEmpty();

            inv.setItem(slot, item);
        }

        List<Integer> Id = new ArrayList<>(Methods.getPageInts(ID, page));
        List.put(player.getUniqueId(), Id);

        player.openInventory(inv);
    }

    public static void openCategories(Player player) {
        Methods.updateAuction();
        FileConfiguration config = Files.CONFIG.getFile();

        Inventory inv = plugin.getServer().createInventory(null, 54, Methods.color(config.getString("Settings.Categories")));

        List<String> options = new ArrayList<>();

        options.add("OtherSettings.Back");
        options.add("OtherSettings.WhatIsThis.Categories");
        options.add("Category-Settings.Armor");
        options.add("Category-Settings.Weapons");
        options.add("Category-Settings.Tools");
        options.add("Category-Settings.Food");
        options.add("Category-Settings.Potions");
        options.add("Category-Settings.Blocks");
        options.add("Category-Settings.Other");
        options.add("Category-Settings.None");

        for (String o : options) {
            if (config.contains("Settings.GUISettings." + o + ".Toggle")) {
                if (!config.getBoolean("Settings.GUISettings." + o + ".Toggle")) {
                    continue;
                }
            }

            String id = config.getString("Settings.GUISettings." + o + ".Item");
            String name = config.getString("Settings.GUISettings." + o + ".Name");
            int slot = config.getInt("Settings.GUISettings." + o + ".Slot");

            ItemBuilder itemBuilder = new ItemBuilder().setMaterial(id).setName(name).setAmount(1);

            if (config.contains("Settings.GUISettings." + o + ".Lore")) {
                itemBuilder.setLore(config.getStringList("Settings.GUISettings." + o + ".Lore"));
            }

            inv.setItem(slot - 1, itemBuilder.build());
        }

        player.openInventory(inv);
    }

    public static void openPlayersCurrentList(Player player, int page) {
        Methods.updateAuction();

        FileConfiguration config = Files.CONFIG.getFile();
        FileConfiguration data = Files.DATA.getFile();

        List<ItemStack> items = new ArrayList<>();
        List<Integer> ID = new ArrayList<>();

        Inventory inv = plugin.getServer().createInventory(null, 54, Methods.color(config.getString("Settings.Players-Current-Items")));

        List<String> options = new ArrayList<>();

        options.add("Back");
        options.add("WhatIsThis.CurrentItems");

        for (String o : options) {
            if (config.contains("Settings.GUISettings.OtherSettings." + o + ".Toggle")) {
                if (!config.getBoolean("Settings.GUISettings.OtherSettings." + o + ".Toggle")) {
                    continue;
                }
            }

            String id = config.getString("Settings.GUISettings.OtherSettings." + o + ".Item");
            String name = config.getString("Settings.GUISettings.OtherSettings." + o + ".Name");
            int slot = config.getInt("Settings.GUISettings.OtherSettings." + o + ".Slot");

            ItemBuilder itemBuilder = new ItemBuilder().setMaterial(id).setName(name).setAmount(1);

            if (config.contains("Settings.GUISettings.OtherSettings." + o + ".Lore")) {
                itemBuilder.setLore(config.getStringList("Settings.GUISettings.OtherSettings." + o + ".Lore"));
            }

            inv.setItem(slot - 1, itemBuilder.build());
        }

        if (data.contains("Items")) {
            for (String i : data.getConfigurationSection("Items").getKeys(false)) {
                if (data.getString("Items." + i + ".Seller").equalsIgnoreCase(player.getUniqueId().toString())) {

                    String price = Methods.getPrice(i, false);
                    String time = Methods.convertToTime(data.getLong("Items." + i + ".Time-Till-Expire"));

                    ItemBuilder itemBuilder = ItemBuilder.convertItemStack(data.getString("Items." + i + ".Item"));

                    List<String> lore = new ArrayList<>(itemBuilder.getUpdatedLore());

                    for (String l : config.getStringList("Settings.GUISettings.CurrentLore")) {
                        lore.add(l.replace("%Price%", price)
                                .replace("%price%", price)
                                .replace("%Time%", time)
                                .replace("%time%", time));
                    }

                    itemBuilder.setLore(lore);

                    items.add(itemBuilder.build());

                    ID.add(data.getInt("Items." + i + ".StoreID"));
                }
            }
        }

        for (ItemStack item : Methods.getPage(items, page)) {
            int slot = inv.firstEmpty();
            inv.setItem(slot, item);
        }

        List<Integer> Id = new ArrayList<>(Methods.getPageInts(ID, page));

        List.put(player.getUniqueId(), Id);

        player.openInventory(inv);
    }

    public static void openPlayersExpiredList(Player player, int page) {
        Methods.updateAuction();

        FileConfiguration config = Files.CONFIG.getFile();
        FileConfiguration data = Files.DATA.getFile();

        List<ItemStack> items = new ArrayList<>();
        List<Integer> ID = new ArrayList<>();

        if (data.contains("OutOfTime")) {
            for (String i : data.getConfigurationSection("OutOfTime").getKeys(false)) {
                if (data.getString("OutOfTime." + i + ".Seller") != null) {
                    if (data.getString("OutOfTime." + i + ".Seller").equalsIgnoreCase(player.getUniqueId().toString())) {
                        String price = Methods.getPrice(i, true);
                        String time = Methods.convertToTime(data.getLong("OutOfTime." + i + ".Full-Time"));

                        ItemBuilder itemBuilder = ItemBuilder.convertItemStack(data.getString("OutOfTime." + i + ".Item"));

                        List<String> lore = new ArrayList<>(itemBuilder.getUpdatedLore());

                        for (String l : config.getStringList("Settings.GUISettings.ExpiredLore")) {
                            lore.add(l.replace("%Price%", price)
                                    .replace("%price%", price)
                                    .replace("%Time%", time)
                                    .replace("%time%", time));
                        }

                        itemBuilder.setLore(lore);

                        items.add(itemBuilder.build());

                        ID.add(data.getInt("OutOfTime." + i + ".StoreID"));
                    }
                }
            }
        }

        int maxPage = Methods.getMaxPage(items);

        for (; page > maxPage; page--);

        Inventory inv = plugin.getServer().createInventory(null, 54, Methods.color(config.getString("Settings.Expired-Items") + " #" + page));

        List<String> options = new ArrayList<>();
        options.add("Back");
        options.add("PreviousPage");
        options.add("Return");
        options.add("NextPage");
        options.add("WhatIsThis.ExpiredItems");

        for (String o : options) {
            if (config.contains("Settings.GUISettings.OtherSettings." + o + ".Toggle")) {
                if (!config.getBoolean("Settings.GUISettings.OtherSettings." + o + ".Toggle")) {
                    continue;
                }
            }

            String id = config.getString("Settings.GUISettings.OtherSettings." + o + ".Item");
            String name = config.getString("Settings.GUISettings.OtherSettings." + o + ".Name");
            int slot = config.getInt("Settings.GUISettings.OtherSettings." + o + ".Slot");

            ItemBuilder itemBuilder = new ItemBuilder().setMaterial(id).setName(name).setAmount(1);

            if (config.contains("Settings.GUISettings.OtherSettings." + o + ".Lore")) {
                itemBuilder.setLore(config.getStringList("Settings.GUISettings.OtherSettings." + o + ".Lore"));
            }

            inv.setItem(slot - 1, itemBuilder.build());
        }

        for (ItemStack item : Methods.getPage(items, page)) {
            int slot = inv.firstEmpty();

            inv.setItem(slot, item);
        }

        List<Integer> Id = new ArrayList<>(Methods.getPageInts(ID, page));

        List.put(player.getUniqueId(), Id);

        player.openInventory(inv);
    }

    public static void openBuying(Player player, String ID) {
        Methods.updateAuction();

        FileConfiguration config = Files.CONFIG.getFile();
        FileConfiguration data = Files.DATA.getFile();

        if (!data.contains("Items." + ID)) {
            openShop(player, shopCategory.get(player.getUniqueId()), 1);

            player.sendMessage(Messages.ITEM_DOESNT_EXIST.getMessage(player));

            return;
        }

        Inventory inv = plugin.getServer().createInventory(null, 9, Methods.color(config.getString("Settings.Buying-Item")));

        List<String> options = new ArrayList<>();

        options.add("Confirm");
        options.add("Cancel");

        for (String o : options) {
            String id = config.getString("Settings.GUISettings.OtherSettings." + o + ".Item");
            String name = config.getString("Settings.GUISettings.OtherSettings." + o + ".Name");
            ItemStack item;

            ItemBuilder itemBuilder = new ItemBuilder().setMaterial(id).setName(name).setAmount(1);

            if (config.contains("Settings.GUISettings.OtherSettings." + o + ".Lore")) {
                itemBuilder.setLore(config.getStringList("Settings.GUISettings.OtherSettings." + o + ".Lore")).build();
            }

            item = itemBuilder.build();

            if (o.equals("Confirm")) {
                inv.setItem(0, item);
                inv.setItem(1, item);
                inv.setItem(2, item);
                inv.setItem(3, item);
            }

            if (o.equals("Cancel")) {
                inv.setItem(5, item);
                inv.setItem(6, item);
                inv.setItem(7, item);
                inv.setItem(8, item);
            }
        }

        String price = Methods.getPrice(ID, false);
        String time = Methods.convertToTime(data.getLong("Items." + ID + ".Time-Till-Expire"));

        OfflinePlayer target = null;

        String id = data.getString("Items." + ID + ".Seller");

        if (id != null) {
            target = Methods.getOfflinePlayer(id);
        }

        String status;
        if (target != null && target.isOnline()) {
            status = Messages.SELLER_ONLINE.getMessageNoPrefix();
        } else {
            status = Messages.SELLER_OFFLINE.getMessageNoPrefix();
        }

        ItemBuilder itemBuilder = ItemBuilder.convertItemStack(data.getString("Items." + ID + ".Item"));

        List<String> lore = new ArrayList<>(itemBuilder.getUpdatedLore());

        for (String l : config.getStringList("Settings.GUISettings.SellingItemLore")) {
            lore.add(l.replace("%Price%", price).replace("%price%", price)
                    .replace("%Seller%", target != null ? target.getName() : "N/A")
                    .replace("%seller%", target != null ? target.getName() : "N/A")
                    .replace("%status%", status)
                    .replace("%Status%", status)
                    .replace("%Time%", time)
                    .replace("%time%", time));
        }

        itemBuilder.setLore(lore);

        inv.setItem(4, itemBuilder.build());

        IDs.put(player.getUniqueId(), ID);

        player.openInventory(inv);
    }

    public static void openViewer(Player player, String other, int page) {
        Methods.updateAuction();

        FileConfiguration config = Files.CONFIG.getFile();
        FileConfiguration data = Files.DATA.getFile();

        List<ItemStack> items = new ArrayList<>();
        List<Integer> ID = new ArrayList<>();

        if (!Methods.isUUID(other)) other = String.valueOf(plugin.getServer().getPlayerUniqueId(other));

        if (!data.contains("Items")) {
            data.set("Items.Clear", null);

            Files.DATA.saveFile();
        }

        if (data.contains("Items")) {
            for (String i : data.getConfigurationSection("Items").getKeys(false)) {
                if (data.getString("Items." + i + ".Seller").equalsIgnoreCase(other)) {
                    String price = Methods.getPrice(i, false);
                    String time = Methods.convertToTime(data.getLong("Items." + i + ".Time-Till-Expire"));

                    OfflinePlayer target = null;

                    String id = data.getString("Items." + i + ".Seller");

                    if (id != null) {
                        target = Methods.getOfflinePlayer(id);
                    }

                    String status;
                    if (target != null && target.isOnline()) {
                        status = Messages.SELLER_ONLINE.getMessageNoPrefix();
                    } else {
                        status = Messages.SELLER_OFFLINE.getMessageNoPrefix();
                    }

                    ItemBuilder itemBuilder = ItemBuilder.convertItemStack(data.getString("Items." + i + ".Item"));

                    List<String> lore = new ArrayList<>(itemBuilder.getUpdatedLore());

                    for (String l : config.getStringList("Settings.GUISettings.SellingItemLore")) {
                        lore.add(l.replace("%Price%", price)
                                .replace("%price%", price)
                                .replace("%Seller%", target != null ? target.getName() : "N/A")
                                .replace("%seller%", target != null ? target.getName() : "N/A")
                                .replace("%status%", status)
                                .replace("%Status%", status)
                                .replace("%Time%", time)
                                .replace("%time%", time));
                    }

                    itemBuilder.setLore(lore);

                    items.add(itemBuilder.build());

                    ID.add(data.getInt("Items." + i + ".StoreID"));
                }
            }
        }

        int maxPage = Methods.getMaxPage(items);

        for (; page > maxPage; page--);

        Inventory inv = plugin.getServer().createInventory(null, 54, Methods.color(config.getString("Settings.GUIName") + " #" + page));

        List<String> options = new ArrayList<>();

        options.add("WhatIsThis.Viewing");

        for (String o : options) {
            if (config.contains("Settings.GUISettings.OtherSettings." + o + ".Toggle")) {
                if (!config.getBoolean("Settings.GUISettings.OtherSettings." + o + ".Toggle")) {
                    continue;
                }
            }

            String id = config.getString("Settings.GUISettings.OtherSettings." + o + ".Item");
            String name = config.getString("Settings.GUISettings.OtherSettings." + o + ".Name");
            int slot = config.getInt("Settings.GUISettings.OtherSettings." + o + ".Slot");

            ItemBuilder itemBuilder = new ItemBuilder().setMaterial(id).setName(name).setAmount(1);

            if (config.contains("Settings.GUISettings.OtherSettings." + o + ".Lore")) {
                itemBuilder.setLore(config.getStringList("Settings.GUISettings.OtherSettings." + o + ".Lore"));
            }

            inv.setItem(slot - 1, itemBuilder.build());
        }

        for (ItemStack item : Methods.getPage(items, page)) {
            int slot = inv.firstEmpty();

            inv.setItem(slot, item);
        }

        List.put(player.getUniqueId(), new ArrayList<>(Methods.getPageInts(ID, page)));

        player.openInventory(inv);
    }

    private static void playClick(Player player) {
        FileConfiguration config = Files.CONFIG.getFile();

        if (config.getBoolean("Settings.Sounds.Toggle", false)) {
            String sound = config.getString("Settings.Sounds.Sound", "UI_BUTTON_CLICK");

            player.playSound(player.getLocation(), Sound.valueOf(sound), 1, 1);
        }
    }

    private void playSoldSound(@NotNull Player player) {
        FileConfiguration config = Files.CONFIG.getFile();

        String sound = config.getString("Settings.Sold-Item-Sound", "UI_BUTTON_CLICK");

        if (sound.isEmpty()) return;

        player.playSound(player.getLocation(), Sound.valueOf(sound), 1, 1);
    }

    @EventHandler
    public void onInvClick(InventoryClickEvent e) {
        FileConfiguration config = Files.CONFIG.getFile();
        FileConfiguration data = Files.DATA.getFile();

        Player player = (Player) e.getWhoClicked();
        final Inventory inv = e.getClickedInventory();

        if (inv != null) {
            if (e.getView().getTitle().contains(Methods.color(config.getString("Settings.Categories")))) {
                e.setCancelled(true);
                int slot = e.getRawSlot();

                if (slot <= inv.getSize()) {
                    if (e.getCurrentItem() != null) {
                        ItemStack item = e.getCurrentItem();

                        if (item.hasItemMeta()) {
                            if (item.getItemMeta().hasDisplayName()) {
                                for (Category cat : Category.values()) {
                                    if (item.getItemMeta().getDisplayName().equals(Methods.color(config.getString("Settings.GUISettings.Category-Settings." + cat.getName() + ".Name")))) {
                                        openShop(player, cat, 1);

                                        playClick(player);

                                        return;
                                    }

                                    if (item.getItemMeta().getDisplayName().equals(Methods.color(config.getString("Settings.GUISettings.OtherSettings.Back.Name")))) {
                                        openShop(player, shopCategory.get(player.getUniqueId()), 1);

                                        playClick(player);

                                        return;
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (e.getView().getTitle().contains(Methods.color(config.getString("Settings.GUIName")))) {
                e.setCancelled(true);
                final int slot = e.getRawSlot();

                if (slot <= inv.getSize()) {
                    if (e.getCurrentItem() != null) {
                        final ItemStack item = e.getCurrentItem();

                        if (item.hasItemMeta()) {
                            if (item.getItemMeta().hasDisplayName()) {
                                if (item.getItemMeta().getDisplayName().equals(Methods.color(config.getString("Settings.GUISettings.OtherSettings.NextPage.Name")))) {
                                    Methods.updateAuction();

                                    int page = Integer.parseInt(e.getView().getTitle().split("#")[1]);

                                    openShop(player, shopCategory.get(player.getUniqueId()), page + 1);

                                    playClick(player);

                                    return;
                                }

                                if (item.getItemMeta().getDisplayName().equals(Methods.color(config.getString("Settings.GUISettings.OtherSettings.PreviousPage.Name")))) {
                                    Methods.updateAuction();

                                    int page = Integer.parseInt(e.getView().getTitle().split("#")[1]);

                                    if (page == 1) page++;

                                    openShop(player, shopCategory.get(player.getUniqueId()), page - 1);

                                    playClick(player);

                                    return;
                                }

                                if (item.getItemMeta().getDisplayName().equals(Methods.color(config.getString("Settings.GUISettings.OtherSettings.Refresh.Name")))) {
                                    Methods.updateAuction();

                                    int page = Integer.parseInt(e.getView().getTitle().split("#")[1]);

                                    openShop(player, shopCategory.get(player.getUniqueId()), page);

                                    playClick(player);

                                    return;
                                }

                                if (item.getItemMeta().getDisplayName().equals(Methods.color(config.getString("Settings.GUISettings.OtherSettings.ExpiredItems.Name")))) {
                                    openPlayersExpiredList(player, 1);

                                    playClick(player);

                                    return;
                                }

                                if (item.getItemMeta().getDisplayName().equals(Methods.color(config.getString("Settings.GUISettings.OtherSettings.SellingItems.Name")))) {
                                    openPlayersCurrentList(player, 1);

                                    playClick(player);

                                    return;
                                }

                                if (item.getItemMeta().getDisplayName().equals(Methods.color(config.getString("Settings.GUISettings.OtherSettings.Category1.Name")))) {
                                    openCategories(player);

                                    playClick(player);

                                    return;
                                }

                                if (item.getItemMeta().getDisplayName().equals(Methods.color(config.getString("Settings.GUISettings.OtherSettings.Category2.Name")))) {
                                    openCategories(player);

                                    playClick(player);

                                    return;
                                }

                                if (item.getItemMeta().getDisplayName().equals(Methods.color(config.getString("Settings.GUISettings.OtherSettings.Your-Item.Name")))) {
                                    return;
                                }

                                if (item.getItemMeta().getDisplayName().equals(Methods.color(config.getString("Settings.GUISettings.OtherSettings.Cant-Afford.Name")))) {
                                    return;
                                }
                            }

                            if (List.containsKey(player.getUniqueId())) {
                                if (List.get(player.getUniqueId()).size() >= slot) {
                                    int id = List.get(player.getUniqueId()).get(slot);
                                    boolean T = false;

                                    if (data.contains("Items")) {
                                        for (String i : data.getConfigurationSection("Items").getKeys(false)) {
                                            int ID = data.getInt("Items." + i + ".StoreID");

                                            if (id == ID) {
                                                if (player.hasPermission("crazyauction.admin") || player.hasPermission("crazyauction.force-end")) {
                                                    if (e.getAction() == InventoryAction.MOVE_TO_OTHER_INVENTORY) {
                                                        int num = 1;
                                                        for (; data.contains("OutOfTime." + num); num++);

                                                        String seller = data.getString("Items." + i + ".Seller");
                                                        Player sellerPlayer = Methods.getPlayer(seller);

                                                        if (Methods.isOnline(seller) && sellerPlayer != null) {
                                                            sellerPlayer.sendMessage(Messages.ADMIN_FORCE_CANCELLED_TO_PLAYER.getMessage(player));
                                                        }

                                                        AuctionCancelledEvent event = new AuctionCancelledEvent((sellerPlayer != null ? sellerPlayer : Methods.getOfflinePlayer(seller)), Methods.fromBase64(data.getString("Items." + i + ".Item")), Reasons.ADMIN_FORCE_CANCEL);
                                                        plugin.getServer().getPluginManager().callEvent(event);

                                                        data.set("OutOfTime." + num + ".Seller", data.getString("Items." + i + ".Seller"));
                                                        data.set("OutOfTime." + num + ".Full-Time", data.getLong("Items." + i + ".Full-Time"));
                                                        data.set("OutOfTime." + num + ".StoreID", data.getInt("Items." + i + ".StoreID"));
                                                        data.set("OutOfTime." + num + ".Item", data.getString("Items." + i + ".Item"));
                                                        data.set("Items." + i, null);

                                                        Files.DATA.saveFile();

                                                        player.sendMessage(Messages.ADMIN_FORCE_CANCELLED.getMessage(player));

                                                        playClick(player);

                                                        int page = Integer.parseInt(e.getView().getTitle().split("#")[1]);

                                                        openShop(player, shopCategory.get(player.getUniqueId()), page);

                                                        return;
                                                    }
                                                }

                                                if (data.getString("Items." + i + ".Seller").equalsIgnoreCase(player.getUniqueId().toString())) {
                                                    String itemName = config.getString("Settings.GUISettings.OtherSettings.Your-Item.Item");
                                                    String name = config.getString("Settings.GUISettings.OtherSettings.Your-Item.Name");

                                                    ItemBuilder itemBuilder = new ItemBuilder().setMaterial(itemName).setName(name).setAmount(1);

                                                    if (config.contains("Settings.GUISettings.OtherSettings.Your-Item.Lore")) {
                                                        itemBuilder.setLore(config.getStringList("Settings.GUISettings.OtherSettings.Your-Item.Lore"));
                                                    }

                                                    inv.setItem(slot, itemBuilder.build());

                                                    playClick(player);

                                                    plugin.getServer().getGlobalRegionScheduler().runDelayed(plugin, scheduledTask -> inv.setItem(slot, item), 3 * 20);

                                                    return;
                                                }

                                                long cost = data.getLong("Items." + i + ".Price");

                                                if (plugin.getSupport().getMoney(player) < cost) {
                                                    String itemName = config.getString("Settings.GUISettings.OtherSettings.Cant-Afford.Item");
                                                    String name = config.getString("Settings.GUISettings.OtherSettings.Cant-Afford.Name");

                                                    ItemBuilder itemBuilder = new ItemBuilder().setMaterial(itemName).setName(name).setAmount(1);

                                                    if (config.contains("Settings.GUISettings.OtherSettings.Cant-Afford.Lore")) {
                                                        itemBuilder.setLore(config.getStringList("Settings.GUISettings.OtherSettings.Cant-Afford.Lore"));
                                                    }

                                                    inv.setItem(slot, itemBuilder.build());
                                                    playClick(player);

                                                    plugin.getServer().getGlobalRegionScheduler().runDelayed(plugin, scheduledTask -> inv.setItem(slot, item), 3 * 20);

                                                    return;
                                                }
                                                playClick(player);

                                                openBuying(player, i);

                                                return;
                                            }
                                        }
                                    }

                                    if (!T) {
                                        playClick(player);

                                        openShop(player, shopCategory.get(player.getUniqueId()), 1);

                                        player.sendMessage(Messages.ITEM_DOESNT_EXIST.getMessage(player));

                                        return;
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (e.getView().getTitle().contains(Methods.color(config.getString("Settings.Buying-Item")))) {
                e.setCancelled(true);
                int slot = e.getRawSlot();

                if (slot <= inv.getSize()) {
                    if (e.getCurrentItem() != null) {
                        ItemStack item = e.getCurrentItem();

                        if (item.hasItemMeta()) {
                            if (item.getItemMeta().hasDisplayName()) {
                                if (item.getItemMeta().getDisplayName().equals(Methods.color(config.getString("Settings.GUISettings.OtherSettings.Confirm.Name")))) {
                                    String ID = IDs.get(player.getUniqueId());
                                    long cost = data.getLong("Items." + ID + ".Price");
                                    String seller = data.getString("Items." + ID + ".Seller");

                                    if (!data.contains("Items." + ID)) {
                                        playClick(player);

                                        openShop(player, shopCategory.get(player.getUniqueId()), 1);

                                        player.sendMessage(Messages.ITEM_DOESNT_EXIST.getMessage(player));

                                        return;
                                    }

                                    if (Methods.isInvFull(player)) {
                                        playClick(player);

                                        player.closeInventory();
                                        player.sendMessage(Messages.INVENTORY_FULL.getMessage(player));

                                        return;
                                    }

                                    final VaultSupport support = plugin.getSupport();

                                    Map<String, String> placeholders = new HashMap<>();

                                    if (support.getMoney(player) < cost) {
                                        playClick(player);

                                        player.closeInventory();

                                        placeholders.put("%Money_Needed%", (cost - plugin.getSupport().getMoney(player)) + "");
                                        placeholders.put("%money_needed%", (cost - plugin.getSupport().getMoney(player)) + "");

                                        player.sendMessage(Messages.NEED_MORE_MONEY.getMessage(player, placeholders));

                                        return;
                                    }

                                    ItemStack i = Methods.fromBase64(data.getString("Items." + ID + ".Item"));

                                    plugin.getServer().getPluginManager().callEvent(new AuctionBuyEvent(player, i, cost));

                                    if (!support.removeMoney(player, cost)) {
                                        playClick(player);

                                        player.closeInventory();

                                        placeholders.put("%Money_Needed%", (cost - support.getMoney(player)) + "");
                                        placeholders.put("%money_needed%", (cost - support.getMoney(player)) + "");

                                        player.sendMessage(Messages.NEED_MORE_MONEY.getMessage(player, placeholders));

                                        return;
                                    }

                                    support.addMoney(Methods.getOfflinePlayer(seller), cost);

                                    String price = Methods.getPrice(ID, false);

                                    placeholders.put("%Price%", price);
                                    placeholders.put("%price%", price);
                                    placeholders.put("%Player%", player.getName());
                                    placeholders.put("%player%", player.getName());

                                    player.sendMessage(Messages.BOUGHT_ITEM.getMessage(player, placeholders));

                                    //if (seller != null && Methods.isOnline(seller) && Methods.getPlayer(seller) != null) {
                                    final Player auctioneer = Methods.getPlayer(seller);

                                    if (auctioneer != null) {
                                        auctioneer.sendMessage(Messages.PLAYER_BOUGHT_ITEM.getMessage(player, placeholders));
                                        playSoldSound(auctioneer);
                                    }

                                    player.getInventory().addItem(i);

                                    data.set("Items." + ID, null);
                                    Files.DATA.saveFile();

                                    playClick(player);

                                    openShop(player, shopCategory.get(player.getUniqueId()), 1);

                                    return;
                                }

                                if (item.getItemMeta().getDisplayName().equals(Methods.color(config.getString("Settings.GUISettings.OtherSettings.Cancel.Name")))) {
                                    openShop(player, shopCategory.get(player.getUniqueId()), 1);

                                    playClick(player);

                                    return;
                                }
                            }
                        }
                    }
                }
            }

            if (e.getView().getTitle().contains(Methods.color(config.getString("Settings.Players-Current-Items")))) {
                e.setCancelled(true);

                int slot = e.getRawSlot();

                if (slot <= inv.getSize()) {
                    if (e.getCurrentItem() != null) {
                        ItemStack item = e.getCurrentItem();

                        if (item.hasItemMeta()) {
                            if (item.getItemMeta().hasDisplayName()) {
                                if (item.getItemMeta().getDisplayName().equals(Methods.color(config.getString("Settings.GUISettings.OtherSettings.Back.Name")))) {
                                    openShop(player, shopCategory.get(player.getUniqueId()), 1);

                                    playClick(player);

                                    return;
                                }
                            }

                            if (List.containsKey(player.getUniqueId())) {
                                if (List.get(player.getUniqueId()).size() >= slot) {
                                    int id = List.get(player.getUniqueId()).get(slot);
                                    boolean T = false;
                                    if (data.contains("Items")) {
                                        for (String i : data.getConfigurationSection("Items").getKeys(false)) {
                                            int ID = data.getInt("Items." + i + ".StoreID");
                                            if (id == ID) {
                                                AuctionCancelledEvent event = new AuctionCancelledEvent(player, Methods.fromBase64(data.getString("Items." + i + ".Item")), Reasons.PLAYER_FORCE_CANCEL);
                                                plugin.getServer().getPluginManager().callEvent(event);

                                                if (!Methods.isInvFull(player)) {
                                                    player.sendMessage(Messages.GOT_ITEM_BACK.getMessage(player));
                                                    ItemStack itemStack = Methods.fromBase64(data.getString("Items." + i + ".Item"));
                                                    player.getInventory().addItem(itemStack);
                                                    data.set("Items." + i, null);
                                                    Files.DATA.saveFile();
                                                } else {
                                                    player.sendMessage(Messages.INVENTORY_FULL.getMessage(player));
                                                }

                                                playClick(player);

                                                openPlayersCurrentList(player, 1);

                                                return;
                                            }
                                        }
                                    }

                                    if (!T) {
                                        playClick(player);

                                        openShop(player, shopCategory.get(player.getUniqueId()), 1);

                                        player.sendMessage(Messages.ITEM_DOESNT_EXIST.getMessage(player));

                                        return;
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (e.getView().getTitle().contains(Methods.color(config.getString("Settings.Expired-Items")))) {
                e.setCancelled(true);

                final int slot = e.getRawSlot();

                if (slot <= inv.getSize()) {
                    if (e.getCurrentItem() != null) {
                        final ItemStack item = e.getCurrentItem();

                        if (item.hasItemMeta()) {
                            if (item.getItemMeta().hasDisplayName()) {
                                if (item.getItemMeta().getDisplayName().equals(Methods.color(config.getString("Settings.GUISettings.OtherSettings.Back.Name")))) {
                                    Methods.updateAuction();

                                    playClick(player);

                                    openShop(player, shopCategory.get(player.getUniqueId()), 1);

                                    return;
                                }

                                if (item.getItemMeta().getDisplayName().equals(Methods.color(config.getString("Settings.GUISettings.OtherSettings.PreviousPage.Name")))) {
                                    Methods.updateAuction();

                                    int page = Integer.parseInt(e.getView().getTitle().split("#")[1]);

                                    if (page == 1) page++;

                                    playClick(player);

                                    openPlayersExpiredList(player, (page - 1));

                                    return;
                                }

                                if (item.getItemMeta().getDisplayName().equals(Methods.color(config.getString("Settings.GUISettings.OtherSettings.Return.Name")))) {
                                    Methods.updateAuction();

                                    int page = Integer.parseInt(e.getView().getTitle().split("#")[1]);

                                    if (data.contains("OutOfTime")) {
                                        for (String i : data.getConfigurationSection("OutOfTime").getKeys(false)) {
                                            if (data.getString("OutOfTime." + i + ".Seller").equalsIgnoreCase(player.getUniqueId().toString())) {
                                                if (Methods.isInvFull(player)) {
                                                    player.sendMessage(Messages.INVENTORY_FULL.getMessage(player));

                                                    break;
                                                } else {
                                                    player.getInventory().addItem(Methods.fromBase64(data.getString("OutOfTime." + i + ".Item")));

                                                    data.set("OutOfTime." + i, null);
                                                }
                                            }
                                        }
                                    }

                                    player.sendMessage(Messages.GOT_ITEM_BACK.getMessage(player));

                                    Files.DATA.saveFile();

                                    playClick(player);

                                    openPlayersExpiredList(player, page);

                                    return;
                                }

                                if (item.getItemMeta().getDisplayName().equals(Methods.color(config.getString("Settings.GUISettings.OtherSettings.NextPage.Name")))) {
                                    Methods.updateAuction();

                                    int page = Integer.parseInt(e.getView().getTitle().split("#")[1]);

                                    playClick(player);

                                    openPlayersExpiredList(player, (page + 1));

                                    return;
                                }
                            }

                            if (List.containsKey(player.getUniqueId())) {
                                if (List.get(player.getUniqueId()).size() >= slot) {
                                    int id = List.get(player.getUniqueId()).get(slot);

                                    boolean T = false;

                                    if (data.contains("OutOfTime")) {
                                        for (String i : data.getConfigurationSection("OutOfTime").getKeys(false)) {
                                            int ID = data.getInt("OutOfTime." + i + ".StoreID");

                                            if (id == ID) {
                                                if (!Methods.isInvFull(player)) {
                                                    player.sendMessage(Messages.GOT_ITEM_BACK.getMessage(player));

                                                    player.getInventory().addItem(Methods.fromBase64(data.getString("OutOfTime." + i + ".Item")));

                                                    data.set("OutOfTime." + i, null);

                                                    Files.DATA.saveFile();

                                                    playClick(player);

                                                    openPlayersExpiredList(player, 1);
                                                } else {
                                                    player.sendMessage(Messages.INVENTORY_FULL.getMessage(player));
                                                }

                                                return;
                                            }
                                        }
                                    }

                                    if (!T) {
                                        playClick(player);

                                        openShop(player, shopCategory.get(player.getUniqueId()), 1);

                                        player.sendMessage(Messages.ITEM_DOESNT_EXIST.getMessage(player));
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}