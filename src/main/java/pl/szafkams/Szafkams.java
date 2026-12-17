package pl.szafkams;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.util.List;

public final class Szafkams extends JavaPlugin {
    private DataManager data;
    private YamlConfiguration messages;
    private final CostumeRegistry costumes = new CostumeRegistry();
    private ShardManager shards;
    private WardrobeService service;
    private BukkitTask task;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        if (!new File(getDataFolder(), "messages.yml").exists()) saveResource("messages.yml", false);
        data = new DataManager(this);
        shards = new ShardManager(this);
        service = new WardrobeService(this);
        reloadAll();

        Commands cmds = new Commands(this);
        getCommand("szafa").setExecutor(cmds);
        getCommand("aszafa").setExecutor(cmds);
        getCommand("aszafa").setTabCompleter(cmds);
        getServer().getPluginManager().registerEvents(new GuiListener(this), this);

        // Co sekundę: wygaszanie kostiumów online graczy + odświeżanie otwartych GUI.
        task = Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (var p : Bukkit.getOnlinePlayers()) {
                service.checkExpiry(p);
                if (p.getOpenInventory().getTopInventory().getHolder() instanceof WardrobeGui gui) gui.render();
            }
        }, 20L, 20L);
    }

    @Override
    public void onDisable() {
        if (task != null) task.cancel();
    }

    public void reloadAll() {
        reloadConfig();
        messages = YamlConfiguration.loadConfiguration(new File(getDataFolder(), "messages.yml"));
        costumes.load(getConfig(), getLogger());
        shards.load();
    }

    public DataManager data() { return data; }
    public CostumeRegistry costumes() { return costumes; }
    public ShardManager shards() { return shards; }
    public WardrobeService service() { return service; }

    public Component legacy(String s) {
        return LegacyComponentSerializer.legacyAmpersand().deserialize(s)
                .decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    /** Podmienia pary {klucz} -> wartość. */
    public static String fmt(String s, Object... kv) {
        for (int i = 0; i + 1 < kv.length; i += 2) {
            s = s.replace("{" + kv[i] + "}", String.valueOf(kv[i + 1]));
        }
        return s;
    }

    public void send(CommandSender to, String key, Object... kv) {
        String prefix = messages.getString("prefix", "");
        List<String> lines = messages.isList(key) ? messages.getStringList(key)
                : List.of(messages.getString(key, "&cBrak wiadomości: " + key));
        for (String l : lines) {
            boolean usageLine = messages.isList(key);
            to.sendMessage(legacy((usageLine ? "" : prefix) + fmt(l, kv)));
        }
    }

    public ItemStack simpleItem(Material mat, String name, List<String> lore) {
        ItemStack it = new ItemStack(mat);
        ItemMeta m = it.getItemMeta();
        m.displayName(legacy(name));
        if (lore != null && !lore.isEmpty()) m.lore(lore.stream().map(this::legacy).toList());
        it.setItemMeta(m);
        return it;
    }
}
