package com.cave.acp;

import com.cave.acp.network.ModNetworking;
import com.mojang.logging.LogUtils;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.network.chat.Component;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import org.slf4j.Logger;

public final class AwipsCavePlugin implements ModInitializer {

    public static final String MOD_ID = "awipscaveplugin";
    public static final Logger LOGGER = LogUtils.getLogger();

    // Block registry key
    public static final ResourceKey<Block> AWIPS_CAVE_LAPTOP_KEY =
            ResourceKey.create(Registries.BLOCK, id("awips_cave_laptop"));

    // Item registry key
    public static final ResourceKey<Item> AWIPS_CAVE_LAPTOP_ITEM_KEY =
            ResourceKey.create(Registries.ITEM, id("awips_cave_laptop"));

    // Laptop block
    public static final Block AWIPS_CAVE_LAPTOP = Registry.register(
            BuiltInRegistries.BLOCK,
            id("awips_cave_laptop"),
            new AwipsCaveLaptopBlock(
                    BlockBehaviour.Properties.of()
                            .setId(AWIPS_CAVE_LAPTOP_KEY)
                            .mapColor(MapColor.STONE)
                            .strength(2.0f)
                            .noOcclusion()
            )
    );

    // Laptop item
    public static final Item AWIPS_CAVE_LAPTOP_ITEM = Registry.register(
            BuiltInRegistries.ITEM,
            id("awips_cave_laptop"),
            new BlockItem(
                    AWIPS_CAVE_LAPTOP,
                    new Item.Properties().setId(AWIPS_CAVE_LAPTOP_ITEM_KEY)
            )
    );

    // Creative mode tab
    public static final CreativeModeTab AWIPS_CAVE_TAB = Registry.register(
            BuiltInRegistries.CREATIVE_MODE_TAB,
            id("awips_cave_tab"),
            CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                    .title(Component.translatable("itemGroup.acp"))
                    .icon(() -> AWIPS_CAVE_LAPTOP_ITEM.getDefaultInstance())
                    .displayItems((parameters, output) ->
                            output.accept(AWIPS_CAVE_LAPTOP_ITEM))
                    .build()
    );

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ModNetworking.registerCommon();

        ServerLifecycleEvents.SERVER_STARTED.register(server ->
                LOGGER.info("AWIPS CAVE Plugin loaded on Fabric"));
    }
}