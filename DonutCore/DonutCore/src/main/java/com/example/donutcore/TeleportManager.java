package com.example.donutcore;

import com.example.donutcore.util.Fmt;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

public final class TeleportManager {
    private record TpaRequest(UUID from, long expires) {}

    private static final Set<Material> UNSAFE = Set.of(
            Material.MAGMA_BLOCK, Material.CACTUS, Material.CAMPFIRE, Material.SOUL_CAMPFIRE,
            Material.POWDER_SNOW, Material.LAVA, Material.WATER, Material.ICE, Material.FIRE);

    private final DonutCore plugin;
    private final Random random = new Random();
    private final Map<UUID, BukkitTask> warmups = new HashMap<>();
    private final Map<UUID, Long> rtpCooldowns = new HashMap<>();
    private final Map<UUID, TpaRequest> requests = new HashMap<>(); // keyed by target
    private final Set<UUID> searching = new HashSet<>();

    public TeleportManager(DonutCore plugin) {
        this.plugin = plugin;
    }

    private FileConfiguration cfg() { return plugin.getConfig(); }

    public int homeLimit(Player p) {
        if (p.hasPermission("donutcore.homes.unlimited")) return 999;
        return cfg().getInt("homes.default-limit", 3);
    }

    /** Teleport with a stand-still warmup (cancelled by moving or taking damage). */
    public void teleport(Player p, Location dest) {
        cancelWarmup(p, false);
        int warm = cfg().getInt("teleport.warmup-seconds", 3);
        if (warm <= 0 || p.hasPermission("donutcore.bypass.warmup")) {
            p.teleportAsync(dest);
            return;
        }
        Location start = p.getLocation();
        plugin.msg(p, "<gray>Teleporting in <yellow>" + warm + "s<gray>. Don't move!");
        BukkitTask task = new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                UUID id = p.getUniqueId();
                if (!p.isOnline()) {
                    cancel();
                    warmups.remove(id);
                    return;
                }
                ticks += 5;
                Location now = p.getLocation();
                if (!now.getWorld().equals(start.getWorld()) || now.distanceSquared(start) > 0.5) {
                    cancel();
                    warmups.remove(id);
                    plugin.msg(p, "<red>Teleport cancelled, you moved.");
                    return;
                }
                if (ticks >= warm * 20) {
                    cancel();
                    warmups.remove(id);
                    p.teleportAsync(dest);
                } else if (ticks % 20 == 0) {
                    p.sendActionBar(Fmt.mm("<yellow>Teleporting in " + (warm - ticks / 20) + "..."));
                }
            }
        }.runTaskTimer(plugin, 5L, 5L);
        warmups.put(p.getUniqueId(), task);
    }

    public void cancelWarmup(Player p, boolean notify) {
        BukkitTask t = warmups.remove(p.getUniqueId());
        if (t != null) {
            t.cancel();
            if (notify) plugin.msg(p, "<red>Teleport cancelled.");
        }
    }

    // ---- RTP ----

    public void rtp(Player p) {
        World w = Bukkit.getWorld(cfg().getString("rtp.world", "world"));
        if (w == null) w = p.getWorld();
        long now = System.currentTimeMillis();
        Long until = rtpCooldowns.get(p.getUniqueId());
        if (until != null && until > now && !p.hasPermission("donutcore.bypass.cooldown")) {
            plugin.msg(p, "<red>RTP is on cooldown for <yellow>" + Fmt.duration((until - now) / 1000) + "<red>.");
            return;
        }
        if (!searching.add(p.getUniqueId())) return;
        plugin.msg(p, "<gray>Searching for a safe spot...");
        findSpot(p, w, 0);
    }

    private void findSpot(Player p, World w, int attempt) {
        if (!p.isOnline()) {
            searching.remove(p.getUniqueId());
            return;
        }
        if (attempt >= 12) {
            searching.remove(p.getUniqueId());
            plugin.msg(p, "<red>Couldn't find a safe location, try again.");
            return;
        }
        int min = cfg().getInt("rtp.min-radius", 500);
        int max = cfg().getInt("rtp.max-radius", 10000);
        WorldBorder wb = w.getWorldBorder();
        max = (int) Math.min(max, wb.getSize() / 2 - 32);
        if (max < 16) max = 16;
        if (min >= max) min = 0;
        Location c = wb.getCenter();
        double ang = random.nextDouble() * Math.PI * 2;
        double r = min + random.nextDouble() * (max - min);
        final int x = (int) Math.floor(c.getX() + Math.cos(ang) * r);
        final int z = (int) Math.floor(c.getZ() + Math.sin(ang) * r);

        w.getChunkAtAsync(x >> 4, z >> 4).thenAccept(chunk ->
                Bukkit.getScheduler().runTask(plugin, () -> {
                    int y = w.getHighestBlockYAt(x, z);
                    Block ground = w.getBlockAt(x, y, z);
                    if (!safe(ground)) {
                        findSpot(p, w, attempt + 1);
                        return;
                    }
                    searching.remove(p.getUniqueId());
                    rtpCooldowns.put(p.getUniqueId(),
                            System.currentTimeMillis() + cfg().getLong("rtp.cooldown-seconds", 30) * 1000L);
                    Location look = p.getLocation();
                    teleport(p, new Location(w, x + 0.5, y + 1, z + 0.5, look.getYaw(), look.getPitch()));
                }));
    }

    private boolean safe(Block ground) {
        Material t = ground.getType();
        if (!t.isSolid() || UNSAFE.contains(t)) return false;
        Block a = ground.getRelative(BlockFace.UP);
        Block b = a.getRelative(BlockFace.UP);
        return a.isPassable() && !a.isLiquid() && b.isPassable() && !b.isLiquid();
    }

    // ---- TPA ----

    public void request(Player from, Player to) {
        if (from.equals(to)) {
            plugin.msg(from, "<red>You can't teleport to yourself.");
            return;
        }
        long timeout = cfg().getLong("teleport.tpa-timeout-seconds", 60);
        requests.put(to.getUniqueId(), new TpaRequest(from.getUniqueId(), System.currentTimeMillis() + timeout * 1000L));
        plugin.msg(from, "<gray>Teleport request sent to <yellow>" + to.getName() + "<gray>.");
        to.sendMessage(Fmt.mm(cfg().getString("prefix", "") + "<yellow>" + from.getName()
                + " <gray>wants to teleport to you. "
                + "<click:run_command:/tpaccept><green><bold>[ACCEPT]</bold></click> "
                + "<click:run_command:/tpdeny><red><bold>[DENY]</bold></click>"));
    }

    public void accept(Player target) {
        TpaRequest r = requests.remove(target.getUniqueId());
        if (r == null || r.expires() < System.currentTimeMillis()) {
            plugin.msg(target, "<red>You have no pending teleport request.");
            return;
        }
        Player from = Bukkit.getPlayer(r.from());
        if (from == null) {
            plugin.msg(target, "<red>That player is no longer online.");
            return;
        }
        plugin.msg(target, "<gray>Request accepted.");
        plugin.msg(from, "<yellow>" + target.getName() + " <gray>accepted your request.");
        teleport(from, target.getLocation());
    }

    public void deny(Player target) {
        TpaRequest r = requests.remove(target.getUniqueId());
        if (r == null) {
            plugin.msg(target, "<red>You have no pending teleport request.");
            return;
        }
        plugin.msg(target, "<gray>Request denied.");
        Player from = Bukkit.getPlayer(r.from());
        if (from != null) plugin.msg(from, "<yellow>" + target.getName() + " <gray>denied your request.");
    }
}
