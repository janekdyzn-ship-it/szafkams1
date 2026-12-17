package pl.szafkams;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Odłamek. Prawdziwy odłamek ma w PersistentDataContainer tajny token zapisany w shard.yml,
 * więc zwykły przedmiot (nawet identyczny z wyglądu) nie zostanie uznany za odłamek.
 */
public final class ShardManager {
    private final Szafkams plugin;
    private final NamespacedKey key;
    private final File file;
    private String token;
    private ItemStack custom;

    public ShardManager(Szafkams plugin) {
        this.plugin = plugin;
        this.key = new NamespacedKey(plugin, "odlamek");
        this.file = new File(plugin.getDataFolder(), "shard.yml");
    }

    public void load() {
        YamlConfiguration yc = YamlConfiguration.loadConfiguration(file);
        token = yc.getString("token");
        custom = yc.getItemStack("item");
        if (token == null || token.isEmpty()) {
            token = UUID.randomUUID().toString();
            save();
        }
    }

    private void save() {
        YamlConfiguration yc = new YamlConfiguration();
        yc.set("token", token);
        yc.set("item", custom);
        try {
            yc.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Nie udało się zapisać shard.yml: " + e.getMessage());
        }
    }

    public void setItem(ItemStack held) {
        ItemStack c = held.clone();
        c.setAmount(1);
        ItemMeta m = c.getItemMeta();
        if (m != null) {
            m.getPersistentDataContainer().remove(key);
            c.setItemMeta(m);
        }
        custom = c;
        save();
    }

    public long extendMillis() {
        long ms = TimeUtil.parse(plugin.getConfig().getString("shard.extend-time", "7d"));
        return ms > 0 ? ms : 7L * 86_400_000L;
    }

    public ItemStack create(int amount) {
        ItemStack item;
        if (custom != null) {
            item = custom.clone();
        } else {
            Material mat = Material.matchMaterial(plugin.getConfig().getString("shard.material", "PRISMARINE_SHARD"));
            if (mat == null || mat.isAir() || !mat.isItem()) mat = Material.PRISMARINE_SHARD;
            item = new ItemStack(mat);
            ItemMeta m = item.getItemMeta();
            m.displayName(plugin.legacy(plugin.getConfig().getString("shard.name", "&bOdłamek")));
            List<Component> lore = new ArrayList<>();
            String time = TimeUtil.format(extendMillis());
            for (String l : plugin.getConfig().getStringList("shard.lore")) {
                lore.add(plugin.legacy(l.replace("{time}", time)));
            }
            m.lore(lore);
            if (plugin.getConfig().getBoolean("shard.glow", true)) m.setEnchantmentGlintOverride(true);
            item.setItemMeta(m);
        }
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, token);
        item.setItemMeta(meta);
        item.setAmount(Math.max(1, amount));
        return item;
    }

    public boolean isShard(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return false;
        String t = item.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.STRING);
        return t != null && t.equals(token);
    }
}
