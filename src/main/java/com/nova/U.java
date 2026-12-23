package com.nova;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.*;
import net.minecraft.server.level.ServerPlayer;

public class U {
    public static int rgb(String hex) {
        try { return Integer.parseInt(hex.replace("#", ""), 16) & 0xFFFFFF; } catch (Exception e) { return 0xFFFFFF; }
    }
    public static MutableComponent col(String text, String hex) {
        return Component.literal(text).withStyle(Style.EMPTY.withColor(TextColor.fromRgb(rgb(hex))));
    }
    /** converts &c style color codes into a component */
    public static MutableComponent amp(String s) {
        MutableComponent out = Component.empty(); Style st = Style.EMPTY; StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '&' && i + 1 < s.length()) {
                ChatFormatting f = ChatFormatting.getByCode(Character.toLowerCase(s.charAt(i + 1)));
                if (f != null) {
                    if (b.length() > 0) { out.append(Component.literal(b.toString()).setStyle(st)); b.setLength(0); }
                    st = f == ChatFormatting.RESET ? Style.EMPTY : (f.isColor() ? Style.EMPTY.withColor(f) : st.applyFormat(f));
                    i++; continue;
                }
            }
            b.append(c);
        }
        if (b.length() > 0) out.append(Component.literal(b.toString()).setStyle(st));
        return out;
    }
    public static String dur(long ms) {
        if (ms < 60000) return Math.max(ms / 1000, 0) + "s";
        long m = ms / 60000, d = m / 1440, h = (m % 1440) / 60; m %= 60;
        return d > 0 ? d + "d " + h + "h" : h > 0 ? h + "h " + m + "m" : m + "m";
    }
    /** chat line with a click-to-copy rank id */
    public static MutableComponent idLine(String id) {
        return Component.literal("Rank ID: ").withStyle(ChatFormatting.GRAY).append(
            Component.literal("[" + id + "]").withStyle(s -> s.withColor(ChatFormatting.AQUA)
                .withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, id))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Click to copy")))));
    }
    public static void copy(ServerPlayer p, String id) { p.sendSystemMessage(idLine(id)); }
}
