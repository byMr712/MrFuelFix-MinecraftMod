package com.mr712.furnacefuelfix.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Verifies MrFuelFix quickMoveStack behavior inside a real integrated server/world. */
public class FuelFixGameTest implements FabricClientGameTest {
    private static void check(boolean cond, String msg) {
        if (!cond) {
            throw new AssertionError("[MrFuelFix test] " + msg);
        }
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        try (TestSingleplayerContext sp = ctx.worldBuilder()
                .setUseConsistentSettings(false)
                .adjustSettings(s -> s.setAllowCommands(true))
                .create()) {
            ctx.waitTicks(40);
            sp.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().get(0);
                player.getInventory().clearContent();

                // 1. Input slot occupied with raw iron, shift-click coal -> goes to fuel slot (1)
                SimpleContainer inv = new SimpleContainer(3);
                inv.setItem(0, new ItemStack(Items.RAW_IRON, 16));
                player.getInventory().setItem(0, new ItemStack(Items.COAL, 10));
                FurnaceMenu menu = new FurnaceMenu(1, player.getInventory(), inv, new SimpleContainerData(4));
                menu.quickMoveStack(player, 30); // hotbar slot 0
                check(inv.getItem(1).is(Items.COAL) && inv.getItem(1).getCount() == 10,
                        "coal goes to fuel slot when input is occupied");

                // 2. Input slot full of oak logs (64), shift-click oak logs -> goes to fuel slot (1)
                inv.setItem(0, new ItemStack(Items.OAK_LOG, 64));
                inv.setItem(1, ItemStack.EMPTY);
                player.getInventory().setItem(0, new ItemStack(Items.OAK_LOG, 12));
                menu.quickMoveStack(player, 30);
                check(inv.getItem(1).is(Items.OAK_LOG) && inv.getItem(1).getCount() == 12,
                        "dual-purpose oak logs go to fuel slot when input is full");

                // 3. Both input (iron) and fuel (coal 64) occupied, shift-click planks -> hotbar/inv swap, not crash
                inv.setItem(0, new ItemStack(Items.RAW_IRON, 16));
                inv.setItem(1, new ItemStack(Items.COAL, 64));
                player.getInventory().setItem(0, new ItemStack(Items.OAK_PLANKS, 8));
                menu.quickMoveStack(player, 30);
                check(inv.getItem(0).is(Items.RAW_IRON) && inv.getItem(1).is(Items.COAL),
                        "full furnace slots stay untouched when shift-clicking planks");
                check(!player.getInventory().getItem(0).is(Items.OAK_PLANKS),
                        "planks swapped to inventory when furnace slots are full");

                // 4. Non-furnace item (dirt) falls back to vanilla inventory swap
                player.getInventory().setItem(0, new ItemStack(Items.DIRT, 5));
                menu.quickMoveStack(player, 30);
                check(!player.getInventory().getItem(0).is(Items.DIRT),
                        "dirt swaps to inventory cleanly");

                // 5. Empty input + empty fuel, shift-click 20 oak logs -> fills input first
                inv.setItem(0, ItemStack.EMPTY);
                inv.setItem(1, ItemStack.EMPTY);
                player.getInventory().setItem(0, new ItemStack(Items.OAK_LOG, 20));
                menu.quickMoveStack(player, 30);
                check(inv.getItem(0).is(Items.OAK_LOG) && inv.getItem(0).getCount() == 20,
                        "oak logs fill empty input slot first");

                // 6. Partially full input (60 logs), shift-click 10 logs -> 4 to input, 6 to fuel
                inv.setItem(0, new ItemStack(Items.OAK_LOG, 60));
                inv.setItem(1, ItemStack.EMPTY);
                player.getInventory().setItem(0, new ItemStack(Items.OAK_LOG, 10));
                menu.quickMoveStack(player, 30);
                check(inv.getItem(0).getCount() == 64 && inv.getItem(1).is(Items.OAK_LOG) && inv.getItem(1).getCount() == 6,
                        "dual-purpose logs split overflow into fuel slot");

                player.getInventory().clearContent();
                System.out.println("[MrFuelFix test] 6/6 checks passed!");
            });
        }
    }
}
