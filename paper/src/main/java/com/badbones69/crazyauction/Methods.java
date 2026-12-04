package com.badbones69.crazyauction;

import com.badbones69.crazyauction.api.FileManager.Files;
import com.badbones69.crazyauction.api.enums.Messages;
import com.badbones69.crazyauction.api.events.AuctionExpireEvent;
import org.bukkit.*;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Methods {

    private final static CrazyAuction plugin = CrazyAuction.get();

    private final static Pattern HEX_PATTERN = Pattern.compile("#[a-fA-F0-9]{6}");

    private static final Pattern UUID_PATTERN = Pattern.compile("[a-f0-9]{8}(?:-[a-f0-9]{4}){4}[a-f0-9]{8}");


    public static String color(String message) {
        Matcher matcher = HEX_PATTERN.matcher(message.replace("&#", "#"));
        StringBuilder buffer = new StringBuilder();

        while (matcher.find()) {
            matcher.appendReplacement(buffer, net.md_5.bungee.api.ChatColor.of(matcher.group()).toString());
        }

        return ChatColor.translateAlternateColorCodes('&', matcher.appendTail(buffer).toString());
    }
    
    public static String getPrefix() {
        return color(Files.CONFIG.getFile().getString("Settings.Prefix", ""));
    }
    
    public static String getPrefix(String msg) {
        return color(Files.CONFIG.getFile().getString("Settings.Prefix", "") + msg);
    }

    public static ItemStack getItemInHand(Player player) {
        return player.getInventory().getItemInMainHand();
    }

    public static void setItemInHand(Player player, ItemStack item) {
        player.getInventory().setItemInMainHand(item);
    }
    
    public static boolean isInt(String s) {
        try {
            Integer.parseInt(s);
        } catch (NumberFormatException nfe) {
            return false;
        }

        return true;
    }
    
    public static boolean isLong(String s) {
        try {
            Long.parseLong(s);
        } catch (NumberFormatException nfe) {
            return false;
        }

        return true;
    }

    public static Player getPlayer(String uuid) {
        try {
            return plugin.getServer().getPlayer(UUID.fromString(uuid));
        } catch (Exception e) {
            return null;
        }
    }

    public static String toBase64(final ItemStack itemStack) {
        return Base64.getEncoder().encodeToString(itemStack.serializeAsBytes());
    }

    public static @NotNull ItemStack fromBase64(final String base64) {
        return ItemStack.deserializeBytes(Base64.getDecoder().decode(base64));
    }

    public static OfflinePlayer getOfflinePlayer(String uuid) {
        return plugin.getServer().getOfflinePlayer(UUID.fromString(uuid));
    }

    public static boolean isUUID(String uuid) {
        return UUID_PATTERN.matcher(uuid).find();
    }

    public static boolean isOnline(String uuid) {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (player.getUniqueId().toString().equals(uuid)) {
                return true;
            }
        }

        return false;
    }
    
    public static boolean isOnline(String name, CommandSender p) {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (player.getName().equalsIgnoreCase(name)) {
                return true;
            }
        }

        p.sendMessage(Messages.NOT_ONLINE.getMessage(p));
        return false;
    }
    
    public static boolean hasPermission(Player player, String perm) {
        if (!player.hasPermission("crazyauction." + perm)) {
            player.sendMessage(Messages.NO_PERMISSION.getMessage(player));

            return false;
        }

        return true;
    }
    
    public static boolean hasPermission(CommandSender sender, String perm) {
        if (sender instanceof Player player) {
            if (!player.hasPermission("crazyauction." + perm)) {
                player.sendMessage(Messages.NO_PERMISSION.getMessage(player));

                return false;
            }

            return true;
        }

        return true;
    }
    
    public static List<ItemStack> getPage(List<ItemStack> list, Integer page) {
        List<ItemStack> items = new ArrayList<>();

        if (page <= 0) page = 1;

        int max = 45;
        int index = page * max - max;
        int endIndex = index >= list.size() ? list.size() - 1 : index + max;

        for (; index < endIndex; index++) {
            if (index < list.size()) items.add(list.get(index));
        }

        for (; items.size() == 0; page--) {
            if (page <= 0) break;
            index = page * max - max;
            endIndex = index >= list.size() ? list.size() - 1 : index + max;
            for (; index < endIndex; index++) {
                if (index < list.size()) items.add(list.get(index));
            }
        }

        return items;
    }
    
    public static List<Integer> getPageInts(List<Integer> list, Integer page) {
        List<Integer> items = new ArrayList<>();

        if (page <= 0) page = 1;

        int max = 45;
        int index = page * max - max;
        int endIndex = index >= list.size() ? list.size() - 1 : index + max;

        for (; index < endIndex; index++) {
            if (index < list.size()) items.add(list.get(index));
        }

        for (; items.isEmpty(); page--) {
            if (page <= 0) break;

            index = page * max - max;
            endIndex = index >= list.size() ? list.size() - 1 : index + max;

            for (; index < endIndex; index++) {
                if (index < list.size()) items.add(list.get(index));
            }
        }

        return items;
    }
    
    public static int getMaxPage(List<ItemStack> list) {
        int maxPage = 1;
        int amount = list.size();

        for (; amount > 45; amount -= 45, maxPage++) ;

        return maxPage;
    }
    
    public static String convertToTime(long time) {
        Calendar C = Calendar.getInstance();
        Calendar cal = Calendar.getInstance();

        cal.setTimeInMillis(time);

        int total = ((int) (cal.getTimeInMillis() / 1000) - (int) (C.getTimeInMillis() / 1000));
        int D = 0;
        int H = 0;
        int M = 0;
        int S = 0;

        for (; total > 86400; total -= 86400, D++) ;
        for (; total > 3600; total -= 3600, H++) ;
        for (; total > 60; total -= 60, M++) ;

        S += total;

        return D + "д " + H + "ч " + M + "м " + S + "с ";
    }
    
    public static long convertToMill(String time) {
        Calendar cal = Calendar.getInstance();

        for (String i : time.split(" ")) {
            if (i.contains("D") || i.contains("d")) {
                cal.add(Calendar.DATE, Integer.parseInt(i.replace("D", "").replace("d", "")));
            }

            if (i.contains("H") || i.contains("h")) {
                cal.add(Calendar.HOUR, Integer.parseInt(i.replace("H", "").replace("h", "")));
            }

            if (i.contains("M") || i.contains("m")) {
                cal.add(Calendar.MINUTE, Integer.parseInt(i.replace("M", "").replace("m", "")));
            }

            if (i.contains("S") || i.contains("s")) {
                cal.add(Calendar.SECOND, Integer.parseInt(i.replace("S", "").replace("s", "")));
            }
        }

        return cal.getTimeInMillis();
    }
    
    public static boolean isInvFull(Player player) {
        return player.getInventory().firstEmpty() == -1;
    }
    
    public static void updateAuction() {
        FileConfiguration data = Files.DATA.getFile();

        Calendar cal = Calendar.getInstance();
        Calendar expireTime = Calendar.getInstance();
        Calendar fullExpireTime = Calendar.getInstance();

        boolean shouldSave = false;

        if (data.contains("OutOfTime")) {
            for (String i : data.getConfigurationSection("OutOfTime").getKeys(false)) {
                fullExpireTime.setTimeInMillis(data.getLong("OutOfTime." + i + ".Full-Time"));

                if (cal.after(fullExpireTime)) {
                    data.set("OutOfTime." + i, null);

                    shouldSave = true;
                }
            }
        }

        if (data.contains("Items")) {
            for (String i : data.getConfigurationSection("Items").getKeys(false)) {
                expireTime.setTimeInMillis(data.getLong("Items." + i + ".Time-Till-Expire"));
                fullExpireTime.setTimeInMillis(data.getLong("Items." + i + ".Full-Time"));

                if (cal.after(expireTime)) {
                    int num = 1;

                    for (; data.contains("OutOfTime." + num); num++) ;

                    String seller = data.getString("Items." + i + ".Seller");
                    Player player = getPlayer(seller);

                    if (isOnline(seller) && player != null) {
                        player.sendMessage(Messages.ITEM_HAS_EXPIRED.getMessage(player));
                    }

                    AuctionExpireEvent event = new AuctionExpireEvent(player, Methods.fromBase64(data.getString("Items." + i + ".Item")));
                    plugin.getServer().getPluginManager().callEvent(event);

                    data.set("OutOfTime." + num + ".Seller", data.getString("Items." + i + ".Seller"));
                    data.set("OutOfTime." + num + ".Full-Time", fullExpireTime.getTimeInMillis());
                    data.set("OutOfTime." + num + ".StoreID", data.getInt("Items." + i + ".StoreID"));
                    data.set("OutOfTime." + num + ".Item", data.getString("Items." + i + ".Item"));

                    data.set("Items." + i, null);
                    shouldSave = true;
                }
            }
        }

        if (shouldSave) Files.DATA.saveFile();
    }
    
    public static String getPrice(String ID, Boolean Expired) {
        long price = 0L;

        FileConfiguration configuration = Files.DATA.getFile();

        if (Expired) {
            if (configuration.contains("OutOfTime." + ID + ".Price")) {
                price = configuration.getLong("OutOfTime." + ID + ".Price");
            }
        } else {
            if (configuration.contains("Items." + ID + ".Price")) {
                price = configuration.getLong("Items." + ID + ".Price");
            }
        }

        return String.valueOf(price);
    }
}