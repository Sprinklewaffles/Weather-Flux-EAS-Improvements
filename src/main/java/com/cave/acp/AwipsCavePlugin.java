package com.cave.acp;

import com.cave.acp.network.BroadcasterAwipsNetwork;
import com.cave.acp.network.BroadcasterAwipsNetwork.OpenWorldCanvasPayload;
import com.cave.acp.network.CaveNetwork;
import com.mojang.logging.LogUtils;
import com.weatherflux.block.EasBroadcasterBlock;
import com.weatherflux.block.EasBroadcasterBlockEntity;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import org.slf4j.Logger;

public final class AwipsCavePlugin implements ModInitializer {

    public static final String MOD_ID = "awipscaveplugin";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final ResourceKey<Block> AWIPS_CAVE_LAPTOP_KEY =
            ResourceKey.create(Registries.BLOCK, id("awips_cave_laptop"));

    public static final ResourceKey<Item> AWIPS_CAVE_LAPTOP_ITEM_KEY =
            ResourceKey.create(Registries.ITEM, id("awips_cave_laptop"));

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

    public static final BlockEntityType<AwipsCaveLaptopBlockEntity> AWIPS_CAVE_LAPTOP_BE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            id("awips_cave_laptop"),
            FabricBlockEntityTypeBuilder.create(AwipsCaveLaptopBlockEntity::new, AWIPS_CAVE_LAPTOP).build()
    );

    public static final Item AWIPS_CAVE_LAPTOP_ITEM = Registry.register(
            BuiltInRegistries.ITEM,
            id("awips_cave_laptop"),
            new BlockItem(
                    AWIPS_CAVE_LAPTOP,
                    new Item.Properties().setId(AWIPS_CAVE_LAPTOP_ITEM_KEY)
            )
    );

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
        CaveNetwork.registerCommon();
        BroadcasterAwipsNetwork.registerCommon();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(
                    Commands.literal("eas-improvements")
                            .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_OWNER))
                            .then(Commands.literal("worldcanvas")
                                    .executes(ctx -> {
                                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                                        ServerPlayNetworking.send(player, new OpenWorldCanvasPayload(
                                                player.blockPosition(),
                                                WorldCanvasData.getCountiesSnapshot(),
                                                WorldCanvasData.getTownsSnapshot()
                                        ));
                                        return 1;
                                    })
                            )
            );
        });

        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            ItemStack stack = player.getItemInHand(hand);
            if (player.isShiftKeyDown() && stack.is(AWIPS_CAVE_LAPTOP_ITEM)) {
                BlockPos pos = hitResult.getBlockPos().immutable();
                if ((Object) world.getBlockState(pos).getBlock() instanceof EasBroadcasterBlock) {
                    if (!world.isClientSide() && player instanceof ServerPlayer serverPlayer) {
                        if ((Object) world.getBlockEntity(pos) instanceof EasBroadcasterBlockEntity broadcaster) {
                            if (!broadcaster.canEdit(serverPlayer)) {
                                serverPlayer.sendSystemMessage(Component.literal("§cYou don't have permission to bind a laptop to this EAS Broadcaster."));
                                return InteractionResult.FAIL;
                            }

                            CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
                            tag.putInt("BoundEasX", pos.getX());
                            tag.putInt("BoundEasY", pos.getY());
                            tag.putInt("BoundEasZ", pos.getZ());
                            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));

                            BroadcasterAwipsData.bindPlayerTerminal(pos, serverPlayer.getUUID(), serverPlayer.getName().getString(), null);

                            serverPlayer.sendSystemMessage(Component.literal("§aBound CAVE Laptop to EAS Broadcaster (" + broadcaster.name() + ") at " + pos.toShortString()));
                        }
                    }
                    return InteractionResult.SUCCESS;
                }
            }
            return InteractionResult.PASS;
        });

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            WorldCanvasData.ensureLoaded();
            LOGGER.info("AWIPS CAVE Plugin loaded on Fabric");
        });
    }
}