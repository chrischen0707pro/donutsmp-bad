package com.example.donutcore;

import com.example.donutcore.data.Profile;
import com.example.donutcore.gui.Gui;
import com.example.donutcore.util.Fmt;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class Listeners implements Listener {
    private final DonutCore plugin;

    public Listeners(DonutCore plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        boolean fresh = !plugin.data().exists(p.getUniqueId());
        Profile pr = plugin.data().profile(p);
        if (fresh) pr.money = plugin.getConfig().getDouble("economy.starting-money", 0);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (p.isOnline()) plugin.auctions().deliverClaims(p);
        }, 40L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        plugin.scoreboards().remove(p);
        plugin.teleports().cancelWarmup(p, false);
        plugin.clearAfk(p.getUniqueId());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        Player victim = e.getEntity();
        Profile v = plugin.data().profile(victim);
        v.deaths++;
        Player killer = victim.getKiller();
        if (killer == null || killer.equals(victim)) return;
        Profile k = plugin.data().profile(killer);
        k.kills++;
        k.shards += plugin.getConfig().getLong("shards.per-kill", 1);
        if (v.bounty > 0) {
            double b = v.bounty;
            v.bounty = 0;
            k.money += b;
            Bukkit.broadcast(Fmt.mm("<gold>" + killer.getName() + " <yellow>claimed the <green>$" + Fmt.compact(b)
                    + " <yellow>bounty on <gold>" + victim.getName() + "<yellow>!"));
        }
    }

    @EventHandler
    public void onDamage(EntityDamageEvent e) {
        if (e.getEntity() instanceof Player p) plugin.teleports().cancelWarmup(p, true);
    }

    // ---- GUI plumbing ----

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder(false) instanceof Gui g)) return;
        if (g.locked()) e.setCancelled(true);
        if (e.getClickedInventory() != null && e.getClickedInventory().equals(e.getView().getTopInventory())) {
            g.click(e);
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder(false) instanceof Gui g && g.locked()) e.setCancelled(true);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent e) {
        if (e.getInventory().getHolder(false) instanceof Gui g) g.close(e);
    }
}
