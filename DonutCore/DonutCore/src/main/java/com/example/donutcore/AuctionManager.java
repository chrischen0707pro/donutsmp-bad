package com.example.donutcore;

import com.example.donutcore.data.DataManager;
import com.example.donutcore.data.Listing;
import com.example.donutcore.data.Profile;
import com.example.donutcore.gui.AuctionGui;
import com.example.donutcore.util.Fmt;
import com.example.donutcore.util.ItemUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.*;

public final class AuctionManager {
    private final DonutCore plugin;

    public AuctionManager(DonutCore plugin) {
        this.plugin = plugin;
    }

    private DataManager data() { return plugin.data(); }
    private FileConfiguration cfg() { return plugin.getConfig(); }

    public void create(Player p, double price) {
        double min = cfg().getDouble("auction.min-price", 1);
        double max = cfg().getDouble("auction.max-price", 1_000_000_000_000d);
        if (price < min || price > max) {
            plugin.msg(p, "<red>Price must be between <green>$" + Fmt.compact(min) + "<red> and <green>$" + Fmt.compact(max) + "<red>.");
            return;
        }
        ItemStack hand = p.getInventory().getItemInMainHand();
        if (hand.getType().isAir()) {
            plugin.msg(p, "<red>Hold the item you want to sell.");
            return;
        }
        long mine = data().listings().values().stream().filter(l -> l.seller().equals(p.getUniqueId())).count();
        if (mine >= cfg().getInt("auction.max-listings", 5)) {
            plugin.msg(p, "<red>You already have the maximum number of listings.");
            return;
        }
        ItemStack item = hand.clone();
        p.getInventory().setItemInMainHand(new ItemStack(Material.AIR));
        String id = UUID.randomUUID().toString().substring(0, 8);
        long expires = System.currentTimeMillis() + cfg().getLong("auction.duration-hours", 48) * 3_600_000L;
        data().listings().put(id, new Listing(id, p.getUniqueId(), p.getName(), item, price, expires));
        plugin.msg(p, "<gray>Listed <yellow>" + ItemUtil.prettyName(item) + "<gray> for <green>$" + Fmt.compact(price) + "<gray>.");
        refreshOpen();
    }

    public List<Listing> sorted(AuctionGui.Sort sort, UUID onlySeller) {
        List<Listing> out = new ArrayList<>();
        for (Listing l : data().listings().values()) {
            if (onlySeller == null || l.seller().equals(onlySeller)) out.add(l);
        }
        switch (sort) {
            case CHEAPEST -> out.sort(Comparator.comparingDouble(Listing::price));
            case PRICIEST -> out.sort(Comparator.comparingDouble(Listing::price).reversed());
            case NEWEST -> Collections.reverse(out);
        }
        return out;
    }

    public void buy(Player buyer, String id) {
        Listing l = data().listings().get(id);
        if (l == null) {
            plugin.msg(buyer, "<red>That listing is no longer available.");
            refreshOpen();
            return;
        }
        if (l.seller().equals(buyer.getUniqueId())) {
            plugin.msg(buyer, "<red>That's your own listing. Use the <yellow>My listings<red> tab to cancel it.");
            return;
        }
        Profile b = data().profile(buyer);
        if (b.money < l.price()) {
            plugin.msg(buyer, "<red>You need <green>$" + Fmt.compact(l.price()) + "<red> to buy that.");
            return;
        }
        data().listings().remove(id);
        b.money -= l.price();
        double tax = cfg().getDouble("auction.tax-percent", 5) / 100.0;
        double net = Math.round(l.price() * (1 - tax) * 100.0) / 100.0;
        Profile seller = data().byUuid(l.seller());
        if (seller != null) seller.money += net;
        give(buyer, l.item().clone());
        plugin.msg(buyer, "<gray>Bought <yellow>" + ItemUtil.prettyName(l.item()) + "<gray> for <green>$" + Fmt.compact(l.price()) + "<gray>.");
        Player sp = Bukkit.getPlayer(l.seller());
        if (sp != null) {
            plugin.msg(sp, "<yellow>" + buyer.getName() + " <gray>bought your <yellow>" + ItemUtil.prettyName(l.item())
                    + "<gray>. You received <green>$" + Fmt.compact(net) + "<gray>.");
        }
        refreshOpen();
    }

    public void cancel(Player p, String id) {
        Listing l = data().listings().get(id);
        if (l == null || !l.seller().equals(p.getUniqueId())) return;
        data().listings().remove(id);
        returnItem(l.seller(), l.item());
        refreshOpen();
    }

    public void expire() {
        long now = System.currentTimeMillis();
        boolean changed = false;
        Iterator<Listing> it = data().listings().values().iterator();
        while (it.hasNext()) {
            Listing l = it.next();
            if (l.expires() <= now) {
                it.remove();
                returnItem(l.seller(), l.item());
                changed = true;
            }
        }
        if (changed) refreshOpen();
    }

    /** Queue the item on the seller's profile; hand it over right away when they're online. */
    private void returnItem(UUID seller, ItemStack item) {
        Profile pr = data().byUuid(seller);
        if (pr == null) return;
        pr.claims.add(ItemUtil.encode(item));
        Player p = Bukkit.getPlayer(seller);
        if (p != null) deliverClaims(p);
    }

    public int deliverClaims(Player p) {
        Profile pr = data().profile(p);
        if (pr.claims.isEmpty()) return 0;
        int n = 0;
        for (String s : new ArrayList<>(pr.claims)) {
            ItemStack it = ItemUtil.decode(s);
            if (it != null) {
                give(p, it);
                n++;
            }
        }
        pr.claims.clear();
        if (n > 0) plugin.msg(p, "<gray>Returned <yellow>" + n + "<gray> item stack(s) from your auction listings.");
        return n;
    }

    private void give(Player p, ItemStack item) {
        p.getInventory().addItem(item).values().forEach(i -> p.getWorld().dropItemNaturally(p.getLocation(), i));
    }

    public void refreshOpen() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getOpenInventory().getTopInventory().getHolder(false) instanceof AuctionGui g) g.render();
        }
    }
}
