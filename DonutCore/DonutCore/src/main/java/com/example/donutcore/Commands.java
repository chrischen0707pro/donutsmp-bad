package com.example.donutcore;

import com.example.donutcore.data.DataManager;
import com.example.donutcore.data.Profile;
import com.example.donutcore.gui.AuctionGui;
import com.example.donutcore.gui.SellGui;
import com.example.donutcore.gui.ShopGui;
import com.example.donutcore.util.Fmt;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class Commands implements CommandExecutor, TabCompleter {
    private final DonutCore plugin;

    public Commands(DonutCore plugin) {
        this.plugin = plugin;
    }

    private DataManager data() { return plugin.data(); }
    private void msg(CommandSender s, String mm) { plugin.msg(s, mm); }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] a) {
        String n = cmd.getName().toLowerCase(Locale.ROOT);
        // commands the console may use
        switch (n) {
            case "eco": return eco(sender, a);
            case "donutcore": return admin(sender, a);
            case "baltop": return baltop(sender);
            case "balance": return balance(sender, a);
            case "shards": return shards(sender, a);
            case "stats": return stats(sender, a);
            case "bounty": return bounty(sender, a);
            default: break;
        }
        if (!(sender instanceof Player p)) {
            msg(sender, "<red>This command is for players only.");
            return true;
        }
        switch (n) {
            case "pay": return pay(p, a);
            case "sell": return sell(p, a);
            case "shop": new ShopGui(plugin, null).open(p); return true;
            case "ah": return ah(p, a);
            case "rtp": plugin.teleports().rtp(p); return true;
            case "spawn": return spawn(p);
            case "setspawn": data().setSpawn(p.getLocation()); msg(p, "<green>Spawn set."); return true;
            case "afk": return afk(p);
            case "setafk": data().setAfk(p.getLocation()); msg(p, "<green>AFK zone set here."); return true;
            case "tpa": return tpa(p, a);
            case "tpaccept": plugin.teleports().accept(p); return true;
            case "tpdeny": plugin.teleports().deny(p); return true;
            case "home": return home(p, a);
            case "sethome": return sethome(p, a);
            case "delhome": return delhome(p, a);
            default: return false;
        }
    }

    // ---------- economy ----------

    private boolean balance(CommandSender s, String[] a) {
        Profile t;
        boolean self = a.length == 0;
        if (self) {
            if (!(s instanceof Player p)) { msg(s, "<red>Specify a player."); return true; }
            t = data().profile(p);
        } else {
            t = data().byName(a[0]);
        }
        if (t == null) { msg(s, "<red>Player not found."); return true; }
        msg(s, "<gray>" + (self ? "Your balance" : t.name + "'s balance") + ": <green>$" + Fmt.compact(t.money)
                + " <dark_gray>(" + Fmt.full(t.money) + ")");
        return true;
    }

    private boolean shards(CommandSender s, String[] a) {
        Profile t;
        boolean self = a.length == 0;
        if (self) {
            if (!(s instanceof Player p)) { msg(s, "<red>Specify a player."); return true; }
            t = data().profile(p);
        } else {
            t = data().byName(a[0]);
        }
        if (t == null) { msg(s, "<red>Player not found."); return true; }
        msg(s, "<gray>" + (self ? "Your shards" : t.name + "'s shards") + ": <light_purple>" + Fmt.full(t.shards));
        return true;
    }

    private boolean pay(Player p, String[] a) {
        if (a.length < 2) { msg(p, "<gray>Usage: <yellow>/pay <player> <amount>"); return true; }
        Profile target = data().byName(a[0]);
        if (target == null) { msg(p, "<red>Player not found."); return true; }
        if (target.uuid.equals(p.getUniqueId())) { msg(p, "<red>You can't pay yourself."); return true; }
        double amt = Fmt.parseAmount(a[1]);
        double min = plugin.getConfig().getDouble("economy.min-pay", 1);
        if (amt < min) { msg(p, "<red>Enter a valid amount (minimum $" + Fmt.compact(min) + ")."); return true; }
        Profile me = data().profile(p);
        if (me.money < amt) { msg(p, "<red>You don't have enough money."); return true; }
        me.money -= amt;
        target.money += amt;
        msg(p, "<gray>You paid <yellow>" + target.name + " <green>$" + Fmt.compact(amt) + "<gray>.");
        Player tp = Bukkit.getPlayer(target.uuid);
        if (tp != null) msg(tp, "<yellow>" + p.getName() + " <gray>sent you <green>$" + Fmt.compact(amt) + "<gray>.");
        return true;
    }

    private boolean baltop(CommandSender s) {
        List<Profile> top = data().topMoney(10);
        msg(s, "<gold><bold>Richest players");
        int i = 1;
        for (Profile p : top) {
            s.sendMessage(Fmt.mm("<yellow>" + i++ + ". <white>" + p.name + " <dark_gray>- <green>$" + Fmt.compact(p.money)));
        }
        return true;
    }

    private boolean stats(CommandSender s, String[] a) {
        Profile t;
        if (a.length == 0) {
            if (!(s instanceof Player p)) { msg(s, "<red>Specify a player."); return true; }
            t = data().profile(p);
        } else {
            t = data().byName(a[0]);
        }
        if (t == null) { msg(s, "<red>Player not found."); return true; }
        double kdr = t.deaths == 0 ? t.kills : Math.round(t.kills * 100.0 / t.deaths) / 100.0;
        msg(s, "<gold><bold>" + t.name + "'s stats");
        s.sendMessage(Fmt.mm("<gray>Money: <green>$" + Fmt.compact(t.money) + " <dark_gray>| <gray>Shards: <light_purple>" + Fmt.compact(t.shards)));
        s.sendMessage(Fmt.mm("<gray>Kills: <red>" + t.kills + " <dark_gray>| <gray>Deaths: <white>" + t.deaths + " <dark_gray>| <gray>KDR: <white>" + kdr));
        s.sendMessage(Fmt.mm("<gray>Playtime: <yellow>" + Fmt.duration(t.playSeconds) + " <dark_gray>| <gray>Bounty: <gold>$" + Fmt.compact(t.bounty)));
        return true;
    }

    // ---------- sell / auction ----------

    private boolean sell(Player p, String[] a) {
        if (a.length > 0 && a[0].equalsIgnoreCase("hand")) {
            ItemStack hand = p.getInventory().getItemInMainHand();
            double v = plugin.shop().sellValue(hand);
            if (v <= 0) { msg(p, "<red>That item can't be sold."); return true; }
            data().profile(p).money += v;
            p.getInventory().setItemInMainHand(new ItemStack(org.bukkit.Material.AIR));
            msg(p, "<gray>Sold <yellow>" + hand.getAmount() + " <gray>items for <green>$" + Fmt.compact(v));
            return true;
        }
        new SellGui(plugin).open(p);
        return true;
    }

    private boolean ah(Player p, String[] a) {
        if (a.length == 0) { new AuctionGui(plugin, p, false).open(p); return true; }
        switch (a[0].toLowerCase(Locale.ROOT)) {
            case "sell" -> {
                if (a.length < 2) { msg(p, "<gray>Usage: <yellow>/ah sell <price>"); return true; }
                double price = Fmt.parseAmount(a[1]);
                if (price <= 0) { msg(p, "<red>Enter a valid price (e.g. 5000, 2.5k, 1m)."); return true; }
                plugin.auctions().create(p, price);
            }
            case "claim" -> {
                if (plugin.auctions().deliverClaims(p) == 0) msg(p, "<gray>Nothing to claim.");
            }
            case "mine", "listings" -> new AuctionGui(plugin, p, true).open(p);
            default -> msg(p, "<gray>Usage: <yellow>/ah [sell <price> | claim | mine]");
        }
        return true;
    }

    // ---------- bounty ----------

    private boolean bounty(CommandSender s, String[] a) {
        if (a.length == 0 || a[0].equalsIgnoreCase("list")) {
            msg(s, "<gold><bold>Top bounties");
            int i = 1;
            for (Profile p : data().topBounties(10)) {
                s.sendMessage(Fmt.mm("<yellow>" + i++ + ". <white>" + p.name + " <dark_gray>- <gold>$" + Fmt.compact(p.bounty)));
            }
            return true;
        }
        if (!(s instanceof Player p)) { msg(s, "<red>Players only."); return true; }
        if (a.length < 2) { msg(p, "<gray>Usage: <yellow>/bounty <player> <amount>"); return true; }
        Profile target = data().byName(a[0]);
        if (target == null) { msg(p, "<red>Player not found."); return true; }
        if (target.uuid.equals(p.getUniqueId())) { msg(p, "<red>You can't put a bounty on yourself."); return true; }
        double amt = Fmt.parseAmount(a[1]);
        double min = plugin.getConfig().getDouble("bounty.min-amount", 1000);
        if (amt < min) { msg(p, "<red>Minimum bounty is <green>$" + Fmt.compact(min) + "<red>."); return true; }
        Profile me = data().profile(p);
        if (me.money < amt) { msg(p, "<red>You don't have enough money."); return true; }
        me.money -= amt;
        target.bounty += amt;
        Bukkit.broadcast(Fmt.mm("<gold>" + p.getName() + " <yellow>placed a <green>$" + Fmt.compact(amt)
                + " <yellow>bounty on <gold>" + target.name + "<yellow>! Total: <green>$" + Fmt.compact(target.bounty)));
        return true;
    }

    // ---------- teleports ----------

    private boolean spawn(Player p) {
        Location l = data().spawn();
        if (l == null) l = p.getWorld().getSpawnLocation();
        plugin.teleports().teleport(p, l);
        return true;
    }

    private boolean afk(Player p) {
        Location l = data().afk();
        if (l == null) { msg(p, "<red>The AFK zone hasn't been set up yet."); return true; }
        plugin.teleports().teleport(p, l);
        return true;
    }

    private boolean tpa(Player p, String[] a) {
        if (a.length < 1) { msg(p, "<gray>Usage: <yellow>/tpa <player>"); return true; }
        Player t = Bukkit.getPlayerExact(a[0]);
        if (t == null) { msg(p, "<red>Player not found."); return true; }
        plugin.teleports().request(p, t);
        return true;
    }

    private boolean home(Player p, String[] a) {
        Profile pr = data().profile(p);
        if (pr.homes.isEmpty()) { msg(p, "<red>You have no homes. Use <yellow>/sethome<red>."); return true; }
        String name;
        if (a.length == 0) {
            if (pr.homes.size() == 1) {
                name = pr.homes.keySet().iterator().next();
            } else {
                msg(p, "<gray>Your homes: <yellow>" + String.join("<gray>, <yellow>", pr.homes.keySet()));
                return true;
            }
        } else {
            name = a[0].toLowerCase(Locale.ROOT);
        }
        Location l = pr.homes.get(name);
        if (l == null) { msg(p, "<red>No home called <yellow>" + name + "<red>."); return true; }
        plugin.teleports().teleport(p, l);
        return true;
    }

    private boolean sethome(Player p, String[] a) {
        String name = a.length > 0 ? a[0].toLowerCase(Locale.ROOT) : "home";
        if (!name.matches("[a-z0-9_-]{1,16}")) {
            msg(p, "<red>Home names: 1-16 letters, numbers, - or _.");
            return true;
        }
        Profile pr = data().profile(p);
        if (!pr.homes.containsKey(name) && pr.homes.size() >= plugin.teleports().homeLimit(p)) {
            msg(p, "<red>You've reached your home limit (<yellow>" + plugin.teleports().homeLimit(p) + "<red>).");
            return true;
        }
        pr.homes.put(name, p.getLocation());
        msg(p, "<gray>Home <yellow>" + name + "<gray> set.");
        return true;
    }

    private boolean delhome(Player p, String[] a) {
        if (a.length < 1) { msg(p, "<gray>Usage: <yellow>/delhome <name>"); return true; }
        Profile pr = data().profile(p);
        if (pr.homes.remove(a[0].toLowerCase(Locale.ROOT)) == null) msg(p, "<red>No such home.");
        else msg(p, "<gray>Home deleted.");
        return true;
    }

    // ---------- admin ----------

    private boolean eco(CommandSender s, String[] a) {
        if (a.length < 4) { msg(s, "<gray>Usage: <yellow>/eco <give|take|set> <player> <money|shards> <amount>"); return true; }
        Profile t = data().byName(a[1]);
        if (t == null) { msg(s, "<red>Player not found."); return true; }
        boolean shards = a[2].equalsIgnoreCase("shards");
        if (!shards && !a[2].equalsIgnoreCase("money")) { msg(s, "<red>Type must be money or shards."); return true; }
        double amt = Fmt.parseAmount(a[3]);
        if (amt < 0) { msg(s, "<red>Invalid amount."); return true; }
        String op = a[0].toLowerCase(Locale.ROOT);
        if (!op.equals("give") && !op.equals("take") && !op.equals("set")) { msg(s, "<red>Use give, take or set."); return true; }
        if (shards) {
            long v = (long) amt;
            if (op.equals("give")) t.shards += v;
            else if (op.equals("take")) t.shards = Math.max(0, t.shards - v);
            else t.shards = v;
        } else {
            if (op.equals("give")) t.money += amt;
            else if (op.equals("take")) t.money = Math.max(0, t.money - amt);
            else t.money = amt;
        }
        msg(s, "<gray>Done. <yellow>" + t.name + " <gray>now has <green>"
                + (shards ? Fmt.full(t.shards) + " shards" : "$" + Fmt.full(t.money)) + "<gray>.");
        return true;
    }

    private boolean admin(CommandSender s, String[] a) {
        if (a.length > 0 && a[0].equalsIgnoreCase("reload")) {
            plugin.reload();
            msg(s, "<green>Config reloaded.");
        } else {
            msg(s, "<gray>Usage: <yellow>/donutcore reload");
        }
        return true;
    }

    // ---------- tab completion ----------

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String label, String[] a) {
        String n = cmd.getName().toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        switch (n) {
            case "pay", "tpa", "stats", "balance", "shards" -> {
                if (a.length == 1) players(out);
            }
            case "bounty" -> {
                if (a.length == 1) { players(out); out.add("list"); }
            }
            case "ah" -> {
                if (a.length == 1) out.addAll(List.of("sell", "claim", "mine"));
            }
            case "eco" -> {
                if (a.length == 1) out.addAll(List.of("give", "take", "set"));
                else if (a.length == 2) players(out);
                else if (a.length == 3) out.addAll(List.of("money", "shards"));
            }
            case "donutcore" -> {
                if (a.length == 1) out.add("reload");
            }
            case "home", "delhome" -> {
                if (a.length == 1 && sender instanceof Player p) out.addAll(data().profile(p).homes.keySet());
            }
            case "sell" -> {
                if (a.length == 1) out.add("hand");
            }
            default -> { }
        }
        String prefix = a.length == 0 ? "" : a[a.length - 1].toLowerCase(Locale.ROOT);
        out.removeIf(s -> !s.toLowerCase(Locale.ROOT).startsWith(prefix));
        return out;
    }

    private void players(List<String> out) {
        for (Player p : Bukkit.getOnlinePlayers()) out.add(p.getName());
    }
}
