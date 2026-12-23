package com.nova;

import static com.nova.Gui.it;

import java.util.*;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public class Screens {
    record M(String key, String name, Item icon) {}
    static final List<M> ABS = List.of(
        new M("fly", "Fly (Survival)", Items.FEATHER), new M("speed", "Speed", Items.SUGAR), new M("haste", "Haste", Items.GOLDEN_PICKAXE),
        new M("jump_boost", "Jump Boost", Items.RABBIT_FOOT), new M("night_vision", "Night Vision", Items.GOLDEN_CARROT),
        new M("regeneration", "Regeneration", Items.GHAST_TEAR), new M("resistance", "Resistance", Items.IRON_CHESTPLATE),
        new M("fire_resistance", "Fire Resistance", Items.MAGMA_CREAM), new M("water_breathing", "Water Breathing", Items.PUFFERFISH),
        new M("strength", "Strength", Items.BLAZE_POWDER), new M("saturation", "Saturation", Items.COOKED_BEEF),
        new M("absorption", "Absorption", Items.GOLDEN_APPLE), new M("health_boost", "Health Boost", Items.APPLE),
        new M("slow_falling", "Slow Falling", Items.PHANTOM_MEMBRANE), new M("dolphins_grace", "Dolphin's Grace", Items.HEART_OF_THE_SEA),
        new M("invisibility", "Invisibility", Items.FERMENTED_SPIDER_EYE), new M("luck", "Luck", Items.EMERALD));
    static String name(String key) { for (M m : ABS) if (m.key.equals(key)) return m.name; return key; }

    static final String[] CN = {"Black", "Dark Blue", "Dark Green", "Dark Aqua", "Dark Red", "Dark Purple", "Gold", "Gray", "Dark Gray", "Blue", "Green", "Aqua", "Red", "Light Purple", "Yellow", "White"};
    static final String[] CH = {"#000000", "#0000AA", "#00AA00", "#00AAAA", "#AA0000", "#AA00AA", "#FFAA00", "#AAAAAA", "#555555", "#5555FF", "#55FF55", "#55FFFF", "#FF5555", "#FF55FF", "#FFFF55", "#FFFFFF"};
    static final Item[] CI = {Items.BLACK_DYE, Items.BLUE_DYE, Items.GREEN_DYE, Items.CYAN_DYE, Items.BRICK, Items.PURPLE_DYE, Items.ORANGE_DYE, Items.LIGHT_GRAY_DYE,
        Items.GRAY_DYE, Items.LAPIS_LAZULI, Items.LIME_DYE, Items.LIGHT_BLUE_DYE, Items.RED_DYE, Items.MAGENTA_DYE, Items.YELLOW_DYE, Items.WHITE_DYE};

    static String yn(boolean b) { return b ? "ON" : "OFF"; }
    static Component rname(Data.Rank r) { return U.col(r.name.isEmpty() ? r.id : r.name, r.color); }

    static void ask(ServerPlayer p, String msg, Consumer<String> cb) {
        p.closeContainer();
        p.sendSystemMessage(Component.literal(msg + "  (type 'cancel' to abort)").withStyle(ChatFormatting.YELLOW));
        Gui.prompts.put(p.getUUID(), cb);
    }
    static void err(ServerPlayer p, String m) { p.sendSystemMessage(Component.literal(m).withStyle(ChatFormatting.RED)); }

    // ===================== ADMIN =====================
    static void admin(ServerPlayer p) {
        Gui.open(p, "Nova - Ranks", 6, g -> {
            int s = 0;
            for (Data.Rank r : Data.ranks().values()) {
                if (s >= 45) break;
                String rid = r.id;
                g.set(s++, it(Items.NAME_TAG, rname(r), false, "ID: " + r.id, "Priority: " + r.priority,
                    "Abilities: " + r.ab.values().stream().filter(a -> a.enabled).count(), "Particles: " + r.fx.size(),
                    "Left click: edit", "Right click: copy ID to clipboard"),
                    (pl, b, sh) -> { if (b == 1) U.copy(pl, rid); else rank(pl, rid); });
            }
            g.set(49, it(Items.WRITABLE_BOOK, "Create rank", false, "Click, then type the new rank ID in chat"), (pl, b, sh) ->
                ask(pl, "Type the new rank ID (a-z, 0-9, _)", t -> {
                    if (t != null) { String e = Data.create(t.trim().toLowerCase()); if (e != null) err(pl, e); }
                    admin(pl);
                }));
            g.set(53, it(Items.BARRIER, "Close", false), (pl, b, sh) -> pl.closeContainer());
        });
    }

    static void rank(ServerPlayer p, String id) {
        Gui.open(p, "Rank: " + id, 4, g -> {
            Data.Rank r = Data.ranks().get(id);
            if (r == null) return;
            g.set(4, it(Items.NAME_TAG, rname(r), false, "ID: " + r.id, "Click: copy ID in chat"), (pl, b, sh) -> U.copy(pl, id));
            g.set(10, it(Items.OAK_SIGN, "Display name: " + r.name, false, "Click to change (type in chat)"), (pl, b, sh) ->
                ask(pl, "Type the display name", t -> { if (t != null) { r.name = t; Data.save(); Tick.refreshAll(pl.getServer()); } rank(pl, id); }));
            g.set(11, it(Items.PAPER, "Prefix: " + r.prefix, false, "Shown before the name in chat/tab", "Type 'none' to clear"), (pl, b, sh) ->
                ask(pl, "Type the prefix, e.g. [VIP]", t -> { if (t != null) { r.prefix = t.equalsIgnoreCase("none") ? "" : t; Data.save(); Tick.refreshAll(pl.getServer()); } rank(pl, id); }));
            g.set(12, it(Items.RED_DYE, U.col("Color: " + r.color, r.color), false, "Click to pick a color"), (pl, b, sh) -> palette(pl, id));
            g.set(13, it(Items.COMPARATOR, "Priority: " + r.priority, false, "Higher = primary rank", "Left +1 / Right -1 (Shift: 5)"), (pl, b, sh) -> {
                r.priority += (b == 0 ? 1 : -1) * (sh ? 5 : 1); Data.save(); Tick.refreshAll(pl.getServer()); g.rebuild(); });
            g.set(14, it(r.chatColors ? Items.LIME_DYE : Items.GRAY_DYE, "Chat color codes (&c): " + yn(r.chatColors), false, "Players with this rank can use &-colors in chat"), (pl, b, sh) -> {
                r.chatColors = !r.chatColors; Data.save(); g.rebuild(); });
            g.set(15, it(Items.FEATHER, "Abilities & effects", false, "Fly, speed, haste ... power, minutes, uses/hour"), (pl, b, sh) -> abilities(pl, id));
            g.set(16, it(Items.FIREWORK_STAR, "Particle effects", false, "Colored effects players can pick"), (pl, b, sh) -> fxAdmin(pl, id));
            g.set(27, it(Items.ARROW, "Back", false), (pl, b, sh) -> admin(pl));
            g.set(31, it(Items.TNT, "Delete rank", false, "Asks for confirmation"), (pl, b, sh) -> confirm(pl, id));
        });
    }

    static void palette(ServerPlayer p, String id) {
        Gui.open(p, "Color: " + id, 3, g -> {
            Data.Rank r = Data.ranks().get(id);
            if (r == null) return;
            for (int i = 0; i < 16; i++) {
                String hex = CH[i];
                g.set(i, it(CI[i], U.col(CN[i], hex), r.color.equalsIgnoreCase(hex), hex), (pl, b, sh) -> {
                    r.color = hex; Data.save(); Tick.refreshAll(pl.getServer()); rank(pl, id); });
            }
            g.set(22, it(Items.PAINTING, "Custom HEX color", false, "Type #RRGGBB in chat"), (pl, b, sh) ->
                ask(pl, "Type a HEX color like #FF8800", t -> {
                    if (t != null) { if (t.matches("#?[0-9a-fA-F]{6}")) { r.color = t.startsWith("#") ? t : "#" + t; Data.save(); Tick.refreshAll(pl.getServer()); } else err(pl, "Invalid color"); }
                    rank(pl, id); }));
            g.set(18, it(Items.ARROW, "Back", false), (pl, b, sh) -> rank(pl, id));
        });
    }

    static void abilities(ServerPlayer p, String id) {
        Gui.open(p, "Abilities: " + id, 4, g -> {
            Data.Rank r = Data.ranks().get(id);
            if (r == null) return;
            int s = 0;
            for (M m : ABS) {
                Data.Ab a = r.ab.get(m.key); boolean on = a != null && a.enabled;
                String[] lore = on ? new String[]{"Enabled", "Power: " + a.power, "Minutes per use: " + (a.minutes == 0 ? "unlimited" : a.minutes),
                    "Uses per hour: " + (a.uses == 0 ? "unlimited" : a.uses), "Click: edit  |  Shift-click: turn off"}
                    : new String[]{"Disabled", "Click: edit  |  Shift-click: turn on"};
                g.set(s++, it(m.icon, m.name, on, lore), (pl, b, sh) -> {
                    if (sh) { Data.Ab x = r.ab.computeIfAbsent(m.key, k -> new Data.Ab()); x.enabled = !on; Data.save(); g.rebuild(); }
                    else abEdit(pl, id, m.key);
                });
            }
            g.set(27, it(Items.ARROW, "Back", false), (pl, b, sh) -> rank(pl, id));
        });
    }

    static void abEdit(ServerPlayer p, String id, String key) {
        Gui.open(p, "Ability: " + name(key), 3, g -> {
            Data.Rank r = Data.ranks().get(id);
            if (r == null) return;
            Data.Ab a = r.ab.computeIfAbsent(key, k -> { Data.Ab x = new Data.Ab(); x.enabled = false; return x; });
            g.set(10, it(a.enabled ? Items.LIME_DYE : Items.GRAY_DYE, "Enabled: " + yn(a.enabled), false, "Click to toggle"), (pl, b, sh) -> { a.enabled = !a.enabled; Data.save(); g.rebuild(); });
            if (!key.equals("fly"))
                g.set(12, it(Items.EXPERIENCE_BOTTLE, "Power level: " + a.power, false, "Left +1 / Right -1 (Shift: 5)", "Maximum 10"), (pl, b, sh) -> {
                    a.power = Math.max(1, Math.min(10, a.power + (b == 0 ? 1 : -1) * (sh ? 5 : 1))); Data.save(); g.rebuild(); });
            g.set(14, it(Items.CLOCK, "Minutes per use: " + (a.minutes == 0 ? "unlimited" : a.minutes), false, "How long one activation lasts", "Left +1 / Right -1 (Shift: 10)", "0 = until turned off"), (pl, b, sh) -> {
                a.minutes = Math.max(0, Math.min(1440, a.minutes + (b == 0 ? 1 : -1) * (sh ? 10 : 1))); Data.save(); g.rebuild(); });
            g.set(16, it(Items.HOPPER, "Uses per hour: " + (a.uses == 0 ? "unlimited" : a.uses), false, "How many times per hour a player can start it", "Left +1 / Right -1 (Shift: 5)", "0 = unlimited"), (pl, b, sh) -> {
                a.uses = Math.max(0, Math.min(60, a.uses + (b == 0 ? 1 : -1) * (sh ? 5 : 1))); Data.save(); g.rebuild(); });
            g.set(22, it(Items.ARROW, "Back", false), (pl, b, sh) -> abilities(pl, id));
        });
    }

    static void fxAdmin(ServerPlayer p, String id) {
        Gui.open(p, "Particles: " + id, 6, g -> {
            Data.Rank r = Data.ranks().get(id);
            if (r == null) return;
            int s = 0;
            for (Fx f : Fx.ALL) {
                if (s >= 45) break;
                boolean on = r.fx.contains(f.id);
                g.set(s++, it(f.icon, f.name, on, on ? "Allowed" : "Not allowed", "Click to toggle"), (pl, b, sh) -> {
                    if (!r.fx.remove(f.id)) r.fx.add(f.id); Data.save(); g.rebuild(); });
            }
            g.set(46, it(Items.LIME_DYE, "Allow all", false), (pl, b, sh) -> { for (Fx f : Fx.ALL) r.fx.add(f.id); Data.save(); g.rebuild(); });
            g.set(47, it(Items.GRAY_DYE, "Allow none", false), (pl, b, sh) -> { r.fx.clear(); Data.save(); g.rebuild(); });
            g.set(49, it(Items.ARROW, "Back", false), (pl, b, sh) -> rank(pl, id));
        });
    }

    static void confirm(ServerPlayer p, String id) {
        Gui.open(p, "Delete " + id + "?", 3, g -> {
            g.set(11, it(Items.RED_CONCRETE, "YES - delete rank '" + id + "'", false, "Also removed from all players"), (pl, b, sh) -> { Data.delete(id); Tick.refreshAll(pl.getServer()); admin(pl); });
            g.set(15, it(Items.LIME_CONCRETE, "No, go back", false), (pl, b, sh) -> rank(pl, id));
        });
    }

    // ===================== PLAYER (/rank) =====================
    static void player(ServerPlayer p) {
        UUID u = p.getUUID();
        Gui.open(p, "Your Rank", 6, g -> {
            List<Data.Rank> act = Data.active(u);
            if (act.isEmpty()) { g.set(22, it(Items.BARRIER, "You do not have a rank", false), null); return; }
            Data.Rank pr = act.get(0); Data.PD d = Data.pd(u); long n = System.currentTimeMillis();
            List<String> lore = new ArrayList<>();
            for (Data.Rank r : act) { long e = Data.expiry(u, r.id); lore.add(r.name + ": " + (e == 0 ? "permanent" : U.dur(e - n) + " left") + "  [" + r.id + "]"); }
            lore.add("Click: copy rank ID in chat");
            g.set(4, it(Items.NAME_TAG, rname(pr), true, lore.toArray(new String[0])), (pl, b, sh) -> U.copy(pl, pr.id));
            int s = 9;
            for (M m : ABS) {
                Data.Ab a = Data.ab(u, m.key);
                if (a == null) continue;
                Long end = d.on.get(m.key); boolean on = end != null && end > n;
                int used = 0; List<Long> L = d.used.get(m.key); if (L != null) for (long x : L) if (x > n - 3600000L) used++;
                g.set(s++, it(m.icon, U.col(m.name + ": " + (on ? "ON" : "OFF"), on ? "#55FF55" : "#FF5555"), on,
                    on ? "Time left: " + (end == Long.MAX_VALUE ? "until turned off" : U.dur(end - n)) : "Click to turn on",
                    m.key.equals("fly") ? "Flying in survival" : "Power level " + a.power,
                    "Duration per use: " + (a.minutes == 0 ? "unlimited" : a.minutes + " min"),
                    "Uses per hour: " + (a.uses == 0 ? "unlimited" : used + "/" + a.uses)), (pl, b, sh) -> {
                    String e = Tick.toggle(pl, m.key); if (e != null) err(pl, e); g.rebuild(); });
            }
            g.set(45, it(Items.FIREWORK_STAR, "Particle effect", false, "Selected: " + (d.fx.isEmpty() ? "none" : Fx.BY.containsKey(d.fx) ? Fx.BY.get(d.fx).name : d.fx), "Click to choose one"), (pl, b, sh) -> fxPlayer(pl));
            g.set(47, it(d.prefix ? Items.LIME_DYE : Items.GRAY_DYE, "Show my prefix: " + yn(d.prefix), false, "Click to toggle"), (pl, b, sh) -> {
                d.prefix = !d.prefix; Data.save(); Tick.refresh(pl); g.rebuild(); });
            g.set(53, it(Items.BARRIER, "Close", false), (pl, b, sh) -> pl.closeContainer());
        });
    }

    static void fxPlayer(ServerPlayer p) {
        UUID u = p.getUUID();
        Gui.open(p, "Choose one effect", 6, g -> {
            Data.PD d = Data.pd(u); int s = 0;
            for (Fx f : Fx.ALL) {
                if (s >= 45) break;
                if (!Data.fxAllowed(u, f.id)) continue;
                boolean sel = f.id.equals(d.fx);
                g.set(s++, it(f.icon, U.col(f.name, sel ? "#55FF55" : "#FFFFFF"), sel, sel ? "Selected - click to turn off" : "Click to select"), (pl, b, sh) -> {
                    d.fx = sel ? "" : f.id; Data.save(); g.rebuild(); });
            }
            g.set(49, it(Items.ARROW, "Back", false), (pl, b, sh) -> player(pl));
        });
    }
}
