package pl.szafkams;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

public final class Commands implements CommandExecutor, TabCompleter {
    private final Szafkams plugin;

    public Commands(Szafkams plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (cmd.getName().equalsIgnoreCase("szafa")) {
            if (!(sender instanceof Player p)) {
                plugin.send(sender, "player-only");
                return true;
            }
            new WardrobeGui(plugin, p).open();
            return true;
        }
        if (!sender.hasPermission("szafkams.admin")) {
            plugin.send(sender, "no-permission");
            return true;
        }
        if (args.length == 0) {
            plugin.send(sender, "usage-admin");
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "dajkostium" -> giveCostume(sender, args);
            case "dajodlamek" -> giveShard(sender, args);
            case "ustawodlamek" -> setShard(sender);
            case "reload" -> {
                plugin.reloadAll();
                plugin.send(sender, "reloaded");
            }
            default -> plugin.send(sender, "usage-admin");
        }
        return true;
    }

    private OfflinePlayer resolve(String name) {
        Player on = Bukkit.getPlayerExact(name);
        if (on != null) return on;
        OfflinePlayer off = Bukkit.getOfflinePlayerIfCached(name);
        return off;
    }

    private void giveCostume(CommandSender sender, String[] args) {
        if (args.length < 3) {
            plugin.send(sender, "usage-dajkostium");
            return;
        }
        Costume c = plugin.costumes().get(args[1]);
        if (c == null) {
            plugin.send(sender, "unknown-costume", "costume", args[1]);
            return;
        }
        long ms = TimeUtil.parse(args[2]);
        if (ms <= 0) {
            plugin.send(sender, "bad-time");
            return;
        }
        OfflinePlayer target;
        if (args.length >= 4) {
            target = resolve(args[3]);
            if (target == null) {
                plugin.send(sender, "player-not-found", "player", args[3]);
                return;
            }
        } else if (sender instanceof Player p) {
            target = p;
        } else {
            plugin.send(sender, "usage-dajkostium");
            return;
        }
        plugin.service().grant(target.getUniqueId(), c.id(), ms);
        String cname = WardrobeService.stripColors(c.name());
        String tname = target.getName() != null ? target.getName() : args.length >= 4 ? args[3] : "?";
        plugin.send(sender, "costume-given", "player", tname, "costume", cname, "time", TimeUtil.format(ms));
        if (target instanceof Player online) {
            plugin.send(online, "costume-received", "costume", cname, "time", TimeUtil.format(ms));
        }
    }

    private void giveShard(CommandSender sender, String[] args) {
        Player target;
        if (args.length >= 2) {
            target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                plugin.send(sender, "player-offline", "player", args[1]);
                return;
            }
        } else if (sender instanceof Player p) {
            target = p;
        } else {
            plugin.send(sender, "usage-admin");
            return;
        }
        int amount = 1;
        if (args.length >= 3) {
            try {
                amount = Integer.parseInt(args[2]);
            } catch (NumberFormatException ex) {
                plugin.send(sender, "usage-admin");
                return;
            }
        }
        amount = Math.max(1, Math.min(amount, 2304));
        ItemStack shard = plugin.shards().create(1);
        int max = Math.max(1, shard.getMaxStackSize());
        int left = amount;
        while (left > 0) {
            ItemStack part = shard.clone();
            part.setAmount(Math.min(max, left));
            left -= part.getAmount();
            HashMap<Integer, ItemStack> over = target.getInventory().addItem(part);
            for (ItemStack rest : over.values()) {
                target.getWorld().dropItemNaturally(target.getLocation(), rest);
            }
        }
        plugin.send(sender, "shard-given", "player", target.getName(), "amount", amount);
        if (sender != target) plugin.send(target, "shard-received", "amount", amount);
    }

    private void setShard(CommandSender sender) {
        if (!(sender instanceof Player p)) {
            plugin.send(sender, "player-only");
            return;
        }
        ItemStack held = p.getInventory().getItemInMainHand();
        if (held.getType().isAir()) {
            plugin.send(sender, "hold-item");
            return;
        }
        plugin.shards().setItem(held);
        plugin.send(sender, "shard-set");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String label, String[] args) {
        List<String> out = new ArrayList<>();
        if (!sender.hasPermission("szafkams.admin")) return out;
        String cur = args[args.length - 1].toLowerCase(Locale.ROOT);
        List<String> options = new ArrayList<>();
        if (args.length == 1) {
            options.addAll(List.of("dajkostium", "dajodlamek", "ustawodlamek", "reload"));
        } else {
            String sub = args[0].toLowerCase(Locale.ROOT);
            if (sub.equals("dajkostium")) {
                if (args.length == 2) plugin.costumes().all().forEach(c -> options.add(c.id()));
                else if (args.length == 3) options.addAll(List.of("1d", "7d", "30d", "12h"));
                else if (args.length == 4) Bukkit.getOnlinePlayers().forEach(p -> options.add(p.getName()));
            } else if (sub.equals("dajodlamek")) {
                if (args.length == 2) Bukkit.getOnlinePlayers().forEach(p -> options.add(p.getName()));
                else if (args.length == 3) options.addAll(List.of("1", "5", "16", "64"));
            }
        }
        for (String o : options) if (o.toLowerCase(Locale.ROOT).startsWith(cur)) out.add(o);
        return out;
    }
}
