package com.example.donutcore.gui;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public abstract class Gui implements InventoryHolder {
    protected Inventory inv;

    /** Only called for clicks inside this GUI's own (top) inventory. */
    public abstract void click(InventoryClickEvent e);

    public void close(InventoryCloseEvent e) { }

    /** Locked GUIs cancel every click/drag; unlocked ones (sell menu) let items move freely. */
    public boolean locked() { return true; }

    public void open(Player p) { p.openInventory(inv); }

    @Override
    public Inventory getInventory() { return inv; }
}
