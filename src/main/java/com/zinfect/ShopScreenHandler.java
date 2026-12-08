package com.zinfect;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;

/** A chest-style gun menu. Works server-side only (no client code needed). */
public class ShopScreenHandler extends GenericContainerScreenHandler {
    private static final int SIZE = 36;
    private final SimpleInventory shop;
    private final ServerPlayerEntity viewer;

    public ShopScreenHandler(int syncId, PlayerInventory playerInv, SimpleInventory shop, ServerPlayerEntity viewer) {
        super(ScreenHandlerType.GENERIC_9X4, syncId, playerInv, shop, 4);
        this.shop = shop;
        this.viewer = viewer;
        refresh();
    }

    public static void open(ServerPlayerEntity player) {
        player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                (syncId, inv, p) -> new ShopScreenHandler(syncId, inv, new SimpleInventory(SIZE), player),
                Text.literal("Gun Shop")));
    }

    private void refresh() {
        PlayerData data = DataStore.get(viewer.getUuid());
        for (int i = 0; i < SIZE; i++) {
            shop.setStack(i, ItemStack.EMPTY);
        }
        for (int i = 0; i < Guns.ALL.size() && i < 30; i++) {
            Gun g = Guns.ALL.get(i);
            boolean owned = data.unlocked.contains(g.id());
            ItemStack stack = new ItemStack(Guns.ITEMS.get(g.id()));

            Text name = owned
                    ? Text.literal("[OWNED] " + g.name()).formatted(Formatting.GREEN)
                    : Text.literal("[LOCKED] " + g.name() + " - " + g.cost() + " stars").formatted(Formatting.RED);
            stack.set(DataComponentTypes.CUSTOM_NAME, name);

            List<Text> lore = new ArrayList<>();
            lore.add(gray(g.category() + (g.auto() ? " (full-auto)" : " (semi-auto)")));
            lore.add(gray("Damage: " + trim(g.damage()) + (g.pellets() > 1 ? " x" + g.pellets() + " pellets" : "") + "  (headshot x2)"));
            lore.add(gray("Fire rate: " + trim(g.shotsPerSecond()) + " shots/s"));
            lore.add(gray("Range: " + trim(g.range()) + " blocks"));
            lore.add(Text.literal(owned ? "Click to take this gun" : "Click to unlock (" + g.cost() + " stars)")
                    .formatted(owned ? Formatting.YELLOW : Formatting.GOLD));
            stack.set(DataComponentTypes.LORE, new LoreComponent(lore));
            shop.setStack(i, stack);
        }
        for (int i = 30; i < 35; i++) {
            ItemStack pane = new ItemStack(Items.GRAY_STAINED_GLASS_PANE);
            pane.set(DataComponentTypes.CUSTOM_NAME, Text.literal(" "));
            shop.setStack(i, pane);
        }
        ItemStack star = new ItemStack(Items.NETHER_STAR);
        star.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Your stars: " + data.stars).formatted(Formatting.GOLD));
        star.set(DataComponentTypes.LORE, new LoreComponent(List.of(gray("Survive 10:00 in a match to earn 1 star."))));
        shop.setStack(35, star);
    }

    private static Text gray(String s) {
        return Text.literal(s).formatted(Formatting.GRAY);
    }

    private static String trim(double d) {
        return d == Math.floor(d) ? String.valueOf((long) d) : String.format("%.1f", d);
    }

    private void click(Gun gun) {
        PlayerData data = DataStore.get(viewer.getUuid());
        if (data.unlocked.contains(gun.id())) {
            if (viewer.getInventory().insertStack(new ItemStack(Guns.ITEMS.get(gun.id())))) {
                viewer.sendMessage(Text.literal("Took " + gun.name()).formatted(Formatting.GREEN), true);
            } else {
                viewer.sendMessage(Text.literal("Your inventory is full!").formatted(Formatting.RED), true);
            }
        } else if (data.stars >= gun.cost()) {
            data.stars -= gun.cost();
            data.unlocked.add(gun.id());
            DataStore.save();
            viewer.sendMessage(Text.literal("Unlocked " + gun.name() + "!").formatted(Formatting.GOLD), true);
            refresh();
        } else {
            viewer.sendMessage(Text.literal("Not enough stars (" + data.stars + "/" + gun.cost() + ")").formatted(Formatting.RED), true);
        }
    }

    @Override
    public void onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity player) {
        if (slotIndex >= 0 && slotIndex < SIZE) {
            if (slotIndex < Guns.ALL.size() && slotIndex < 30) {
                click(Guns.ALL.get(slotIndex));
            }
            syncState();
            return;
        }
        super.onSlotClick(slotIndex, button, actionType, player);
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int slot) {
        return ItemStack.EMPTY;
    }
}
