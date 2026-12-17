package pl.szafkams;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Trwały zapis danych graczy: data/<uuid>.yml, zapis atomowy (plik tymczasowy + move). */
public final class DataManager {
    private final Szafkams plugin;
    private final File dir;
    private final Map<UUID, PlayerData> cache = new ConcurrentHashMap<>();

    public DataManager(Szafkams plugin) {
        this.plugin = plugin;
        this.dir = new File(plugin.getDataFolder(), "data");
        if (!dir.exists() && !dir.mkdirs()) {
            plugin.getLogger().warning("Nie udało się utworzyć folderu data.");
        }
    }

    public PlayerData get(UUID uuid) {
        return cache.computeIfAbsent(uuid, this::load);
    }

    public void unload(UUID uuid) {
        cache.remove(uuid);
    }

    public void unloadIfOffline(UUID uuid) {
        if (Bukkit.getPlayer(uuid) == null) cache.remove(uuid);
    }

    private PlayerData load(UUID uuid) {
        PlayerData d = new PlayerData(uuid);
        File f = new File(dir, uuid + ".yml");
        if (!f.exists()) return d;
        YamlConfiguration yc = new YamlConfiguration();
        try {
            yc.load(f);
        } catch (IOException | InvalidConfigurationException e) {
            File bak = new File(dir, uuid + ".yml.corrupt-" + System.currentTimeMillis());
            plugin.getLogger().warning("Uszkodzony plik danych " + f.getName() + " - kopia: " + bak.getName());
            //noinspection ResultOfMethodCallIgnored
            f.renameTo(bak);
            return d;
        }
        ConfigurationSection sec = yc.getConfigurationSection("costumes");
        if (sec != null) {
            for (String id : sec.getKeys(false)) {
                long exp = sec.getLong(id, 0L);
                if (exp > 0) d.costumes.put(id, exp);
            }
        }
        d.active = yc.getString("active");
        if (d.active != null && !d.costumes.containsKey(d.active)) d.active = null;
        return d;
    }

    public synchronized void save(PlayerData d) {
        YamlConfiguration yc = new YamlConfiguration();
        for (Map.Entry<String, Long> e : d.costumes.entrySet()) {
            yc.set("costumes." + e.getKey(), e.getValue());
        }
        yc.set("active", d.active);
        Path target = new File(dir, d.uuid + ".yml").toPath();
        Path tmp = new File(dir, d.uuid + ".yml.tmp").toPath();
        try {
            Files.writeString(tmp, yc.saveToString(), StandardCharsets.UTF_8);
            try {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            plugin.getLogger().severe("Nie udało się zapisać danych " + d.uuid + ": " + e.getMessage());
        }
    }
}
