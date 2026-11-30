package com.example.donutcore;

import com.example.donutcore.data.Profile;
import com.example.donutcore.util.Fmt;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;

public final class ShopManager {
    private final DonutCore plugin;
    private final Map<Material, Double> buyPrices = new HashMap<>();
    private final Map<Material, Double> sellPrices = new HashMap<>();

    public ShopManager(DonutCore plugin) {
        this.plugin = plugin;
        load();
    }

    public void load() {
        buyPrices.clear();
        sellPrices.clear();
        ConfigurationSection sell = plugin.getConfig().getConfigurationSection("sell-prices");
        if (sell != null) {
            for (String k : sell.getKeys(false)) {
                Material m = Material.matchMaterial(k);
                if (m == null) { plugin.getLogger().warning("Unknown material in sell-prices: " + k); continue; }
                sellPrices.put(m, sell.getDouble(k));
            }
        }
        ConfigurationSection cats = plugin.getConfig().getConfigurationSection("shop.categories");
        if (cats != null) {
            for (String c : cats.getKeys(false)) {
                ConfigurationSection items = cats.getConfigurationSection(c + ".items");
                if (items == null) continue;
                for (String k : items.getKeys(false)) {
                    Material m = Material.matchMaterial(k);
                    if (m == null) { plugin.getLogger().warning("Unknown material in shop: " + k); continue; }
                    buyPrices.put(m, items.getDouble(k));
                }
            }
        }
    }

    public double buyPrice(Material m) {
        return buyPrices.getOrDefault(m, 0.0);
    }

    /** Total sell value of a stack (0 if unsellable or customised). */
    public double sellValue(ItemStack it) {
        if (it == null || it.getType().isAir()) return 0;
        Double price = sellPrices.get(it.getType());
        if (price == null) return 0;
        if (!it.isSimilar(new ItemStack(it.getType()))) return 0;
        return price * it.getAmount();
    }

    public void buy(Player p, Material m, int amount) {
        double price = buyPrice(m);
        if (price <= 0) return;
        double cost = price * amount;
        Profile pr = plugin.data().profile(p);
        if (pr.money < cost) {
            plugin.msg(p, "<red>You need <green>$" + Fmt.compact(cost) + "<red> for that.");
            return;
        }
        pr.money -= cost;
        int remaining = amount;
        int max = Math.max(1, m.getMaxStackSize());
        while (remaining > 0) {
            int n = Math.min(max, remaining);
            Map<Integer, ItemStack> left = p.getInventory().addItem(new ItemStack(m, n));
            left.values().forEach(i -> p.getWorld().dropItemNaturally(p.getLocation(), i));
            remaining -= n;
        }
        plugin.msg(p, "<gray>Bought <yellow>" + amount + "x " + m.name().toLowerCase().replace('_', ' ')
                + " <gray>for <green>$" + Fmt.compact(cost));
    }

    /** Pays out for every sellable item, returns the rest to the player. */
    public void sellAll(Player p, ItemStack[] contents) {
        double total = 0;
        long count = 0;
        for (ItemStack it : contents) {
            if (it == null || it.getType().isAir()) continue;
            double v = sellValue(it);
            if (v > 0) {
                total += v;
                count += it.getAmount();
            } else {
                p.getInventory().addItem(it).values()
                        .forEach(i -> p.getWorld().dropItemNaturally(p.getLocation(), i));
            }
        }
        if (total > 0) {
            plugin.data().profile(p).money += total;
            plugin.msg(p, "<gray>Sold <yellow>" + count + " <gray>items for <green>$" + Fmt.compact(total));
        }
    }
}
