package com.badbones69.crazyauction.commands;

import com.badbones69.crazyauction.CrazyAuction;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class AuctionTab implements TabCompleter {

    private final CrazyAuction plugin = CrazyAuction.get();

    public List<String> complete(CommandSender sender, String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) { // /voucher
            if (hasPermission(sender, "access")) {
                completions.add("help");
                completions.add("collect");
                completions.add("expired");
                completions.add("listed");
            }

            if (hasPermission(sender, "admin")) completions.add("reload");
            if (hasPermission(sender, "force-end-all")) completions.add("force_end_all");
            if (hasPermission(sender, "view")) completions.add("view");
            if (hasPermission(sender, "sell")) completions.add("sell");

            return StringUtil.copyPartialMatches(args[0], completions, new ArrayList<>());
        } else if (args.length == 2) { // /crazyauction arg0
            switch (args[0].toLowerCase()) {
                case "sell" -> completions.addAll(Arrays.asList("50", "100", "250", "500", "1000", "2500", "5000", "10000"));
                case "view" -> completions.addAll(this.plugin.getServer().getOnlinePlayers().stream().map(Player::getName).toList());
            }

            return StringUtil.copyPartialMatches(args[1], completions, new ArrayList<>());
        } else if (args.length == 3) { // /crazyauction arg0 arg1
            if (args[0].equalsIgnoreCase("sell")) {
                completions.addAll(Arrays.asList("1", "2", "4", "8", "10", "20", "40", "64"));
            }

            return StringUtil.copyPartialMatches(args[2], completions, new ArrayList<>());
        }

        return new ArrayList<>();
    }
    
    private boolean hasPermission(CommandSender sender, String node) {
        return sender.hasPermission("crazyauction." + node) || sender.hasPermission("crazyauction.admin.*");
    }

    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        return filter(complete(sender, args), args);
    }

    private List<String> filter(List<String> list, String[] args) {
        if (list == null) return null;
        String last = args[args.length - 1];
        List<String> result = new ArrayList<>();
        for (String arg : list) {
            if (arg.toLowerCase().startsWith(last.toLowerCase())) result.add(arg);
        }
        return result;
    }
}