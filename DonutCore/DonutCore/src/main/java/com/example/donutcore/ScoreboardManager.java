package com.example.donutcore;

import com.example.donutcore.util.Fmt;
import io.papermc.paper.scoreboard.numbers.NumberFormat;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Flicker-free sidebar: every line is a team prefix on an invisible entry. */
public final class ScoreboardManager {
    private final DonutCore plugin;
    private final Map<UUID, Scoreboard> boards = new HashMap<>();

    public ScoreboardManager(DonutCore plugin) {
        this.plugin = plugin;
    }

    public void update(Player p) {
        if (!plugin.getConfig().getBoolean("scoreboard.enabled", true)) return;
        Scoreboard sb = boards.computeIfAbsent(p.getUniqueId(), k -> create());
        if (!sb.equals(p.getScoreboard())) p.setScoreboard(sb);
        List<String> lines = plugin.getConfig().getStringList("scoreboard.lines");
        int count = Math.min(lines.size(), 15);
        for (int i = 0; i < count; i++) {
            Team t = sb.getTeam("l" + i);
            if (t != null) t.prefix(Fmt.mm(plugin.placeholders(lines.get(i), p)));
        }
    }

    private Scoreboard create() {
        Scoreboard sb = Bukkit.getScoreboardManager().getNewScoreboard();
        Objective obj = sb.registerNewObjective("donut", Criteria.DUMMY,
                Fmt.mm(plugin.getConfig().getString("scoreboard.title", "Server")));
        obj.setDisplaySlot(DisplaySlot.SIDEBAR);
        obj.numberFormat(NumberFormat.blank());
        int count = Math.min(plugin.getConfig().getStringList("scoreboard.lines").size(), 15);
        for (int i = 0; i < count; i++) {
            Team t = sb.registerNewTeam("l" + i);
            String entry = "§" + Integer.toHexString(i) + "§r";
            t.addEntry(entry);
            obj.getScore(entry).setScore(count - i);
        }
        return sb;
    }

    public void remove(Player p) {
        boards.remove(p.getUniqueId());
    }

    /** Called on /donutcore reload so title and line count changes apply. */
    public void rebuild() {
        boards.clear();
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
            update(p);
        }
    }
}
