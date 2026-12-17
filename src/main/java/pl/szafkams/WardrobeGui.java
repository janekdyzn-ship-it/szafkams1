package pl.szafkams;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class WardrobeGui implements InventoryHolder {
    private final Szafkams plugin;
    private final Player player;
    private final Inventory inventory;
    private final int rows;
    private final Map<Integer, String> slotMap = new HashMap<>();
    private int page = 0;

    public WardrobeGui(Szafkams plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
        this.rows = Math.max(3, Math.min(6, plugin.getConfig().getInt("gui.rows", 5)));
        this.inventory = Bukkit.createInventory(this, rows * 9,
                plugin.legacy(plugin.getConfig().getString("gui.title", "&8Garderoba")));
        render();
    }

    public void open() {
        player.openInventory(inventory);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    private String line(String key, Object... kv) {
        return Szafkams.fmt(plugin.getConfig().getString("gui.lines." + key, ""), kv);
    }

    private Material mat(String path, Material def) {
        Material m = Material.matchMaterial(plugin.getConfig().getString(path, def.name()));
        return (m == null || m.isAir() || !m.isItem()) ? def : m;
    }

    public void render() {
        PlayerData data = plugin.data().get(player.getUniqueId());
        inventory.clear();
        slotMap.clear();

        ItemStack filler = plugin.simpleItem(mat("gui.filler-material", Material.GRAY_STAINED_GLASS_PANE), " ", null);
        for (int i = 0; i < inventory.getSize(); i++) inventory.setItem(i, filler);

        List<Costume> owned = new ArrayList<>();
        for (Costume c : plugin.costumes().all()) {
            if (data.costumes.containsKey(c.id())) owned.add(c);
        }
        List<Integer> slots = new ArrayList<>();
        for (int r = 1; r <= rows - 2; r++) {
            for (int c = 1; c <= 7; c++) slots.add(r * 9 + c);
        }
        int per = slots.size();
        int maxPage = Math.max(0, (owned.size() - 1) / per);
        page = Math.max(0, Math.min(page, maxPage));

        long now = System.currentTimeMillis();
        for (int i = 0; i < per; i++) {
            int idx = page * per + i;
            if (idx >= owned.size()) break;
            Costume c = owned.get(idx);
            long exp = data.costumes.get(c.id());
            boolean active = c.id().equals(data.active) && exp > now;
            inventory.setItem(slots.get(i), icon(c, exp, active));
            slotMap.put(slots.get(i), c.id());
        }
        if (owned.isEmpty()) {
            inventory.setItem(slots.get(slots.size() / 2), plugin.simpleItem(
                    mat("gui.empty.material", Material.BARRIER),
                    plugin.getConfig().getString("gui.empty.name", "&cBrak kostiumów"),
                    plugin.getConfig().getStringList("gui.empty.lore")));
        }

        int base = (rows - 1) * 9;
        if (page > 0) {
            inventory.setItem(base + 2, plugin.simpleItem(Material.ARROW,
                    plugin.getConfig().getString("gui.prev-page", "&ePoprzednia"), null));
        }
        if (page < maxPage) {
            inventory.setItem(base + 6, plugin.simpleItem(Material.ARROW,
                    plugin.getConfig().getString("gui.next-page", "&eNastępna"), null));
        }
        inventory.setItem(base + 4, plugin.simpleItem(
                mat("gui.remove.material", Material.RED_DYE),
                plugin.getConfig().getString("gui.remove.name", "&cZdejmij kostium"),
                plugin.getConfig().getStringList("gui.remove.lore")));
    }

    private ItemStack icon(Costume c, long exp, boolean active) {
        long now = System.currentTimeMillis();
        boolean expired = exp <= now;
        String ext = TimeUtil.format(plugin.shards().extendMillis());
        ItemStack item = new ItemStack(c.material());
        ItemMeta m = item.getItemMeta();
        m.displayName(plugin.legacy(c.name()));
        List<Component> lore = new ArrayList<>();
        for (String l : c.lore()) lore.add(plugin.legacy(l));
        lore.add(Component.empty());
        lore.add(plugin.legacy(expired ? line("expired") : line("remaining", "time", TimeUtil.format(exp - now))));
        lore.add(plugin.legacy(active ? line("active") : line("inactive")));
        lore.add(Component.empty());
        if (expired) {
            lore.add(plugin.legacy(line("hint-expired")));
        } else {
            lore.add(plugin.legacy(active ? line("hint-unequip") : line("hint-equip")));
            lore.add(plugin.legacy(line("hint-extend", "time", ext)));
        }
        m.lore(lore);
        m.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ADDITIONAL_TOOLTIP, ItemFlag.HIDE_DYE);
        if (active) m.setEnchantmentGlintOverride(true);
        item.setItemMeta(m);
        return item;
    }

    public void handleClick(int slot, ClickType click) {
        int base = (rows - 1) * 9;
        if (slot == base + 2) {
            if (page > 0) page--;
            render();
            return;
        }
        if (slot == base + 6) {
            page++;
            render();
            return;
        }
        if (slot == base + 4) {
            plugin.service().deactivate(player, true);
            render();
            return;
        }
        String id = slotMap.get(slot);
        if (id == null) return;
        if (click.isRightClick()) {
            plugin.service().extend(player, id);
        } else if (click.isLeftClick()) {
            plugin.service().toggle(player, id);
        } else {
            return;
        }
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1f);
        render();
    }
}
