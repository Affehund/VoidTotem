package com.affehund.voidtotem.test;

import com.affehund.voidtotem.VoidTotemFabric;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

public class VoidTotemClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext sp = context.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            sp.getServer().runCommand("gamemode survival @a");
            sp.getServer().runOnServer(server -> {
                var recipe = ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath("voidtotem", "totem_of_void_undying"));
                VoidTotemServerTest.check(server.getRecipeManager().byKey(recipe).isPresent(), "Totem crafting recipe must load");
                var player = server.getPlayerList().getPlayers().getFirst();
                // Moving the server-side entity directly avoids a pending teleport acknowledgement.
                VoidTotemServerTest.rescue(player);
            });
            context.waitTicks(40);
            sp.getServer().runCommand("tp @a 0 100 0");
            sp.getServer().runCommand("gamemode creative @a");
            sp.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(VoidTotemFabric.VOID_TOTEM_ITEM)));
            context.waitTicks(20);
            context.runOnClient(client -> {
                VoidTotemServerTest.check(client.player.getMainHandItem().is(VoidTotemFabric.VOID_TOTEM_ITEM), "Client must receive the totem item");
                var state = new net.minecraft.client.renderer.item.ItemStackRenderState();
                client.getItemModelResolver().updateForLiving(state, client.player.getMainHandItem(), net.minecraft.world.item.ItemDisplayContext.GUI, client.player);
                VoidTotemServerTest.check(!state.isEmpty(), "Totem must have a baked item model");
                var material = state.pickParticleMaterial(client.player.getRandom());
                VoidTotemServerTest.check(material != null && material.sprite().contents().name().toString().equals("voidtotem:item/totem_of_void_undying"), "Totem model must use its own texture");
                client.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(client.player));
            });
            context.waitTicks(10);
            context.takeScreenshot("void-totem-inventory");
            context.runOnClient(client -> client.gui.setScreen(me.shedaniel.autoconfig.AutoConfigClient.getConfigScreen(com.affehund.voidtotem.config.VoidTotemAutoConfig.class, client.gui.screen()).get()));
            context.waitTicks(10);
            context.takeScreenshot("void-totem-config");
        }
    }
}
