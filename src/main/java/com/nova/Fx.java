package com.nova;

import java.util.*;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.joml.Vector3f;

/** Colored particle effects around the player. shape: 0 ring, 1 spiral, 2 aura, 3 halo, 4 orbit, 5 helix, 6 trail */
public class Fx {
    public final String id, name; final ParticleOptions p; final int shape; public final Item icon;
    public static final List<Fx> ALL = new ArrayList<>();
    public static final Map<String, Fx> BY = new HashMap<>();

    Fx(String id, String name, ParticleOptions p, int shape, Item icon) { this.id = id; this.name = name; this.p = p; this.shape = shape; this.icon = icon; }
    static void add(String id, String name, ParticleOptions p, int shape, Item icon) { Fx f = new Fx(id, name, p, shape, icon); ALL.add(f); BY.put(id, f); }
    static ParticleOptions dust(int rgb) {
        return new DustParticleOptions(new Vector3f(((rgb >> 16) & 255) / 255f, ((rgb >> 8) & 255) / 255f, (rgb & 255) / 255f), 1.2f);
    }
    static int hsv(float h) {
        int i = (int) (h * 6); float f = h * 6 - i, q = 1 - f; float r, g, b;
        switch (i % 6) { case 0 -> { r = 1; g = f; b = 0; } case 1 -> { r = q; g = 1; b = 0; } case 2 -> { r = 0; g = 1; b = f; }
            case 3 -> { r = 0; g = q; b = 1; } case 4 -> { r = f; g = 0; b = 1; } default -> { r = 1; g = 0; b = q; } }
        return ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
    }

    static {
        add("fire_ring", "Fire Ring", ParticleTypes.FLAME, 0, Items.BLAZE_POWDER);
        add("soul_fire_ring", "Soul Fire Ring", ParticleTypes.SOUL_FIRE_FLAME, 0, Items.SOUL_TORCH);
        add("flame_spiral", "Flame Spiral", ParticleTypes.FLAME, 1, Items.FIRE_CHARGE);
        add("heart_aura", "Heart Aura", ParticleTypes.HEART, 2, Items.RED_DYE);
        add("heart_halo", "Heart Halo", ParticleTypes.HEART, 3, Items.APPLE);
        add("end_rod_spiral", "End Rod Spiral", ParticleTypes.END_ROD, 1, Items.END_ROD);
        add("enchant_orbit", "Enchant Orbit", ParticleTypes.ENCHANT, 4, Items.ENCHANTED_BOOK);
        add("crit_aura", "Critical Aura", ParticleTypes.CRIT, 2, Items.IRON_SWORD);
        add("firework_helix", "Firework Helix", ParticleTypes.FIREWORK, 5, Items.FIREWORK_ROCKET);
        add("note_ring", "Music Ring", ParticleTypes.NOTE, 0, Items.NOTE_BLOCK);
        add("villager_aura", "Happy Aura", ParticleTypes.HAPPY_VILLAGER, 2, Items.EMERALD);
        add("totem_spiral", "Totem Spiral", ParticleTypes.TOTEM_OF_UNDYING, 1, Items.TOTEM_OF_UNDYING);
        add("snow_aura", "Snow Aura", ParticleTypes.SNOWFLAKE, 2, Items.SNOWBALL);
        add("lava_aura", "Lava Drip", ParticleTypes.DRIPPING_LAVA, 2, Items.LAVA_BUCKET);
        add("glow_orbit", "Glow Orbit", ParticleTypes.GLOW, 4, Items.GLOW_INK_SAC);
        add("spark_halo", "Electric Halo", ParticleTypes.ELECTRIC_SPARK, 3, Items.LIGHTNING_ROD);
        add("witch_aura", "Witch Aura", ParticleTypes.WITCH, 2, Items.FERMENTED_SPIDER_EYE);
        add("cloud_trail", "Cloud Trail", ParticleTypes.CLOUD, 6, Items.WHITE_WOOL);
        add("portal_spiral", "Portal Spiral", ParticleTypes.PORTAL, 1, Items.ENDER_PEARL);
        add("soul_orbit", "Soul Orbit", ParticleTypes.SCULK_SOUL, 4, Items.SCULK);
        add("dragon_ring", "Dragon Breath Ring", ParticleTypes.DRAGON_BREATH, 0, Items.DRAGON_BREATH);
        add("cherry_aura", "Cherry Petals", ParticleTypes.CHERRY_LEAVES, 2, Items.CHERRY_LEAVES);
        add("honey_aura", "Honey Drip", ParticleTypes.DRIPPING_HONEY, 2, Items.HONEY_BOTTLE);
        add("wax_helix", "Wax Helix", ParticleTypes.WAX_ON, 5, Items.HONEYCOMB);
        add("red_ring", "Red Ring", dust(0xFF2222), 0, Items.RED_DYE);
        add("blue_spiral", "Blue Spiral", dust(0x2266FF), 1, Items.BLUE_DYE);
        add("green_halo", "Green Halo", dust(0x22DD44), 3, Items.GREEN_DYE);
        add("purple_orbit", "Purple Orbit", dust(0xAA33FF), 4, Items.PURPLE_DYE);
        add("gold_aura", "Gold Aura", dust(0xFFC800), 2, Items.GOLD_INGOT);
        add("pink_helix", "Pink Helix", dust(0xFF66CC), 5, Items.PINK_DYE);
        add("cyan_ring", "Cyan Ring", dust(0x22DDDD), 0, Items.CYAN_DYE);
        add("white_halo", "White Halo", dust(0xFFFFFF), 3, Items.WHITE_DYE);
        add("rainbow", "Rainbow Spiral", null, 1, Items.NETHER_STAR);
    }

    public void render(ServerPlayer pl, long t) {
        ServerLevel l = pl.serverLevel();
        double x = pl.getX(), y = pl.getY(), z = pl.getZ(), a = t * 0.18;
        ParticleOptions o = p != null ? p : dust(hsv((t % 90) / 90f));
        switch (shape) {
            case 0 -> { for (int i = 0; i < 4; i++) { double q = a + i * Math.PI / 2; l.sendParticles(o, x + Math.cos(q) * 0.9, y + 0.1, z + Math.sin(q) * 0.9, 1, 0, 0, 0, 0); } }
            case 1 -> { for (int i = 0; i < 3; i++) { double q = a * 1.5 + i * 2.1, h = ((t + i * 7) % 30) / 30.0 * 2.0; l.sendParticles(o, x + Math.cos(q) * 0.7, y + h, z + Math.sin(q) * 0.7, 1, 0, 0, 0, 0); } }
            case 2 -> l.sendParticles(o, x, y + 1, z, 3, 0.4, 0.7, 0.4, 0.02);
            case 3 -> { for (int i = 0; i < 3; i++) { double q = a + i * 2.09; l.sendParticles(o, x + Math.cos(q) * 0.4, y + 2.25, z + Math.sin(q) * 0.4, 1, 0, 0, 0, 0); } }
            case 4 -> { for (int i = 0; i < 2; i++) { double q = a * 1.3 + i * Math.PI; l.sendParticles(o, x + Math.cos(q) * 1.1, y + 1.0 + Math.sin(a) * 0.3, z + Math.sin(q) * 1.1, 2, 0.03, 0.03, 0.03, 0); } }
            case 5 -> { for (int i = 0; i < 2; i++) { double q = a * 1.2 + i * Math.PI, h = (t % 40) / 40.0 * 2.2; l.sendParticles(o, x + Math.cos(q) * 0.6, y + h, z + Math.sin(q) * 0.6, 1, 0, 0, 0, 0); } }
            default -> l.sendParticles(o, x, y + 0.1, z, 2, 0.25, 0.05, 0.25, 0.01);
        }
    }
}
