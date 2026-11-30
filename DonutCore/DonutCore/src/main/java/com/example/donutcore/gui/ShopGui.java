package com.example.donutcore.gui;

import com.example.donutcore.DonutCore;
import com.example.donutcore.util.Fmt;
import com.example.donutcore.util.ItemUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ShopGui extends Gui {
    private final DonutCore plugin;
    private final String category; // null = category menu
    private final Map<Integer, String> categorySlots = new HashMap<>();
    private final Map<Integer, Material> itemSlots = new HashMap<>();

    public ShopGui(DonutCore plugin, String category) {
        this.plugin = plugin;
        this.category = category;
        String title = plugin.getConfig().getString("shop.title", "Shop");
        if (category == null) buildMain(title); else buildCategory(title);
    }

    private void buildMain(String title) {
        inv = Bukkit.createInventory(this, 36, Fmt.mm(title));
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, ItemUtil.filler());
        ConfigurationSection cats = plugin.getConfig().getConfigurationSection("shop.categories");
        if (cats == null) return;
        int slot = 10;
        for (String key : cats.getKeys(false)) {
            if (slot > 25) break;
            Material icon = Material.matchMaterial(cats.getString(key + ".icon", "CHEST"));
            if (icon == null) icon = Material.CHEST;
            inv.setItem(slot, ItemUtil.named(icon, cats.getString(key + ".name", key),
                    List.of("<gray>Click to browse")));
            categorySlots.put(slot, key);
            slot++;
            if ((slot + 1) % 9 == 0) slot += 2;
        }
    }

    private void buildCategory(String title) {
        inv = Bukkit.createInventory(this, 54, Fmt.mm(title));
        for (int i = 45; i < 54; i++) inv.setItem(i, ItemUtil.filler());
        inv.setItem(49, ItemUtil.named(Material.ARROW, "<yellow>Back", null));
        ConfigurationSection items = plugin.getConfig().getConfigurationSection("shop.categories." + category + ".items");
        if (items == null) return;
        int slot = 0;
        for (String key : items.getKeys(false)) {
            if (slot >= 45) break;
            Material m = Material.matchMaterial(key);
            if (m == null) continue;
            double price = items.getDouble(key);
            ItemStack it = ItemUtil.withExtraLore(new ItemStack(m), List.of(
                    "<gray>Left-click: <green>1 <gray>for <green>$" + Fmt.compact(price),
                    "<gray>Right-click: <green>16 <gray>for <green>$" + Fmt.compact(price * 16),
                    "<gray>Shift-click: <green>64 <gray>for <green>$" + Fmt.compact(price * 64)));
            inv.setItem(slot, it);
            itemSlots.put(slot, m);
            slot++;
        }
    }

    @Override
    public void click(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        int slot = e.getSlot();
        if (category == null) {
            String c = categorySlots.get(slot);
            if (c != null) new ShopGui(plugin, c).open(p);
            return;
        }
        if (slot == 49) {
            new ShopGui(plugin, null).open(p);
            return;
        }
        Material m = itemSlots.get(slot);
        if (m == null) return;
        int amount = e.isShiftClick() ? 64 : (e.isRightClick() ? 16 : 1);
        plugin.shop().buy(p, m, amount);
    }
}
