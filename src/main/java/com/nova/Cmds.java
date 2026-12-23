package com.nova;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "nova")
public class Cmds {
    @SubscribeEvent
    public static void reg(RegisterCommandsEvent e) {
        CommandDispatcher<CommandSourceStack> d = e.getDispatcher();
        d.register(Commands.literal("rank").executes(c -> { Screens.player(c.getSource().getPlayerOrException()); return 1; }));
        LiteralArgumentBuilder<CommandSourceStack> n = Commands.literal("nova").requires(s -> s.hasPermission(2))
            .executes(c -> { Screens.admin(c.getSource().getPlayerOrException()); return 1; });
        n.then(Commands.literal("reload").executes(c -> { Data.load(); ok(c, "Nova reloaded."); return 1; }));
        n.then(Commands.literal("list").executes(c -> {
            for (Data.Rank r : Data.ranks().values()) c.getSource().sendSuccess(() -> U.idLine(r.id).append(Component.literal("  " + r.name + "  prio " + r.priority)), false);
            return 1; }));
        n.then(Commands.literal("create").then(Commands.argument("id", StringArgumentType.word()).executes(c -> {
            String err = Data.create(StringArgumentType.getString(c, "id").toLowerCase());
            if (err != null) { c.getSource().sendFailure(Component.literal(err)); return 0; }
            ok(c, "Rank created. Open /nova to edit it."); return 1; })));
        n.then(Commands.literal("delete").then(Commands.argument("id", StringArgumentType.word()).executes(c -> {
            Data.delete(StringArgumentType.getString(c, "id")); Tick.refreshAll(c.getSource().getServer()); ok(c, "Rank deleted."); return 1; })));
        n.then(user());
        d.register(n);
        // LuckPerms-style commands so shop bots can keep using:  lp user <player> parent addtemp <rank> 30d accumulate
        if (Data.lp()) d.register(Commands.literal("lp").requires(s -> s.hasPermission(2)).then(user()));
    }

    static RequiredArgumentBuilder<CommandSourceStack, String> rankArg() { return Commands.argument("rank", StringArgumentType.word()); }

    static LiteralArgumentBuilder<CommandSourceStack> user() {
        LiteralArgumentBuilder<CommandSourceStack> par = Commands.literal("parent");
        par.then(Commands.literal("add").then(rankArg().executes(c -> go(c, "add", rank(c), 0, ""))));
        par.then(Commands.literal("set").then(rankArg().executes(c -> go(c, "set", rank(c), 0, ""))));
        par.then(Commands.literal("remove").then(rankArg().executes(c -> go(c, "remove", rank(c), 0, ""))));
        par.then(Commands.literal("clear").executes(c -> go(c, "clear", "", 0, "")));
        par.then(Commands.literal("addtemp").then(rankArg().then(Commands.argument("time", StringArgumentType.word())
            .executes(c -> temp(c, ""))
            .then(Commands.argument("mode", StringArgumentType.word()).executes(c -> temp(c, StringArgumentType.getString(c, "mode")))))));
        return Commands.literal("user").then(Commands.argument("player", StringArgumentType.word())
            .then(par).then(Commands.literal("info").executes(Cmds::info)));
    }

    static String rank(CommandContext<CommandSourceStack> c) { return StringArgumentType.getString(c, "rank").toLowerCase(); }
    static void ok(CommandContext<CommandSourceStack> c, String m) { c.getSource().sendSuccess(() -> Component.literal(m), true); }

    static UUID uuid(MinecraftServer s, String name) {
        ServerPlayer o = s.getPlayerList().getPlayerByName(name);
        if (o != null) return o.getUUID();
        return s.getProfileCache().get(name).map(GameProfile::getId).orElse(null);
    }

    static int temp(CommandContext<CommandSourceStack> c, String mode) {
        long ms = Data.parseDur(StringArgumentType.getString(c, "time"));
        if (ms < 0) { c.getSource().sendFailure(Component.literal("Bad duration. Examples: 30d, 12h, 1mo, 1d12h")); return 0; }
        return go(c, "addtemp", rank(c), ms, mode.toLowerCase());
    }

    static int go(CommandContext<CommandSourceStack> c, String act, String rank, long ms, String mode) {
        CommandSourceStack s = c.getSource(); String name = StringArgumentType.getString(c, "player"); UUID u = uuid(s.getServer(), name);
        if (u == null) { s.sendFailure(Component.literal("Unknown player: " + name)); return 0; }
        String err = null;
        switch (act) {
            case "add" -> err = Data.grant(u, rank, 0, "add");
            case "addtemp" -> err = Data.grant(u, rank, ms, mode);
            case "set" -> { Data.clear(u); err = Data.grant(u, rank, 0, "add"); }
            case "remove" -> err = Data.remove(u, rank);
            default -> Data.clear(u);
        }
        if (err != null) { s.sendFailure(Component.literal(err)); return 0; }
        Tick.changed(s.getServer(), u, "Your rank was updated.");
        s.sendSuccess(() -> Component.literal("OK: " + act + " " + rank + " -> " + name), true);
        return 1;
    }

    static int info(CommandContext<CommandSourceStack> c) {
        String name = StringArgumentType.getString(c, "player"); UUID u = uuid(c.getSource().getServer(), name);
        if (u == null) { c.getSource().sendFailure(Component.literal("Unknown player: " + name)); return 0; }
        long n = System.currentTimeMillis();
        for (Data.Grant g : Data.pd(u).grants) {
            String t = g.exp == 0 ? "permanent" : (g.exp > n ? U.dur(g.exp - n) + " left" : "expired");
            c.getSource().sendSuccess(() -> Component.literal(name + ": " + g.rank + " - " + t), false);
        }
        return 1;
    }
}
