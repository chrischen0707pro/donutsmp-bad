package com.example.donutcore.data;

import org.bukkit.inventory.ItemStack;

import java.util.UUID;

public record Listing(String id, UUID seller, String sellerName, ItemStack item, double price, long expires) {}
