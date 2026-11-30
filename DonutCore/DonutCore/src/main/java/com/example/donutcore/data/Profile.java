package com.example.donutcore.data;

import org.bukkit.Location;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class Profile {
    public final UUID uuid;
    public String name;
    public double money;
    public long shards;
    public int kills;
    public int deaths;
    public long playSeconds;
    public double bounty;
    public final Map<String, Location> homes = new LinkedHashMap<>();
    /** Base64 item stacks waiting to be handed back (expired / cancelled listings). */
    public final List<String> claims = new ArrayList<>();

    public Profile(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name;
    }
}
