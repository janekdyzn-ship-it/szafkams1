package pl.szafkams;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.UUID;

/** Logika garderoby: nadawanie, zakładanie, wygasanie, przedłużanie. Wszystko na głównym wątku. */
public final class WardrobeService {
    private final Szafkams plugin;

    public WardrobeService(Szafkams plugin) {
        this.plugin = plugin;
    }

    public static boolean expired(long exp) {
        return exp <= System.currentTimeMillis();
    }

    public void grant(UUID uuid, String id, long ms) {
        PlayerData d = plugin.data().get(uuid);
        long now = System.currentTimeMillis();
        Long cur = d.costumes.get(id);
        long base = (cur != null && cur > now) ? cur : now;
        d.costumes.put(id, base + ms);
        plugin.data().save(d);
        plugin.data().unloadIfOffline(uuid);
    }

    private String nameOf(String id) {
        Costume c = plugin.costumes().get(id);
        return c == null ? id : stripColors(c.name());
    }

    public static String stripColors(String s) {
        return s.replaceAll("&[0-9a-fk-orA-FK-OR]", "");
    }

    public void toggle(Player p, String id) {
        PlayerData d = plugin.data().get(p.getUniqueId());
        Long exp = d.costumes.get(id);
        if (exp == null || plugin.costumes().get(id) == null) {
            plugin.send(p, "not-owned");
            return;
        }
        if (expired(exp)) {
            if (id.equals(d.active)) {
                d.active = null;
                plugin.data().save(d);
            }
            plugin.send(p, "costume-expired");
            return;
        }
        if (id.equals(d.active)) {
            d.active = null;
            plugin.data().save(d);
            plugin.send(p, "costume-deactivated", "costume", nameOf(id));
        } else {
            d.active = id;
            plugin.data().save(d);
            plugin.send(p, "costume-activated", "costume", nameOf(id));
        }
    }

    public void deactivate(Player p, boolean notify) {
        PlayerData d = plugin.data().get(p.getUniqueId());
        if (d.active == null) {
            if (notify) plugin.send(p, "no-active");
            return;
        }
        String old = d.active;
        d.active = null;
        plugin.data().save(d);
        if (notify) plugin.send(p, "costume-deactivated", "costume", nameOf(old));
    }

    public void extend(Player p, String id) {
        PlayerData d = plugin.data().get(p.getUniqueId());
        Long exp = d.costumes.get(id);
        if (exp == null || plugin.costumes().get(id) == null) {
            plugin.send(p, "not-owned");
            return;
        }
        if (expired(exp)) {
            plugin.send(p, "extend-expired");
            return;
        }
        PlayerInventory inv = p.getInventory();
        int slot = -1;
        for (int i = 0; i < inv.getSize(); i++) {
            if (plugin.shards().isShard(inv.getItem(i))) {
                slot = i;
                break;
            }
        }
        if (slot < 0) {
            plugin.send(p, "no-shard");
            return;
        }
        // Najpierw zużywamy odłamek (jedna sztuka), dopiero potem dodajemy czas.
        ItemStack it = inv.getItem(slot);
        if (it.getAmount() <= 1) {
            inv.setItem(slot, null);
        } else {
            it.setAmount(it.getAmount() - 1);
            inv.setItem(slot, it);
        }
        long add = plugin.shards().extendMillis();
        long newExp = exp + add;
        d.costumes.put(id, newExp);
        plugin.data().save(d);
        plugin.send(p, "costume-extended", "costume", nameOf(id),
                "time", TimeUtil.format(add),
                "remaining", TimeUtil.format(newExp - System.currentTimeMillis()));
    }

    /** Dezaktywuje aktywny kostium, jeśli jego czas minął (także gdy minął offline). */
    public void checkExpiry(Player p) {
        PlayerData d = plugin.data().get(p.getUniqueId());
        if (d.active == null) return;
        Long exp = d.costumes.get(d.active);
        if (exp == null || expired(exp)) {
            String old = d.active;
            d.active = null;
            plugin.data().save(d);
            plugin.send(p, "costume-expired-now", "costume", nameOf(old));
        }
    }
}
