package com.example.donutcore.data;

import com.example.donutcore.DonutCore;
import com.example.donutcore.util.ItemUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;
import java.util.stream.Collectors;

/** Simple YAML persistence. Fine for small/medium servers; swap for SQL if you grow. */
public final class DataManager {
    private final DonutCore plugin;
    private final File playersFile;
    private final File auctionsFile;
    private final Map<UUID, Profile> profiles = new HashMap<>();
    private final Map<String, UUID> names = new HashMap<>();
    private final Map<String, Listing> listings = new LinkedHashMap<>();
    private Location spawn;
    private Location afk;

    public DataManager(DonutCore plugin) {
        this.plugin = plugin;
        File dir = plugin.getDataFolder();
        dir.mkdirs();
        this.playersFile = new File(dir, "players.yml");
        this.auctionsFile = new File(dir, "auctions.yml");
    }

    public void load() {
        YamlConfiguration y = YamlConfiguration.loadConfiguration(playersFile);
        spawn = y.getLocation("server.spawn");
        afk = y.getLocation("server.afk");
        ConfigurationSection ps = y.getConfigurationSection("players");
        if (ps != null) {
            for (String key : ps.getKeys(false)) {
                ConfigurationSection s = ps.getConfigurationSection(key);
                if (s == null) continue;
                UUID id;
                try { id = UUID.fromString(key); } catch (IllegalArgumentException e) { continue; }
                Profile p = new Profile(id, s.getString("name", "unknown"));
                p.money = s.getDouble("money");
                p.shards = s.getLong("shards");
                p.kills = s.getInt("kills");
                p.deaths = s.getInt("deaths");
                p.playSeconds = s.getLong("playtime");
                p.bounty = s.getDouble("bounty");
                p.claims.addAll(s.getStringList("claims"));
                ConfigurationSection h = s.getConfigurationSection("homes");
                if (h != null) {
                    for (String n : h.getKeys(false)) {
                        Location l = h.getLocation(n);
                        if (l != null) p.homes.put(n, l);
                    }
                }
                profiles.put(id, p);
                names.put(p.name.toLowerCase(Locale.ROOT), id);
            }
        }

        YamlConfiguration a = YamlConfiguration.loadConfiguration(auctionsFile);
        ConfigurationSection ls = a.getConfigurationSection("listings");
        if (ls != null) {
            for (String id : ls.getKeys(false)) {
                ConfigurationSection s = ls.getConfigurationSection(id);
                if (s == null) continue;
                ItemStack item = ItemUtil.decode(s.getString("item", ""));
                if (item == null) continue;
                try {
                    listings.put(id, new Listing(id, UUID.fromString(s.getString("seller", "")),
                            s.getString("seller-name", "unknown"), item, s.getDouble("price"), s.getLong("expires")));
                } catch (IllegalArgumentException ignored) { }
            }
        }
    }

    public void save(boolean sync) {
        YamlConfiguration y = new YamlConfiguration();
        y.set("server.spawn", spawn);
        y.set("server.afk", afk);
        for (Profile p : profiles.values()) {
            String b = "players." + p.uuid + ".";
            y.set(b + "name", p.name);
            y.set(b + "money", p.money);
            y.set(b + "shards", p.shards);
            y.set(b + "kills", p.kills);
            y.set(b + "deaths", p.deaths);
            y.set(b + "playtime", p.playSeconds);
            y.set(b + "bounty", p.bounty);
            y.set(b + "claims", p.claims);
            for (Map.Entry<String, Location> e : p.homes.entrySet()) {
                y.set(b + "homes." + e.getKey(), e.getValue());
            }
        }
        YamlConfiguration a = new YamlConfiguration();
        for (Listing l : listings.values()) {
            String b = "listings." + l.id() + ".";
            a.set(b + "seller", l.seller().toString());
            a.set(b + "seller-name", l.sellerName());
            a.set(b + "item", ItemUtil.encode(l.item()));
            a.set(b + "price", l.price());
            a.set(b + "expires", l.expires());
        }
        String ys = y.saveToString();
        String as = a.saveToString();
        Runnable write = () -> {
            try {
                Files.writeString(playersFile.toPath(), ys, StandardCharsets.UTF_8);
                Files.writeString(auctionsFile.toPath(), as, StandardCharsets.UTF_8);
            } catch (IOException e) {
                plugin.getLogger().severe("Could not save data: " + e.getMessage());
            }
        };
        if (sync) write.run();
        else Bukkit.getScheduler().runTaskAsynchronously(plugin, write);
    }

    public boolean exists(UUID id) { return profiles.containsKey(id); }

    public Profile profile(Player p) {
        Profile pr = profiles.get(p.getUniqueId());
        if (pr == null) {
            pr = new Profile(p.getUniqueId(), p.getName());
            profiles.put(pr.uuid, pr);
        }
        if (!pr.name.equals(p.getName())) {
            names.remove(pr.name.toLowerCase(Locale.ROOT));
            pr.name = p.getName();
        }
        names.put(pr.name.toLowerCase(Locale.ROOT), pr.uuid);
        return pr;
    }

    public Profile byUuid(UUID id) { return profiles.get(id); }

    public Profile byName(String name) {
        UUID id = names.get(name.toLowerCase(Locale.ROOT));
        return id == null ? null : profiles.get(id);
    }

    public Collection<Profile> all() { return profiles.values(); }

    public List<Profile> topMoney(int n) {
        return profiles.values().stream()
                .sorted(Comparator.comparingDouble((Profile p) -> p.money).reversed())
                .limit(n).collect(Collectors.toList());
    }

    public List<Profile> topBounties(int n) {
        return profiles.values().stream().filter(p -> p.bounty > 0)
                .sorted(Comparator.comparingDouble((Profile p) -> p.bounty).reversed())
                .limit(n).collect(Collectors.toList());
    }

    public Map<String, Listing> listings() { return listings; }

    public Location spawn() { return spawn; }
    public void setSpawn(Location l) { spawn = l; }
    public Location afk() { return afk; }
    public void setAfk(Location l) { afk = l; }
}
