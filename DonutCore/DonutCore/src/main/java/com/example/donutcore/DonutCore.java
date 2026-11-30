package com.example.donutcore;

import com.example.donutcore.data.DataManager;
import com.example.donutcore.data.Profile;
import com.example.donutcore.util.Fmt;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class DonutCore extends JavaPlugin {
    private static final String[] COMMANDS = {
            "balance", "pay", "baltop", "shards", "sell", "shop", "ah", "rtp", "spawn", "setspawn",
            "afk", "setafk", "tpa", "tpaccept", "tpdeny", "home", "sethome", "delhome", "bounty",
            "stats", "eco", "donutcore"
    };

    private DataManager data;
    private ShopManager shop;
    private TeleportManager teleports;
    private AuctionManager auctions;
    private ScoreboardManager scoreboards;
    private final Map<UUID, Integer> afkProgress = new HashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        data = new DataManager(this);
        data.load();
        shop = new ShopManager(this);
        teleports = new TeleportManager(this);
        auctions = new AuctionManager(this);
        scoreboards = new ScoreboardManager(this);

        Commands handler = new Commands(this);
        for (String name : COMMANDS) {
            PluginCommand c = getCommand(name);
            if (c == null) continue;
            c.setExecutor(handler);
            c.setTabCompleter(handler);
        }
        getServer().getPluginManager().registerEvents(new Listeners(this), this);

        Bukkit.getScheduler().runTaskTimer(this, this::tickSecond, 20L, 20L);
        Bukkit.getScheduler().runTaskTimer(this, () -> data.save(false), 6000L, 6000L);
        Bukkit.getScheduler().runTaskTimer(this, () -> auctions.expire(), 1200L, 1200L);
        getLogger().info("DonutCore enabled.");
    }

    @Override
    public void onDisable() {
        // closing inventories makes open sell menus pay out before we save
        for (Player p : Bukkit.getOnlinePlayers()) p.closeInventory();
        if (data != null) data.save(true);
    }

    public void reload() {
        reloadConfig();
        shop.load();
        scoreboards.rebuild();
    }

    private void tickSecond() {
        int interval = Math.max(1, getConfig().getInt("afk.shard-interval-seconds", 60));
        long amount = getConfig().getLong("afk.shards-per-interval", 1);
        double radius = getConfig().getDouble("afk.radius", 15);
        Location afk = data.afk();
        for (Player p : Bukkit.getOnlinePlayers()) {
            Profile pr = data.profile(p);
            pr.playSeconds++;
            if (afk != null && inZone(p.getLocation(), afk, radius)) {
                int n = afkProgress.merge(p.getUniqueId(), 1, Integer::sum);
                if (n >= interval) {
                    afkProgress.put(p.getUniqueId(), 0);
                    pr.shards += amount;
                    p.sendActionBar(Fmt.mm("<light_purple>+" + amount + " shards <gray>(AFK zone)"));
                }
            } else {
                afkProgress.remove(p.getUniqueId());
            }
            scoreboards.update(p);
            updateTab(p);
        }
    }

    private boolean inZone(Location a, Location b, double radius) {
        return a.getWorld() != null && a.getWorld().equals(b.getWorld()) && a.distanceSquared(b) <= radius * radius;
    }

    private void updateTab(Player p) {
        String h = getConfig().getString("tab.header", "");
        String f = getConfig().getString("tab.footer", "");
        if (h.isEmpty() && f.isEmpty()) return;
        p.sendPlayerListHeaderAndFooter(Fmt.mm(placeholders(h, p)), Fmt.mm(placeholders(f, p)));
    }

    public String placeholders(String s, Player p) {
        Profile pr = data.profile(p);
        return s.replace("%player%", p.getName())
                .replace("%money%", Fmt.compact(pr.money))
                .replace("%shards%", Fmt.compact(pr.shards))
                .replace("%kills%", String.valueOf(pr.kills))
                .replace("%deaths%", String.valueOf(pr.deaths))
                .replace("%playtime%", Fmt.duration(pr.playSeconds))
                .replace("%bounty%", Fmt.compact(pr.bounty))
                .replace("%online%", String.valueOf(Bukkit.getOnlinePlayers().size()))
                .replace("%ping%", String.valueOf(p.getPing()));
    }

    public void msg(CommandSender to, String mm) {
        to.sendMessage(Fmt.mm(getConfig().getString("prefix", "") + mm));
    }

    public void clearAfk(UUID id) { afkProgress.remove(id); }

    public DataManager data() { return data; }
    public ShopManager shop() { return shop; }
    public TeleportManager teleports() { return teleports; }
    public AuctionManager auctions() { return auctions; }
    public ScoreboardManager scoreboards() { return scoreboards; }
}
