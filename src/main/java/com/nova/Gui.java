package com.nova;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;

/** A chest inventory used as a button panel. Works for vanilla clients (no client mod needed). */
public class Gui extends ChestMenu {
    public interface Click { void on(ServerPlayer p, int button, boolean shift); }
    /** next chat message of a player is captured here (null = cancelled) */
    public static final Map<UUID, Consumer<String>> prompts = new ConcurrentHashMap<>();

    final int rows; final Consumer<Gui> builder; final Map<Integer, Click> acts = new HashMap<>();

    Gui(int id, Inventory inv, int rows, Consumer<Gui> builder) {
        super(type(rows), id, inv, new SimpleContainer(rows * 9), rows);
        this.rows = rows; this.builder = builder; builder.accept(this);
    }
    static MenuType<ChestMenu> type(int r) {
        return switch (r) { case 1 -> MenuType.GENERIC_9x1; case 2 -> MenuType.GENERIC_9x2; case 3 -> MenuType.GENERIC_9x3;
            case 4 -> MenuType.GENERIC_9x4; case 5 -> MenuType.GENERIC_9x5; default -> MenuType.GENERIC_9x6; };
    }
    public static void open(ServerPlayer p, String title, int rows, Consumer<Gui> b) {
        p.openMenu(new SimpleMenuProvider((id, inv, pl) -> new Gui(id, inv, rows, b), Component.literal(title)));
    }
    public void set(int slot, ItemStack st, Click c) { getContainer().setItem(slot, st); if (c != null) acts.put(slot, c); }
    public void rebuild() { getContainer().clearContent(); acts.clear(); builder.accept(this); broadcastChanges(); }

    @Override public void clicked(int slot, int button, ClickType type, Player pl) {
        if (slot >= 0 && slot < rows * 9 && pl instanceof ServerPlayer sp) {
            Click c = acts.get(slot);
            if (c != null) c.on(sp, button, type == ClickType.QUICK_MOVE);
        }
    }
    @Override public ItemStack quickMoveStack(Player p, int i) { return ItemStack.EMPTY; }

    public static ItemStack it(Item i, Component name, boolean glow, String... lore) {
        ItemStack s = new ItemStack(i);
        s.setHoverName(name.copy().withStyle(st -> st.withItalic(false)));
        CompoundTag d = s.getOrCreateTagElement("display");
        ListTag l = new ListTag();
        for (String x : lore) l.add(StringTag.valueOf(Component.Serializer.toJson(
            Component.literal(x).withStyle(st -> st.withItalic(false).withColor(ChatFormatting.GRAY)))));
        d.put("Lore", l);
        if (glow) { s.enchant(Enchantments.UNBREAKING, 1); }
        s.getOrCreateTag().putInt("HideFlags", 127);
        return s;
    }
    public static ItemStack it(Item i, String name, boolean glow, String... lore) { return it(i, Component.literal(name), glow, lore); }
}
