package com.badbones69.crazyauction.api;

import com.badbones69.crazyauction.Methods;
import com.badbones69.crazyauction.api.FileManager.Files;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import java.util.ArrayList;

public class CrazyManager {
    public void unload() {
        Files.DATA.saveFile();
    }
    
    public ArrayList<ItemStack> getItems(Player player) {
        FileConfiguration data = Files.DATA.getFile();
        ArrayList<ItemStack> items = new ArrayList<>();

        if (data.contains("Items")) {
            for (String i : data.getConfigurationSection("Items").getKeys(false)) {
                if (data.getString("Items." + i + ".Seller").equalsIgnoreCase(player.getUniqueId().toString())) {
                    items.add(Methods.fromBase64(data.getString("Items." + i + ".Item")));
                }
            }
        }

        return items;
    }
}