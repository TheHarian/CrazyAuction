package com.badbones69.crazyauction;

import com.badbones69.crazyauction.api.CrazyManager;
import com.badbones69.crazyauction.api.FileManager;
import com.badbones69.crazyauction.api.enums.Messages;
import com.badbones69.crazyauction.commands.AuctionCommand;
import com.badbones69.crazyauction.commands.AuctionTab;
import com.badbones69.crazyauction.controllers.GuiListener;
import com.badbones69.crazyauction.controllers.MarcoListener;
import com.badbones69.crazyauction.currency.VaultSupport;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import java.util.Base64;

public class CrazyAuction extends JavaPlugin {

    @NotNull
    public static CrazyAuction get() {
        return JavaPlugin.getPlugin(CrazyAuction.class);
    }

    private ScheduledTask scheduledTask;
    private FileManager fileManager;
    private CrazyManager crazyManager;

    private VaultSupport support;

    @Override
    public void onEnable() {
        if (!getServer().getPluginManager().isPluginEnabled("Vault")) {
            getLogger().severe("Vault was not found so the plugin will now disable.");

            getServer().getPluginManager().disablePlugin(this);

            return;
        }

        this.fileManager = new FileManager();
        this.crazyManager = new CrazyManager();
        this.fileManager.setup();

        FileConfiguration configuration = FileManager.Files.DATA.getFile();

        if (configuration.contains("OutOfTime")) {
            for (String key : configuration.getConfigurationSection("OutOfTime").getKeys(false)) {
                final ItemStack itemStack = configuration.getItemStack("OutOfTime." + key + ".Item");

                if (itemStack != null) {
                    configuration.set("OutOfTime." + key + ".Item", Base64.getEncoder().encodeToString(itemStack.serializeAsBytes()));

                    FileManager.Files.DATA.saveFile();
                }

                final String uuid = configuration.getString("OutOfTime." + key + ".Seller");

                if (uuid != null) {
                    OfflinePlayer player = Methods.getOfflinePlayer(uuid);

                    configuration.set("OutOfTime." + key + ".Seller", player.getUniqueId().toString());

                    FileManager.Files.DATA.saveFile();
                }
            }
        }

        if (configuration.contains("Items")) {
            for (String key : configuration.getConfigurationSection("Items").getKeys(false)) {
                final ItemStack itemStack = configuration.getItemStack("Items." + key + ".Item");

                if (itemStack != null) {
                    configuration.set("Items." + key + ".Item", Base64.getEncoder().encodeToString(itemStack.serializeAsBytes()));

                    FileManager.Files.DATA.saveFile();
                }

                final String uuid = configuration.getString("Items." + key + ".Seller");

                if (uuid != null) {
                    OfflinePlayer player = Methods.getOfflinePlayer(uuid);

                    if (!uuid.equals(player.getUniqueId().toString())) {
                        configuration.set("Items." + key + ".Seller", player.getUniqueId().toString());

                        FileManager.Files.DATA.saveFile();
                    }
                }
            }
        }

        getServer().getPluginManager().registerEvents(new GuiListener(), this);
        getServer().getPluginManager().registerEvents(new MarcoListener(), this);

        registerCommand(getCommand("crazyauction"), new AuctionTab(), new AuctionCommand());

        this.support = new VaultSupport();
        this.support.setupEconomy();

        this.scheduledTask = getServer().getGlobalRegionScheduler().runAtFixedRate(this, scheduledTask -> Methods.updateAuction(),1L, 5000L);

        Messages.addMissingMessages();
    }

    private void registerCommand(PluginCommand pluginCommand, TabCompleter tabCompleter, CommandExecutor commandExecutor) {
        if (pluginCommand != null) {
            pluginCommand.setExecutor(commandExecutor);

            if (tabCompleter != null) pluginCommand.setTabCompleter(tabCompleter);
        }
    }

    @Override
    public void onDisable() {
        if (this.scheduledTask != null) this.scheduledTask.cancel();
        if (this.crazyManager != null) this.crazyManager.unload();
    }

    public final VaultSupport getSupport() {
        return this.support;
    }

    public final CrazyManager getCrazyManager() {
        return this.crazyManager;
    }

    @NotNull
    public final FileManager getFileManager() {
        return this.fileManager;
    }

    public boolean isLogging() {
        return true;
    }
}