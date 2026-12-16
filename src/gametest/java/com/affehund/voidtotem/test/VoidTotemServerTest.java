package com.affehund.voidtotem.test;

import com.affehund.voidtotem.VoidTotemFabric;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

public class VoidTotemServerTest {
    public static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    public static void rescue(ServerPlayer player) {
        player.setHealth(20);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(VoidTotemFabric.VOID_TOTEM_ITEM));
        player.setPos(0, player.level().getMinY() - 100, 0);
        player.hurtServer(player.level(), player.damageSources().fellOutOfWorld(), 1000);
        check(player.isAlive(), "Void totem must prevent lethal void damage");
        check(player.getY() >= player.level().getMinY(), "Void totem must teleport above minimum Y");
        check(player.getMainHandItem().isEmpty(), "Survival rescue must consume the totem");
    }

    private static ServerPlayer player(GameTestHelper helper) {
        var player = (ServerPlayer) helper.makeMockServerPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        player.connection = new net.minecraft.server.network.ServerGamePacketListenerImpl(helper.getLevel().getServer(), connection, player,
                net.minecraft.server.network.CommonListenerCookie.createInitial(player.getGameProfile(), false));
        for (int i = 0; i < 60; i++) player.connection.tickClientLoadTimeout();
        return player;
    }

    @GameTest
    public void rescueAndConsume(GameTestHelper helper) {
        rescue(player(helper));
        helper.succeed();
    }

    @GameTest
    public void withoutTotemDies(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.setPos(0, player.level().getMinY() - 100, 0);
        player.hurtServer(player.level(), player.damageSources().fellOutOfWorld(), 1000);
        check(!player.isAlive(), "A player without a totem must die in the void");
        helper.succeed();
    }
    @GameTest
    public void inventorySetting(GameTestHelper helper) {
        var player = player(helper);
        player.getInventory().setItem(9, new ItemStack(VoidTotemFabric.VOID_TOTEM_ITEM));
        try {
            VoidTotemFabric.CONFIG.USE_TOTEM_FROM_INVENTORY = true;
            player.setPos(0, player.level().getMinY() - 100, 0);
            player.hurtServer(player.level(), player.damageSources().fellOutOfWorld(), 1000);
            check(player.isAlive() && player.getY() >= player.level().getMinY(), "Inventory option must rescue the player");
            check(player.getInventory().getItem(9).isEmpty(), "Inventory rescue must consume the totem");
        } finally {
            VoidTotemFabric.CONFIG.USE_TOTEM_FROM_INVENTORY = false;
        }
        helper.succeed();
    }

    @GameTest
    public void inventoryDisabled(GameTestHelper helper) {
        var player = player(helper);
        player.getInventory().setItem(9, new ItemStack(VoidTotemFabric.VOID_TOTEM_ITEM));
        player.setPos(0, player.level().getMinY() - 100, 0);
        player.hurtServer(player.level(), player.damageSources().fellOutOfWorld(), 1000);
        check(!player.isAlive(), "Default config must ignore inventory totems");
        helper.succeed();
    }

    @GameTest
    public void dimensionBlocklist(GameTestHelper helper) {
        var player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(VoidTotemFabric.VOID_TOTEM_ITEM));
        String dimension = player.level().dimension().identifier().toString();
        try {
            VoidTotemFabric.CONFIG.BLOCKLISTED_DIMENSIONS.add(dimension);
            player.setPos(0, player.level().getMinY() - 100, 0);
            player.hurtServer(player.level(), player.damageSources().fellOutOfWorld(), 1000);
            check(!player.isAlive(), "Blocklisted dimension must prevent rescue");

        } finally {
            VoidTotemFabric.CONFIG.BLOCKLISTED_DIMENSIONS.remove(dimension);
        }
        helper.succeed();
    }

    @GameTest
    public void ordinaryDeathProtection(GameTestHelper helper) {
        var player = player(helper);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(VoidTotemFabric.VOID_TOTEM_ITEM));
        player.hurtServer(player.level(), player.damageSources().generic(), 1000);
        check(player.isAlive() && player.getHealth() == 1, "Offhand totem must protect against ordinary lethal damage");
        check(player.getOffhandItem().isEmpty(), "Ordinary protection must consume the totem");
        check(player.hasEffect(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE), "Ordinary activation must give fire resistance");
        helper.succeed();
    }

    @GameTest(skyAccess = true)
    public void safeGroundAndFallImmunity(GameTestHelper helper) {
        var player = player(helper);
        player.getRandom().setSeed(1234);
        var center = helper.absolutePos(new net.minecraft.core.BlockPos(3, 2, 3));
        for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++)
            player.level().setBlockAndUpdate(center.offset(x, -1, z), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        player.setPos(center.getX(), center.getY(), center.getZ());
        com.affehund.voidtotem.core.ModUtils.setLastSaveBlockPos(player);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(VoidTotemFabric.VOID_TOTEM_ITEM));
        player.setPos(center.getX(), player.level().getMinY() - 100, center.getZ());
        player.hurtServer(player.level(), player.damageSources().fellOutOfWorld(), 1000);
        check(player.isAlive() && player.position().distanceTo(net.minecraft.world.phys.Vec3.atCenterOf(center)) < 16 && player.level().getBlockState(player.blockPosition().below()).isSolid(), "Rescue must return to recorded safe ground: actual=" + player.position() + ", expected=" + center);
        player.setInvulnerableTime(0);
        player.setAbsorptionAmount(0);
        player.causeFallDamage(100, 1, player.damageSources().fall());
        check(player.isAlive(), "First landing after rescue must not cause lethal fall damage");
        check(!((com.affehund.voidtotem.core.ILivingEntityMixin)player).voidtotem$isFallDamageImmune(), "Landing must clear fall immunity");
        helper.succeed();
    }
}
