package com.affehund.voidtotem;

import com.affehund.voidtotem.config.VoidTotemAutoConfig;
import com.affehund.voidtotem.network.TotemEffectPacket;
import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.serializer.Toml4jConfigSerializer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.storage.loot.providers.number.ints.ConstantValue;
import net.minecraft.world.item.*;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.providers.number.ints.BinomialDistributionGenerator;

public class VoidTotemFabric implements ModInitializer {

    public static final Item VOID_TOTEM_ITEM = new Item(new Item.Properties()
            .setId(ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(ModConstants.MOD_ID, ModConstants.ITEM_VOID_TOTEM)))
            .stacksTo(1).rarity(Rarity.UNCOMMON));
    public static final SimpleParticleType VOID_TOTEM_PARTICLE = FabricParticleTypes.simple();

    public static VoidTotemAutoConfig CONFIG;

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.clientboundPlay().register(TotemEffectPacket.TYPE, TotemEffectPacket.STREAM_CODEC);

        Registry.register(BuiltInRegistries.ITEM, Identifier.fromNamespaceAndPath(ModConstants.MOD_ID, ModConstants.ITEM_VOID_TOTEM), VOID_TOTEM_ITEM);
        Registry.register(BuiltInRegistries.PARTICLE_TYPE, Identifier.fromNamespaceAndPath(ModConstants.MOD_ID, "void_totem"), VOID_TOTEM_PARTICLE);
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(entries -> entries.insertAfter(new ItemStack(Items.TOTEM_OF_UNDYING), VOID_TOTEM_ITEM));

        AutoConfig.register(VoidTotemAutoConfig.class, Toml4jConfigSerializer::new);
        CONFIG = AutoConfig.getConfigHolder(VoidTotemAutoConfig.class).getConfig();

        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            if (source.isBuiltin() && BuiltInLootTables.END_CITY_TREASURE.equals(key)) {
                LootPool.Builder poolBuilder = LootPool.lootPool().add(LootItem.lootTableItem(VOID_TOTEM_ITEM))
                        .setRolls(Holder.direct(new BinomialDistributionGenerator(Holder.direct(new ConstantValue(1)),
                                Holder.direct(new net.minecraft.world.level.storage.loot.providers.number.floats.ConstantValue(0.25F)))));
                tableBuilder.withPool(poolBuilder);
            }
        });
    }
}
