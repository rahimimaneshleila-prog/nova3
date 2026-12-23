package com.nova;

import java.util.*;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.server.ServerLifecycleHooks;

@Mod.EventBusSubscriber(modid = "nova")
public class Tick {
    static long t = 0;
    static final Set<UUID> FLY = new HashSet<>();

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        MinecraftServer s = ServerLifecycleHooks.getCurrentServer();
        if (s == null) return;
        t++;
        if (t % 2 == 0) for (ServerPlayer p : s.getPlayerList().getPlayers()) fx(p);
        if (t % 20 == 0) for (ServerPlayer p : new ArrayList<>(s.getPlayerList().getPlayers())) sec(p);
    }

    static void fx(ServerPlayer p) {
        Data.PD d = Data.pd(p.getUUID());
        if (d.fx.isEmpty() || p.isSpectator() || p.isInvisible()) return;
        if (!Data.fxAllowed(p.getUUID(), d.fx)) { d.fx = ""; Data.save(); return; }
        Fx f = Fx.BY.get(d.fx);
        if (f != null) f.render(p, t);
    }

    /** once per second: expiry, ability timers, effects, flight */
    static void sec(ServerPlayer p) {
        UUID u = p.getUUID(); Data.PD d = Data.pd(u); long n = System.currentTimeMillis();
        List<String> gone = Data.purge(u);
        if (!gone.isEmpty()) {
            for (String g : gone) p.sendSystemMessage(Component.literal("Your rank '" + g + "' has expired.").withStyle(ChatFormatting.RED));
            refresh(p);
        }
        boolean fly = false, ch = false;
        for (Iterator<Map.Entry<String, Long>> it = d.on.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<String, Long> en = it.next(); String k = en.getKey(); Data.Ab a = Data.ab(u, k);
            if (a == null || en.getValue() <= n) {
                it.remove(); ch = true;
                p.sendSystemMessage(Component.literal(Screens.name(k) + " turned off (" + (a == null ? "no longer available" : "time is up") + ").").withStyle(ChatFormatting.YELLOW));
            } else if (k.equals("fly")) fly = true;
            else effect(p, k, a);
        }
        if (ch) Data.save();
        setFly(p, fly);
    }

    static void effect(ServerPlayer p, String k, Data.Ab a) {
        MobEffect m = ForgeRegistries.MOB_EFFECTS.getValue(new ResourceLocation("minecraft", k));
        if (m != null && !m.isInstantenous()) p.addEffect(new MobEffectInstance(m, 80, Math.max(0, a.power - 1), false, false, true));
    }

    static void setFly(ServerPlayer p, boolean on) {
        UUID u = p.getUUID();
        if (on && !FLY.contains(u)) { FLY.add(u); p.getAbilities().mayfly = true; p.onUpdateAbilities(); }
        else if (!on && FLY.contains(u)) {
            FLY.remove(u);
            if (!p.isCreative() && !p.isSpectator()) {
                p.getAbilities().mayfly = false; p.getAbilities().flying = false; p.onUpdateAbilities();
                if (!p.onGround()) p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 160, 0, false, false));
            }
        }
    }

    /** turn an ability on/off for the player. returns an error text or null */
    public static String toggle(ServerPlayer p, String key) {
        UUID u = p.getUUID(); Data.PD d = Data.pd(u); Data.Ab a = Data.ab(u, key); long n = System.currentTimeMillis();
        if (a == null) return "Not available for your rank.";
        Long end = d.on.get(key);
        if (end != null && end > n) { d.on.remove(key); Data.save(); sec(p); return null; }
        if (a.uses > 0) {
            List<Long> L = d.used.computeIfAbsent(key, k -> new ArrayList<>());
            L.removeIf(x -> x < n - 3600000L);
            if (L.size() >= a.uses) return "Hourly limit reached (" + a.uses + " per hour). Try again in " + ((L.get(0) + 3600000L - n) / 60000 + 1) + " min.";
            L.add(n);
        }
        d.on.put(key, a.minutes > 0 ? n + a.minutes * 60000L : Long.MAX_VALUE);
        Data.save(); sec(p);
        return null;
    }

    // ---------- names / chat ----------
    static Component fmt(Player p, Component base) {
        Data.Rank r = Data.primary(p.getUUID());
        if (r == null) return base;
        MutableComponent c = Component.empty();
        if (Data.pd(p.getUUID()).prefix && !r.prefix.isEmpty()) c.append(U.col(r.prefix + " ", r.color));
        c.append(base.copy().withStyle(Style.EMPTY.withColor(TextColor.fromRgb(U.rgb(r.color)))));
        return c;
    }
    @SubscribeEvent public static void nameFmt(PlayerEvent.NameFormat e) { e.setDisplayname(fmt(e.getEntity(), e.getDisplayname())); }
    @SubscribeEvent public static void tabFmt(PlayerEvent.TabListNameFormat e) { e.setDisplayName(fmt(e.getEntity(), e.getEntity().getName())); }

    public static void refresh(ServerPlayer p) { p.refreshDisplayName(); p.refreshTabListName(); }
    public static void refreshAll(MinecraftServer s) { if (s != null) for (ServerPlayer p : s.getPlayerList().getPlayers()) refresh(p); }
    public static void changed(MinecraftServer s, UUID u, String msg) {
        ServerPlayer p = s.getPlayerList().getPlayer(u);
        if (p != null) { refresh(p); p.sendSystemMessage(Component.literal(msg).withStyle(ChatFormatting.GREEN)); sec(p); }
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        UUID u = p.getUUID();
        for (String g : Data.purge(u)) p.sendSystemMessage(Component.literal("Your rank '" + g + "' expired while you were away.").withStyle(ChatFormatting.RED));
        if (!p.isCreative() && !p.isSpectator() && p.getAbilities().mayfly && !Data.flyActive(u)) {
            p.getAbilities().mayfly = false; p.getAbilities().flying = false; p.onUpdateAbilities();
        }
        refresh(p);
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e) { FLY.remove(e.getEntity().getUUID()); }

    @SubscribeEvent
    public static void chat(ServerChatEvent e) {
        ServerPlayer p = e.getPlayer();
        var cb = Gui.prompts.remove(p.getUUID());
        if (cb != null) {
            e.setCanceled(true);
            String m = e.getRawText();
            p.getServer().execute(() -> cb.accept(m.equalsIgnoreCase("cancel") ? null : m));
            return;
        }
        if (Data.chatColors(p.getUUID())) e.setMessage(U.amp(e.getRawText()));
    }
}
