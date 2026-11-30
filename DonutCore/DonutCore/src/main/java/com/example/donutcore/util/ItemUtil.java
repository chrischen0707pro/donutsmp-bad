package com.example.donutcore.util;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

public final class ItemUtil {
    private ItemUtil() {}

    public static ItemStack named(Material m, String name, List<String> lore) {
        ItemStack it = new ItemStack(m);
        it.editMeta(meta -> {
            meta.displayName(Fmt.plain(name));
            if (lore != null && !lore.isEmpty()) {
                List<Component> l = new ArrayList<>();
                for (String s : lore) l.add(Fmt.plain(s));
                meta.lore(l);
            }
        });
        return it;
    }

    /** Keeps the item's own name and lore, appends extra lore lines. */
    public static ItemStack withExtraLore(ItemStack base, List<String> extra) {
        ItemStack it = base.clone();
        List<Component> existing = it.lore();
        List<Component> lore = existing == null ? new ArrayList<>() : new ArrayList<>(existing);
        for (String s : extra) lore.add(Fmt.plain(s));
        it.lore(lore);
        return it;
    }

    public static ItemStack filler() {
        return named(Material.GRAY_STAINED_GLASS_PANE, " ", null);
    }

    public static String encode(ItemStack item) {
        return Base64.getEncoder().encodeToString(item.serializeAsBytes());
    }

    public static ItemStack decode(String data) {
        try {
            return ItemStack.deserializeBytes(Base64.getDecoder().decode(data));
        } catch (Exception e) {
            return null;
        }
    }

    public static String prettyName(ItemStack item) {
        String n = item.getType().name().toLowerCase().replace('_', ' ');
        return item.getAmount() + "x " + n;
    }
}
