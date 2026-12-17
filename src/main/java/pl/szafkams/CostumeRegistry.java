package pl.szafkams;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class CostumeRegistry {
    private final Map<String, Costume> costumes = new LinkedHashMap<>();

    public void load(FileConfiguration cfg, java.util.logging.Logger log) {
        costumes.clear();
        ConfigurationSection sec = cfg.getConfigurationSection("costumes");
        if (sec == null) return;
        for (String key : sec.getKeys(false)) {
            ConfigurationSection c = sec.getConfigurationSection(key);
            if (c == null) continue;
            String id = key.toLowerCase();
            Material mat = Material.matchMaterial(c.getString("material", "LEATHER_CHESTPLATE"));
            if (mat == null || mat.isAir() || !mat.isItem()) {
                log.warning("Kostium '" + key + "': nieprawidłowy materiał, używam LEATHER_CHESTPLATE.");
                mat = Material.LEATHER_CHESTPLATE;
            }
            List<String> lore = c.getStringList("description");
            costumes.put(id, new Costume(id, c.getString("name", "&f" + key), mat, lore));
        }
    }

    public Costume get(String id) {
        return id == null ? null : costumes.get(id.toLowerCase());
    }

    public Collection<Costume> all() {
        return costumes.values();
    }
}
