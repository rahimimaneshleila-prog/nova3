package com.nova;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.logging.LogUtils;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraftforge.fml.loading.FMLPaths;

/** Ranks, grants and per-player state. Everything is stored in config/nova/data.json */
public class Data {
    public static class Ab { public boolean enabled = true; public int power = 1, minutes = 10, uses = 0; }
    public static class Rank {
        public String id, name = "", color = "#FFAA00", prefix = "";
        public int priority = 0;
        public boolean chatColors = false;
        public Map<String, Ab> ab = new LinkedHashMap<>();
        public Set<String> fx = new LinkedHashSet<>();
    }
    public static class Grant { public String rank; public long exp; }           // exp 0 = permanent
    public static class PD {
        public List<Grant> grants = new ArrayList<>();
        public Map<String, Long> on = new HashMap<>();                           // active ability -> end millis
        public Map<String, List<Long>> used = new HashMap<>();                  // ability -> use timestamps
        public String fx = "";
        public boolean prefix = true;
    }
    static class Store {
        boolean lpCompat = true;
        Map<String, Rank> ranks = new LinkedHashMap<>();
        Map<String, PD> players = new HashMap<>();
    }

    static Store S = new Store();
    static final Gson G = new GsonBuilder().setPrettyPrinting().create();

    static Path file() { return FMLPaths.CONFIGDIR.get().resolve("nova").resolve("data.json"); }
    public static Map<String, Rank> ranks() { return S.ranks; }
    public static boolean lp() { return S.lpCompat; }

    public static synchronized void load() {
        try {
            Path f = file();
            if (Files.exists(f)) {
                Store s = G.fromJson(Files.readString(f), Store.class);
                if (s != null) {
                    if (s.ranks == null) s.ranks = new LinkedHashMap<>();
                    if (s.players == null) s.players = new HashMap<>();
                    S = s;
                }
            }
        } catch (Exception e) { LogUtils.getLogger().error("Nova: cannot read data.json", e); }
        if (S.ranks.isEmpty()) {
            Rank r = new Rank();
            r.id = "premium"; r.name = "Premium"; r.prefix = "[Premium]"; r.color = "#FFAA00"; r.priority = 10; r.chatColors = true;
            Ab fly = new Ab(); fly.minutes = 30; fly.uses = 4; r.ab.put("fly", fly);
            Ab speed = new Ab(); speed.power = 2; speed.minutes = 15; r.ab.put("speed", speed);
            Ab nv = new Ab(); nv.minutes = 30; r.ab.put("night_vision", nv);
            for (Fx f : Fx.ALL) { if (r.fx.size() >= 10) break; r.fx.add(f.id); }
            S.ranks.put(r.id, r);
            save();
        }
    }

    public static synchronized void save() {
        try {
            Path f = file();
            Files.createDirectories(f.getParent());
            Files.writeString(f, G.toJson(S));
        } catch (Exception e) { LogUtils.getLogger().error("Nova: cannot save data.json", e); }
    }

    public static synchronized PD pd(UUID u) { return S.players.computeIfAbsent(u.toString(), k -> new PD()); }

    /** removes expired grants, returns their rank ids */
    public static List<String> purge(UUID u) {
        PD d = pd(u); long n = System.currentTimeMillis(); List<String> out = new ArrayList<>();
        d.grants.removeIf(g -> { boolean x = g.exp != 0 && g.exp <= n; if (x) out.add(g.rank); return x; });
        if (!out.isEmpty()) save();
        return out;
    }

    public static List<Rank> active(UUID u) {
        long n = System.currentTimeMillis(); List<Rank> l = new ArrayList<>();
        for (Grant g : pd(u).grants) if (g.exp == 0 || g.exp > n) { Rank r = S.ranks.get(g.rank); if (r != null) l.add(r); }
        l.sort((a, b) -> b.priority - a.priority);
        return l;
    }
    public static Rank primary(UUID u) { List<Rank> l = active(u); return l.isEmpty() ? null : l.get(0); }
    public static Ab ab(UUID u, String key) { for (Rank r : active(u)) { Ab a = r.ab.get(key); if (a != null && a.enabled) return a; } return null; }
    public static boolean fxAllowed(UUID u, String id) { for (Rank r : active(u)) if (r.fx.contains(id)) return true; return false; }
    public static boolean chatColors(UUID u) { for (Rank r : active(u)) if (r.chatColors) return true; return false; }
    public static boolean flyActive(UUID u) { Long e = pd(u).on.get("fly"); return e != null && e > System.currentTimeMillis() && ab(u, "fly") != null; }
    public static long expiry(UUID u, String rank) { for (Grant g : pd(u).grants) if (g.rank.equals(rank)) return g.exp; return -1; }

    /** mode: add | addtemp | accumulate | replace. returns error text or null */
    public static String grant(UUID u, String rank, long ms, String mode) {
        if (!S.ranks.containsKey(rank)) return "Unknown rank '" + rank + "'. Create it first: /nova create " + rank;
        PD d = pd(u); purge(u); long n = System.currentTimeMillis(); Grant g = null;
        for (Grant x : d.grants) if (x.rank.equals(rank)) g = x;
        if (g == null) { g = new Grant(); g.rank = rank; g.exp = ms > 0 ? n + ms : 0; d.grants.add(g); }
        else if (ms <= 0) g.exp = 0;
        else if (mode.equals("accumulate")) { if (g.exp != 0) g.exp += ms; }
        else if (mode.equals("replace")) g.exp = n + ms;
        else return "Player already has '" + rank + "'. Add 'accumulate' or 'replace' at the end of the command.";
        save();
        return null;
    }
    public static String remove(UUID u, String rank) {
        boolean x = pd(u).grants.removeIf(g -> g.rank.equals(rank));
        save();
        return x ? null : "Player does not have rank '" + rank + "'";
    }
    public static void clear(UUID u) { pd(u).grants.clear(); save(); }

    public static String create(String id) {
        if (!id.matches("[a-z0-9_]{1,24}")) return "Rank ID must be 1-24 chars: a-z, 0-9, _";
        if (S.ranks.containsKey(id)) return "Rank already exists";
        Rank r = new Rank(); r.id = id; r.name = Character.toUpperCase(id.charAt(0)) + id.substring(1); r.prefix = "[" + r.name + "]";
        S.ranks.put(id, r); save();
        return null;
    }
    public static void delete(String id) {
        S.ranks.remove(id);
        for (PD d : S.players.values()) d.grants.removeIf(g -> g.rank.equals(id));
        save();
    }

    /** "30d", "1d12h", "3mo" ... -> millis, or -1 */
    public static long parseDur(String s) {
        Matcher m = Pattern.compile("(\\d+)(mo|y|w|d|h|m|s)").matcher(s.toLowerCase());
        long t = 0; int end = 0;
        while (m.find()) {
            if (m.start() != end) return -1;
            end = m.end();
            long v = Long.parseLong(m.group(1));
            switch (m.group(2)) {
                case "s" -> t += v * 1000L;
                case "m" -> t += v * 60000L;
                case "h" -> t += v * 3600000L;
                case "d" -> t += v * 86400000L;
                case "w" -> t += v * 604800000L;
                case "mo" -> t += v * 2592000000L;
                default -> t += v * 31536000000L;
            }
        }
        return end == s.length() && t > 0 ? t : -1;
    }
}
