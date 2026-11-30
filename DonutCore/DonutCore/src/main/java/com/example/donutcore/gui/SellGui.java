package com.example.donutcore.gui;

import com.example.donutcore.DonutCore;
import com.example.donutcore.util.Fmt;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;

/** Drop items in, close the menu, get paid. Unsellable items are handed back. */
public final class SellGui extends Gui {
    private final DonutCore plugin;

    public SellGui(DonutCore plugin) {
        this.plugin = plugin;
        this.inv = Bukkit.createInventory(this, 54, Fmt.mm("<green>Sell Menu <gray>(close to sell)"));
    }

    @Override
    public boolean locked() { return false; }

    @Override
    public void click(InventoryClickEvent e) { }

    @Override
    public void close(InventoryCloseEvent e) {
        if (!(e.getPlayer() instanceof Player p)) return;
        plugin.shop().sellAll(p, inv.getContents());
        inv.clear();
    }
}
