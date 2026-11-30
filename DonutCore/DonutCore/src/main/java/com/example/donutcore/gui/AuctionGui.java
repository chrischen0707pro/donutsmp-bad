package com.example.donutcore.gui;

import com.example.donutcore.DonutCore;
import com.example.donutcore.data.Listing;
import com.example.donutcore.util.Fmt;
import com.example.donutcore.util.ItemUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class AuctionGui extends Gui {
    public enum Sort { NEWEST, CHEAPEST, PRICIEST }

    private final DonutCore plugin;
    private final Player viewer;
    private final Map<Integer, String> slots = new HashMap<>();
    private int page = 0;
    private Sort sort = Sort.NEWEST;
    private boolean mine;

    public AuctionGui(DonutCore plugin, Player viewer, boolean mine) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.mine = mine;
        this.inv = Bukkit.createInventory(this, 54, Fmt.mm(plugin.getConfig().getString("auction.title", "Auction House")));
        render();
    }

    public void render() {
        inv.clear();
        slots.clear();
        List<Listing> list = plugin.auctions().sorted(sort, mine ? viewer.getUniqueId() : null);
        int pages = Math.max(1, (int) Math.ceil(list.size() / 45.0));
        if (page >= pages) page = pages - 1;
        long now = System.currentTimeMillis();
        for (int i = 0; i < 45; i++) {
            int idx = page * 45 + i;
            if (idx >= list.size()) break;
            Listing l = list.get(idx);
            ItemStack display = ItemUtil.withExtraLore(l.item(), List.of(
                    "",
                    "<gray>Price: <green>$" + Fmt.compact(l.price()),
                    "<gray>Seller: <white>" + l.sellerName(),
                    "<gray>Expires in: <white>" + Fmt.duration((l.expires() - now) / 1000),
                    mine ? "<red>Click to cancel listing" : "<yellow>Click to buy"));
            inv.setItem(i, display);
            slots.put(i, l.id());
        }
        for (int i = 45; i < 54; i++) inv.setItem(i, ItemUtil.filler());
        if (page > 0) inv.setItem(45, ItemUtil.named(Material.ARROW, "<yellow>Previous page", null));
        inv.setItem(47, ItemUtil.named(Material.HOPPER, "<aqua>Sort: <white>" + sort.name().toLowerCase(),
                List.of("<gray>Click to change")));
        inv.setItem(49, ItemUtil.named(Material.PAPER, "<white>Page " + (page + 1) + "/" + pages,
                List.of("<gray>" + list.size() + " listing(s)")));
        inv.setItem(51, ItemUtil.named(mine ? Material.ENDER_CHEST : Material.CHEST,
                mine ? "<gold>Showing: <white>My listings" : "<gold>Showing: <white>All listings",
                List.of("<gray>Click to toggle")));
        if (page < pages - 1) inv.setItem(53, ItemUtil.named(Material.ARROW, "<yellow>Next page", null));
    }

    @Override
    public void click(InventoryClickEvent e) {
        int slot = e.getSlot();
        switch (slot) {
            case 45 -> { if (page > 0) { page--; render(); } }
            case 47 -> { sort = Sort.values()[(sort.ordinal() + 1) % Sort.values().length]; page = 0; render(); }
            case 51 -> { mine = !mine; page = 0; render(); }
            case 53 -> { page++; render(); }
            default -> {
                String id = slots.get(slot);
                if (id == null) return;
                if (mine) plugin.auctions().cancel(viewer, id);
                else plugin.auctions().buy(viewer, id);
            }
        }
    }
}
