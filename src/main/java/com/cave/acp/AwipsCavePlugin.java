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
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

import net.minecraft.core.BlockPos;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;

import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.MapColor;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;

import java.util.List;

import org.slf4j.Logger;

import java.util.ArrayList;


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

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static BlockState buildBroadcasterPlacementState(Block block, BlockPlaceContext ctx) {
        BlockState state = block.defaultBlockState();
        Direction facing = ctx.getHorizontalDirection().getOpposite();
        for (Property<?> prop : state.getProperties()) {
            if (prop.getName().equals("facing") && prop.getValueClass() == Direction.class) {
                if (prop.getPossibleValues().contains(facing)) {
                    state = state.setValue((Property) prop, facing);
                }
                break;
            }
        }
        return state;
    }

    private static WorldCanvasData.Town findTown(
            List<WorldCanvasData.Town> towns,
            String name,
            CommandSourceStack source
    ) {
        List<WorldCanvasData.Town> matches = towns.stream()
                .filter(town -> town.name.equalsIgnoreCase(name))
                .toList();

        if (matches.isEmpty()) {
            source.sendFailure(
                    Component.literal("No town found with the name: " + name)
            );
            return null;
        }

        if (matches.size() > 1) {
            source.sendFailure(
                    Component.literal("Multiple towns have that name.")
            );
            return null;
        }

        return matches.get(0);
    }

    private static WorldCanvasData.County findCounty(
            List<WorldCanvasData.County> counties,
            String name,
            CommandSourceStack source
    ) {
        List<WorldCanvasData.County> matches = counties.stream()
                .filter(county -> county.name.equalsIgnoreCase(name))
                .toList();

        if (matches.isEmpty()) {
            source.sendFailure(
                    Component.literal("No county found with the name: " + name)
            );
            return null;
        }

        if (matches.size() > 1) {
            source.sendFailure(
                    Component.literal("Multiple counties have that name.")
            );
            return null;
        }

        return matches.get(0);
    }

    public static boolean removeTown(String id) {
        List<WorldCanvasData.Town> towns = WorldCanvasData.getTownsSnapshot();

        boolean removed = towns.removeIf(
                town -> town.id.equalsIgnoreCase(id)
        );

        if (removed) {
            WorldCanvasData.replaceAll(
                    WorldCanvasData.getCountiesSnapshot(),
                    towns
            );
        }

        return removed;
    }

    private static boolean polygonsOverlap(
            List<WorldCanvasData.Vertex> a,
            List<WorldCanvasData.Vertex> b
    ) {

        if (a.size() < 3 || b.size() < 3) {
            return false;
        }

        // Check whether any polygon edges intersect.
        for (int i = 0; i < a.size(); i++) {

            WorldCanvasData.Vertex a1 = a.get(i);
            WorldCanvasData.Vertex a2 = a.get((i + 1) % a.size());

            for (int j = 0; j < b.size(); j++) {

                WorldCanvasData.Vertex b1 = b.get(j);
                WorldCanvasData.Vertex b2 = b.get((j + 1) % b.size());

                if (segmentsIntersect(a1, a2, b1, b2)) {
                    return true;
                }
            }
        }

        // Check whether one polygon is inside the other.
        return pointInsidePolygon(a.get(0), b)
                || pointInsidePolygon(b.get(0), a);
    }

    private static boolean segmentsIntersect(
            WorldCanvasData.Vertex a,
            WorldCanvasData.Vertex b,
            WorldCanvasData.Vertex c,
            WorldCanvasData.Vertex d
    ) {
        long o1 = orientation(a, b, c);
        long o2 = orientation(a, b, d);
        long o3 = orientation(c, d, a);
        long o4 = orientation(c, d, b);

        // Proper intersection
        if (((o1 > 0 && o2 < 0) || (o1 < 0 && o2 > 0))
                && ((o3 > 0 && o4 < 0) || (o3 < 0 && o4 > 0))) {
            return true;
        }

        // Collinear intersections and touching endpoints
        return (o1 == 0 && onSegment(a, c, b))
                || (o2 == 0 && onSegment(a, d, b))
                || (o3 == 0 && onSegment(c, a, d))
                || (o4 == 0 && onSegment(c, b, d));
    }

    private static long orientation(
            WorldCanvasData.Vertex a,
            WorldCanvasData.Vertex b,
            WorldCanvasData.Vertex c
    ) {
        return ((long) b.x() - a.x()) * ((long) c.z() - a.z())
                - ((long) b.z() - a.z()) * ((long) c.x() - a.x());
    }

    private static boolean onSegment(
            WorldCanvasData.Vertex a,
            WorldCanvasData.Vertex b,
            WorldCanvasData.Vertex c
    ) {
        return b.x() >= Math.min(a.x(), c.x())
                && b.x() <= Math.max(a.x(), c.x())
                && b.z() >= Math.min(a.z(), c.z())
                && b.z() <= Math.max(a.z(), c.z());
    }

    private static boolean pointInsidePolygon(
            WorldCanvasData.Vertex point,
            List<WorldCanvasData.Vertex> polygon
    ) {
        boolean inside = false;

        for (int i = 0, j = polygon.size() - 1;
             i < polygon.size();
             j = i++) {

            WorldCanvasData.Vertex a = polygon.get(i);
            WorldCanvasData.Vertex b = polygon.get(j);

            if ((a.z() > point.z()) != (b.z() > point.z())) {

                double intersectionX =
                        ((double) b.x() - a.x())
                                * ((double) point.z() - a.z())
                                / ((double) b.z() - a.z())
                                + a.x();

                if (point.x() < intersectionX) {
                    inside = !inside;
                }
            }
        }

        return inside;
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
                            .then(Commands.literal("spc")
                                    .then(Commands.argument("player", EntityArgument.player())
                                            .executes(ctx -> {
                                                ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                                boolean granted = BroadcasterAwipsData.grantSpcRole(target.getUUID());
                                                BlockPos boundPos = BroadcasterAwipsData.findBoundBroadcasterForPlayer(target.getUUID());
                                                BroadcasterAwipsNetwork.sendSyncToPlayer(target, boundPos);
                                                if (granted) {
                                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                                            "§aGranted SPC role to " + target.getGameProfile().name() + "."
                                                    ), true);
                                                    target.sendSystemMessage(Component.literal(
                                                            "§b[EAS Improvements] You have been granted the SPC role."
                                                    ));
                                                } else {
                                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                                            "§e" + target.getGameProfile().name() + " already has the SPC role."
                                                    ), false);
                                                }
                                                return 1;
                                            })
                                            .then(Commands.literal("revoke")
                                                    .executes(ctx -> {
                                                        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                                        boolean revoked = BroadcasterAwipsData.revokeSpcRole(target.getUUID());
                                                        BlockPos boundPos = BroadcasterAwipsData.findBoundBroadcasterForPlayer(target.getUUID());
                                                        BroadcasterAwipsNetwork.sendSyncToPlayer(target, boundPos);
                                                        if (revoked) {
                                                            ctx.getSource().sendSuccess(() -> Component.literal(
                                                                    "§cRevoked SPC role from " + target.getGameProfile().name() + "."
                                                            ), true);
                                                            target.sendSystemMessage(Component.literal(
                                                                    "§c[EAS Improvements] Your SPC role was revoked."
                                                            ));
                                                        } else {
                                                            ctx.getSource().sendSuccess(() -> Component.literal(
                                                                    "§e" + target.getGameProfile().name() + " does not have the SPC role."
                                                            ), false);
                                                        }
                                                        return 1;
                                                    })
                                            )
                                    )
                            )
                            .then(Commands.literal("wfo")
                                    .then(Commands.argument("player", EntityArgument.player())
                                            .then(Commands.argument("level", IntegerArgumentType.integer(0, 3))
                                                    .executes(ctx -> {
                                                        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                                        int level = IntegerArgumentType.getInteger(ctx, "level");
                                                        BroadcasterAwipsData.setWfoLevel(target.getUUID(), level);
                                                        BlockPos boundPos = BroadcasterAwipsData.findBoundBroadcasterForPlayer(target.getUUID());
                                                        BroadcasterAwipsNetwork.sendSyncToPlayer(target, boundPos);

                                                        String desc = switch (level) {
                                                            case 1 -> "Level 1 (Issue Warnings)";
                                                            case 2 -> "Level 2 (Issue Warnings + Custom SPS)";
                                                            case 3 -> "Level 3 (Place/Manage WFO Broadcaster + Assign Level 1)";
                                                            default -> "Level 0 (Revoked)";
                                                        };

                                                        ctx.getSource().sendSuccess(() -> Component.literal(
                                                                "§aSet WFO permission for " + target.getGameProfile().name() + " to §f" + desc + "§a."
                                                        ), true);
                                                        target.sendSystemMessage(Component.literal(
                                                                "§b[EAS Improvements] Your WFO permission is now §f" + desc + "§b."
                                                        ));
                                                        return 1;
                                                    })
                                            )
                                    )
                            )
                            .then(Commands.literal("town")
                                    .then(Commands.literal("create")
                                            .then(Commands.argument("name", StringArgumentType.string())
                                                    .then(Commands.argument("color", StringArgumentType.word())
                                                            .then(Commands.argument("size", IntegerArgumentType.integer())
                                                                    .then(Commands.argument("coordinates", BlockPosArgument.blockPos())
                                                                        .executes(ctx -> {

                                                                            String name = StringArgumentType.getString(ctx, "name");
                                                                            String colorInput = StringArgumentType.getString(ctx, "color");

                                                                            int color;

                                                                            try {
                                                                                color = (int) Long.parseLong(
                                                                                        colorInput.replace("#", "").replace("0x", ""),
                                                                                        16
                                                                                );
                                                                            } catch (NumberFormatException e) {
                                                                                ctx.getSource().sendFailure(
                                                                                        Component.literal("Invalid hexadecimal color. Example: #FFFF0000")
                                                                                );
                                                                                return 0;
                                                                            }

                                                                            int size = IntegerArgumentType.getInteger(ctx, "size");

                                                                            if (size <= 0) {
                                                                                ctx.getSource().sendFailure(
                                                                                        Component.literal("Town size must be greater than zero.")
                                                                                );
                                                                                return 0;
                                                                            }

                                                                            BlockPos pos = BlockPosArgument.getLoadedBlockPos(ctx, "coordinates");

                                                                            int centerX = pos.getX();
                                                                            int centerZ = pos.getZ();

                                                                            int halfSize = size / 2;

                                                                            List<WorldCanvasData.Vertex> vertices = new ArrayList<>(List.of(
                                                                                    new WorldCanvasData.Vertex(centerX - halfSize, centerZ - halfSize),
                                                                                    new WorldCanvasData.Vertex(centerX + halfSize, centerZ - halfSize),
                                                                                    new WorldCanvasData.Vertex(centerX + halfSize, centerZ + halfSize),
                                                                                    new WorldCanvasData.Vertex(centerX - halfSize, centerZ + halfSize)
                                                                            ));

                                                                            TownManager.registerTown(
                                                                                    java.util.UUID.randomUUID().toString(),
                                                                                    name,
                                                                                    color,
                                                                                    vertices
                                                                            );

                                                                            ctx.getSource().sendSuccess(
                                                                                    () -> Component.literal(
                                                                                            "Registered town " + name +
                                                                                                    " with " + vertices.size() + " vertices."
                                                                                    ),
                                                                                    true
                                                                            );

                                                                            return 1;
                                                                        })
                                                            )
                                                    )
                                            )
                                    ))

                                    .then(Commands.literal("remove")
                                            .then(Commands.argument("name", StringArgumentType.string())
                                                    .suggests((ctx, builder) -> {
                                                        for (WorldCanvasData.Town town : TownManager.getAllTowns()) {
                                                            builder.suggest(town.name);
                                                        }
                                                        return builder.buildFuture();
                                                    })
                                                    .executes(ctx -> {
                                                        String name = StringArgumentType.getString(ctx, "name");

                                                        List<WorldCanvasData.Town> towns = TownManager.getAllTowns();

                                                        List<WorldCanvasData.Town> matches = towns.stream()
                                                                .filter(town -> town.name.equalsIgnoreCase(name))
                                                                .toList();

                                                        if (matches.isEmpty()) {
                                                            ctx.getSource().sendFailure(
                                                                    Component.literal("No town found with the name: " + name)
                                                            );
                                                            return 0;
                                                        }

                                                        if (matches.size() > 1) {
                                                            ctx.getSource().sendFailure(
                                                                    Component.literal("Multiple towns have that name.")
                                                            );
                                                            return 0;
                                                        }

                                                        boolean removed = TownManager.removeTown(matches.get(0).id);

                                                        if (!removed) {
                                                            ctx.getSource().sendFailure(
                                                                    Component.literal("Failed to remove town: " + name)
                                                            );
                                                            return 0;
                                                        }

                                                        ctx.getSource().sendSuccess(
                                                                () -> Component.literal("Successfully removed town: " + name),
                                                                true
                                                        );

                                                        return 1;
                                                    })
                                            )
                                    )

                                    .then(Commands.literal("edit")
                                            .then(Commands.argument("town", StringArgumentType.string())
                                                    .suggests((ctx, builder) -> {
                                                        for (WorldCanvasData.Town town : TownManager.getAllTowns()) {
                                                            builder.suggest(StringArgumentType.escapeIfRequired(town.name));
                                                        }
                                                        return builder.buildFuture();
                                                    })

                                                    // EDIT NAME
                                                    .then(Commands.literal("name")
                                                            .then(Commands.argument("newName", StringArgumentType.string())
                                                                    .executes(ctx -> {

                                                                        List<WorldCanvasData.Town> towns = TownManager.getAllTowns();

                                                                        WorldCanvasData.Town town = findTown(
                                                                                towns,
                                                                                StringArgumentType.getString(ctx, "town"),
                                                                                ctx.getSource()
                                                                        );

                                                                        if (town == null) return 0;

                                                                        String newName = StringArgumentType.getString(ctx, "newName");

                                                                        town.name = newName;

                                                                        WorldCanvasData.replaceAll(
                                                                                WorldCanvasData.getCountiesSnapshot(),
                                                                                towns
                                                                        );

                                                                        ctx.getSource().sendSuccess(
                                                                                () -> Component.literal("Renamed town to " + newName),
                                                                                true
                                                                        );

                                                                        return 1;
                                                                    })
                                                            )
                                                    )

                                                    // EDIT COLOR
                                                    .then(Commands.literal("color")
                                                            .then(Commands.argument("color", StringArgumentType.word())
                                                                    .executes(ctx -> {

                                                                        List<WorldCanvasData.Town> towns = TownManager.getAllTowns();

                                                                        WorldCanvasData.Town town = findTown(
                                                                                towns,
                                                                                StringArgumentType.getString(ctx, "town"),
                                                                                ctx.getSource()
                                                                        );

                                                                        if (town == null) return 0;

                                                                        String colorInput = StringArgumentType.getString(ctx, "color")
                                                                                .replace("#", "")
                                                                                .replace("0x", "")
                                                                                .replace("0X", "");

                                                                        try {
                                                                            town.color = (int) Long.parseLong(colorInput, 16);
                                                                        } catch (NumberFormatException e) {
                                                                            ctx.getSource().sendFailure(
                                                                                    Component.literal("Invalid hexadecimal color.")
                                                                            );
                                                                            return 0;
                                                                        }

                                                                        WorldCanvasData.replaceAll(
                                                                                WorldCanvasData.getCountiesSnapshot(),
                                                                                towns
                                                                        );

                                                                        ctx.getSource().sendSuccess(
                                                                                () -> Component.literal("Updated color of " + town.name),
                                                                                true
                                                                        );

                                                                        return 1;
                                                                    })
                                                            )
                                                    )

                                                    // EDIT COORDINATES
                                                    .then(Commands.literal("coordinates")
                                                            .then(Commands.argument("size", IntegerArgumentType.integer())
                                                                    .then(Commands.argument("coordinates", BlockPosArgument.blockPos())
                                                                            .executes(ctx -> {

                                                                                List<WorldCanvasData.Town> towns = TownManager.getAllTowns();

                                                                                WorldCanvasData.Town town = findTown(
                                                                                        towns,
                                                                                        StringArgumentType.getString(ctx, "town"),
                                                                                        ctx.getSource()
                                                                                );

                                                                                if (town == null) return 0;

                                                                                int size = IntegerArgumentType.getInteger(ctx, "size");

                                                                                if (size <= 0) {
                                                                                    ctx.getSource().sendFailure(
                                                                                            Component.literal("Size must be greater than 0.")
                                                                                    );
                                                                                    return 0;
                                                                                }

                                                                                BlockPos pos = BlockPosArgument.getBlockPos(ctx, "coordinates");

                                                                                int centerX = pos.getX();
                                                                                int centerZ = pos.getZ();

                                                                                int halfSize = size / 2;

                                                                                town.vertices.clear();

                                                                                town.vertices.add(new WorldCanvasData.Vertex(
                                                                                        centerX - halfSize,
                                                                                        centerZ - halfSize
                                                                                ));

                                                                                town.vertices.add(new WorldCanvasData.Vertex(
                                                                                        centerX + halfSize,
                                                                                        centerZ - halfSize
                                                                                ));

                                                                                town.vertices.add(new WorldCanvasData.Vertex(
                                                                                        centerX + halfSize,
                                                                                        centerZ + halfSize
                                                                                ));

                                                                                town.vertices.add(new WorldCanvasData.Vertex(
                                                                                        centerX - halfSize,
                                                                                        centerZ + halfSize
                                                                                ));

                                                                                WorldCanvasData.replaceAll(
                                                                                        WorldCanvasData.getCountiesSnapshot(),
                                                                                        towns
                                                                                );

                                                                                ctx.getSource().sendSuccess(
                                                                                        () -> Component.literal(
                                                                                                "Updated " + town.name +
                                                                                                        " | Size: " + size +
                                                                                                        " | Center: " + centerX + ", " + centerZ
                                                                                        ),
                                                                                        true
                                                                                );

                                                                                return 1;
                                                                            })
                                                                    )
                                                            )
                                                    )
                                            )
                                    )
                            )

                            .then(Commands.literal("help")
                                    .requires(source -> source.isPlayer())
                                    .executes(ctx -> {

                                        ServerPlayer player = ctx.getSource().getPlayerOrException();

                                        BroadcasterAwipsNetwork.openOpHelpScreen(player);

                                        return 1;
                                    })
                            )

                            .then(Commands.literal("county")
                                    .then(Commands.literal("create")
                                            .then(Commands.argument("name", StringArgumentType.string())
                                                    .then(Commands.argument("color", StringArgumentType.word())
                                                            .then(Commands.argument("coordinates", StringArgumentType.greedyString())
                                                                    .executes(ctx -> {

                                                                        String name = StringArgumentType.getString(ctx, "name");
                                                                        String colorInput = StringArgumentType.getString(ctx, "color");

                                                                        int color;

                                                                        try {
                                                                            color = (int) Long.parseLong(
                                                                                    colorInput.replace("#", "").replace("0x", ""),
                                                                                    16
                                                                            );
                                                                        } catch (NumberFormatException e) {
                                                                            ctx.getSource().sendFailure(
                                                                                    Component.literal("Invalid hexadecimal color. Example: #FFFF0000")
                                                                            );
                                                                            return 0;
                                                                        }

                                                                        String coordinates = StringArgumentType.getString(ctx, "coordinates");
                                                                        String[] values = coordinates.trim().split("\\s+");

                                                                        if (values.length < 6 || values.length % 2 != 0) {
                                                                            ctx.getSource().sendFailure(
                                                                                    Component.literal("You need at least 3 X/Z coordinate pairs.")
                                                                            );
                                                                            return 0;
                                                                        }

                                                                        List<WorldCanvasData.Vertex> vertices = new ArrayList<>();

                                                                        try {
                                                                            for (int i = 0; i < values.length; i += 2) {
                                                                                int x = Integer.parseInt(values[i]);
                                                                                int z = Integer.parseInt(values[i + 1]);

                                                                                vertices.add(new WorldCanvasData.Vertex(x, z));
                                                                            }
                                                                        } catch (NumberFormatException e) {
                                                                            ctx.getSource().sendFailure(
                                                                                    Component.literal("Invalid coordinates.")
                                                                            );
                                                                            return 0;
                                                                        }

                                                                        String id = java.util.UUID.randomUUID().toString();

                                                                        // Placeholder SAME code generation
                                                                        int countyCount = WorldCanvasData.getCountiesSnapshot().size();
                                                                        String sameCode = String.format(
                                                                                "%06d",
                                                                                1000 + countyCount * 17
                                                                        );

                                                                        try {
                                                                            CountyManager.registerCounty(
                                                                                    id,
                                                                                    name,
                                                                                    sameCode,
                                                                                    color,
                                                                                    vertices
                                                                            );
                                                                        } catch (IllegalArgumentException e) {
                                                                            ctx.getSource().sendFailure(
                                                                                    Component.literal(e.getMessage())
                                                                            );
                                                                            return 0;
                                                                        }

                                                                        ctx.getSource().sendSuccess(
                                                                                () -> Component.literal(
                                                                                        "Registered county " + name
                                                                                                + " with " + vertices.size()
                                                                                                + " vertices. SAME: " + sameCode
                                                                                ),
                                                                                true
                                                                        );

                                                                        return 1;
                                                                    })
                                                            )
                                                    )
                                            )
                                    )

                                    .then(Commands.literal("remove")
                                            .then(Commands.argument("name", StringArgumentType.string())
                                                    .suggests((ctx, builder) -> {
                                                        for (WorldCanvasData.County county : CountyManager.getAllCounties()) {
                                                            builder.suggest(county.name);
                                                        }
                                                        return builder.buildFuture();
                                                    })
                                                    .executes(ctx -> {
                                                        String name = StringArgumentType.getString(ctx, "name");

                                                        List<WorldCanvasData.County> counties = CountyManager.getAllCounties();

                                                        List<WorldCanvasData.County> matches = counties.stream()
                                                                .filter(county -> county.name.equalsIgnoreCase(name))
                                                                .toList();

                                                        if (matches.isEmpty()) {
                                                            ctx.getSource().sendFailure(
                                                                    Component.literal("No county found with the name: " + name)
                                                            );
                                                            return 0;
                                                        }

                                                        if (matches.size() > 1) {
                                                            ctx.getSource().sendFailure(
                                                                    Component.literal("Multiple counties have that name.")
                                                            );
                                                            return 0;
                                                        }

                                                        boolean removed = CountyManager.removeCounty(matches.get(0).id);

                                                        if (!removed) {
                                                            ctx.getSource().sendFailure(
                                                                    Component.literal("Failed to remove county: " + name)
                                                            );
                                                            return 0;
                                                        }

                                                        ctx.getSource().sendSuccess(
                                                                () -> Component.literal("Successfully removed county: " + name),
                                                                true
                                                        );

                                                        return 1;
                                                    })
                                            )
                                    )

                                    .then(Commands.literal("edit")
                                            .then(Commands.argument("county", StringArgumentType.string())
                                                    .suggests((ctx, builder) -> {
                                                        for (WorldCanvasData.County county : CountyManager.getAllCounties()) {
                                                            builder.suggest(StringArgumentType.escapeIfRequired(county.name));
                                                        }
                                                        return builder.buildFuture();
                                                    })

                                                    // EDIT NAME
                                                    .then(Commands.literal("name")
                                                            .then(Commands.argument("newName", StringArgumentType.string())
                                                                    .executes(ctx -> {

                                                                        List<WorldCanvasData.County> counties = CountyManager.getAllCounties();

                                                                        WorldCanvasData.County county = findCounty(
                                                                                counties,
                                                                                StringArgumentType.getString(ctx, "county"),
                                                                                ctx.getSource()
                                                                        );

                                                                        if (county == null) return 0;

                                                                        String newName = StringArgumentType.getString(ctx, "newName");

                                                                        county.name = newName;

                                                                        WorldCanvasData.replaceAll(
                                                                                counties,
                                                                                WorldCanvasData.getTownsSnapshot()
                                                                        );

                                                                        ctx.getSource().sendSuccess(
                                                                                () -> Component.literal("Renamed county to " + newName),
                                                                                true
                                                                        );

                                                                        return 1;
                                                                    })
                                                            )
                                                    )

                                                    // EDIT COLOR
                                                    .then(Commands.literal("color")
                                                            .then(Commands.argument("color", StringArgumentType.word())
                                                                    .executes(ctx -> {

                                                                        List<WorldCanvasData.County> counties = CountyManager.getAllCounties();

                                                                        WorldCanvasData.County county = findCounty(
                                                                                counties,
                                                                                StringArgumentType.getString(ctx, "county"),
                                                                                ctx.getSource()
                                                                        );

                                                                        if (county == null) return 0;

                                                                        String colorInput = StringArgumentType.getString(ctx, "color")
                                                                                .replace("#", "")
                                                                                .replace("0x", "")
                                                                                .replace("0X", "");

                                                                        try {
                                                                            county.color = (int) Long.parseLong(colorInput, 16);
                                                                        } catch (NumberFormatException e) {
                                                                            ctx.getSource().sendFailure(
                                                                                    Component.literal("Invalid hexadecimal color.")
                                                                            );
                                                                            return 0;
                                                                        }

                                                                        WorldCanvasData.replaceAll(
                                                                                counties,
                                                                                WorldCanvasData.getTownsSnapshot()
                                                                        );

                                                                        ctx.getSource().sendSuccess(
                                                                                () -> Component.literal("Updated color of " + county.name),
                                                                                true
                                                                        );

                                                                        return 1;
                                                                    })
                                                            )
                                                    )

                                                    // EDIT COORDINATES
                                                    .then(Commands.literal("coordinates")
                                                            .then(Commands.argument("coordinates", StringArgumentType.greedyString())
                                                                    .executes(ctx -> {

                                                                        List<WorldCanvasData.County> counties = CountyManager.getAllCounties();

                                                                        WorldCanvasData.County county = findCounty(
                                                                                counties,
                                                                                StringArgumentType.getString(ctx, "county"),
                                                                                ctx.getSource()
                                                                        );

                                                                        if (county == null) return 0;

                                                                        String coordinates = StringArgumentType.getString(ctx, "coordinates");

                                                                        String[] values = coordinates.trim().split("\\s+");

                                                                        if (values.length < 6 || values.length % 2 != 0) {
                                                                            ctx.getSource().sendFailure(
                                                                                    Component.literal("You need at least 3 X/Z coordinate pairs.")
                                                                            );
                                                                            return 0;
                                                                        }

                                                                        List<WorldCanvasData.Vertex> vertices = new ArrayList<>();

                                                                        try {
                                                                            for (int i = 0; i < values.length; i += 2) {
                                                                                int x = Integer.parseInt(values[i]);
                                                                                int z = Integer.parseInt(values[i + 1]);

                                                                                vertices.add(new WorldCanvasData.Vertex(x, z));
                                                                            }
                                                                        } catch (NumberFormatException e) {
                                                                            ctx.getSource().sendFailure(
                                                                                    Component.literal("Invalid coordinates.")
                                                                            );
                                                                            return 0;
                                                                        }

                                                                        county.vertices.clear();
                                                                        county.vertices.addAll(vertices);

                                                                        WorldCanvasData.replaceAll(
                                                                                counties,
                                                                                WorldCanvasData.getTownsSnapshot()
                                                                        );

                                                                        ctx.getSource().sendSuccess(
                                                                                () -> Component.literal("Updated coordinates of " + county.name),
                                                                                true
                                                                        );

                                                                        return 1;
                                                                    })
                                                            )
                                                    )
                                            )
                                    )
                            )
                            .then(Commands.literal("config")
                                    .executes(ctx -> {
                                        ServerPlayer player = ctx.getSource().getPlayerOrException();

                                        BroadcasterAwipsNetwork.openConfigScreen(player);

                                        return 1;
                                    })
                            )
            );
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(
                    Commands.literal("town")
                            .then(Commands.literal("create")
                                    .then(Commands.argument("name", StringArgumentType.string())
                                            .then(Commands.argument("color", StringArgumentType.word())
                                                    .executes(ctx -> {

                                                        if (WorldConfigData.getInt("toggleSurvivalTownCreation", 1) == 0) {
                                                            ctx.getSource().sendFailure(
                                                                    Component.literal(
                                                                            "This command has been disabled in config."
                                                                    )
                                                            );
                                                            return 0;
                                                        }

                                                        ServerPlayer player =
                                                                ctx.getSource().getPlayerOrException();

                                                        String name =
                                                                StringArgumentType.getString(ctx, "name");

                                                        String colorInput =
                                                                StringArgumentType.getString(ctx, "color");

                                                        int townSize = WorldConfigData.getInt("townSize", 128);

                                                        // Use player UUID as town ID.
                                                        // This guarantees one town per player.
                                                        String id = player.getUUID().toString();

                                                        if (TownManager.townExists(id)) {
                                                            ctx.getSource().sendFailure(
                                                                    Component.literal(
                                                                            "You already own a town!"
                                                                    )
                                                            );
                                                            return 0;
                                                        }
                                                        if (TownManager.townNameExists(name)) {
                                                            ctx.getSource().sendFailure(
                                                                    Component.literal(
                                                                            "This town name already exists!"
                                                                    )
                                                            );
                                                            return 0;
                                                        }

                                                        // Parse hexadecimal color.
                                                        int color;

                                                        try {
                                                            String hex = colorInput
                                                                    .replace("#", "")
                                                                    .replace("0x", "")
                                                                    .replace("0X", "");

                                                            long parsed = Long.parseLong(hex, 16);

                                                            if (hex.length() == 6) {
                                                                parsed |= 0xFF000000L;
                                                            } else if (hex.length() != 8) {
                                                                throw new NumberFormatException();
                                                            }

                                                            if (parsed > 0xFFFFFFFFL) {
                                                                throw new NumberFormatException();
                                                            }

                                                            color = (int) parsed;

                                                        } catch (NumberFormatException e) {

                                                            ctx.getSource().sendFailure(
                                                                    Component.literal(
                                                                            "Invalid color! Use #RRGGBB or #AARRGGBB."
                                                                    )
                                                            );

                                                            return 0;
                                                        }

                                                        // Calculate town boundaries.
                                                        int centerX = player.blockPosition().getX();
                                                        int centerZ = player.blockPosition().getZ();

                                                        int minX = centerX - townSize / 2;
                                                        int maxX = centerX + townSize / 2;

                                                        int minZ = centerZ - townSize / 2;
                                                        int maxZ = centerZ + townSize / 2;

                                                        List<WorldCanvasData.Vertex> vertices =
                                                                new ArrayList<>();

                                                        vertices.add(new WorldCanvasData.Vertex(minX, minZ));
                                                        vertices.add(new WorldCanvasData.Vertex(maxX, minZ));
                                                        vertices.add(new WorldCanvasData.Vertex(maxX, maxZ));
                                                        vertices.add(new WorldCanvasData.Vertex(minX, maxZ));

                                                        // Check overlap with existing towns.
                                                        List<WorldCanvasData.Town> existingTowns =
                                                                TownManager.getAllTowns();

                                                        for (WorldCanvasData.Town town : existingTowns) {

                                                            if (polygonsOverlap(vertices, town.vertices)) {

                                                                ctx.getSource().sendFailure(
                                                                        Component.literal(
                                                                                "Your town would overlap an existing town!"
                                                                        )
                                                                );

                                                                return 0;
                                                            }
                                                        }

                                                        // Register town.
                                                        try {

                                                            TownManager.registerTown(
                                                                    id,
                                                                    name,
                                                                    color,
                                                                    vertices
                                                            );

                                                        } catch (IllegalArgumentException e) {

                                                            ctx.getSource().sendFailure(
                                                                    Component.literal(e.getMessage())
                                                            );

                                                            return 0;
                                                        }

                                                        ctx.getSource().sendSuccess(
                                                                () -> Component.literal(
                                                                        "Successfully created town "
                                                                                + name
                                                                                + "! Size: "
                                                                                + townSize
                                                                                + "x"
                                                                                + townSize
                                                                                + " blocks."
                                                                ),
                                                                true
                                                        );

                                                        return 1;
                                                    })
                                            )
                                    )
                            )
                            .then(Commands.literal("remove")
                                    .executes(ctx -> {

                                        ServerPlayer player =
                                                ctx.getSource().getPlayerOrException();

                                        String id = player.getUUID().toString();

                                        if (!TownManager.removeTown(id)) {
                                            ctx.getSource().sendFailure(
                                                    Component.literal("You don't own a town!")
                                            );
                                            return 0;
                                        }

                                        ctx.getSource().sendSuccess(
                                                () -> Component.literal("Your town has been removed!"),
                                                true
                                        );

                                        return 1;
                                    })
                            )
                            .then(Commands.literal("help")
                                    .requires(source -> source.isPlayer())
                                    .executes(ctx -> {

                                        ServerPlayer player = ctx.getSource().getPlayerOrException();

                                        BroadcasterAwipsNetwork.openTownHelpScreen(player);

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
                            tag.putString("BoundOwnerUuid", serverPlayer.getUUID().toString());
                            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));

                            BroadcasterAwipsData.bindPlayerTerminal(pos, serverPlayer.getUUID(), serverPlayer.getName().getString(), null);

                            if (world instanceof ServerLevel serverLevel) {
                                for (ServerPlayer online : serverLevel.getServer().getPlayerList().getPlayers()) {
                                    BroadcasterAwipsNetwork.sendSyncToPlayer(online, pos);
                                }
                            } else {
                                BroadcasterAwipsNetwork.sendSyncToPlayer(serverPlayer, pos);
                            }

                            String displayName = BroadcasterAwipsData.getEffectiveBroadcasterName(pos);
                            serverPlayer.sendSystemMessage(Component.literal("§aBound CAVE Laptop to EAS Broadcaster (" + displayName + ") at " + pos.toShortString()));
                        }
                    }
                    return InteractionResult.SUCCESS;
                }
            }

            if (stack.getItem() instanceof BlockItem blockItem && (Object) blockItem.getBlock() instanceof EasBroadcasterBlock easBlock) {
                if (!world.isClientSide() && player instanceof ServerPlayer serverPlayer) {
                    if (!BroadcasterAwipsData.canPlayerManageWfoBroadcaster(serverPlayer.getUUID())
                            && !BroadcasterAwipsData.hasSpcRole(serverPlayer.getUUID())) {
                        serverPlayer.sendSystemMessage(Component.literal(
                                "§c[EAS Improvements] You need WFO Level 3 permission to place an EAS Broadcaster."
                        ));
                        return InteractionResult.FAIL;
                    }
                }

                BlockPlaceContext placeCtx = new BlockPlaceContext(player, hand, stack, hitResult);
                BlockPos targetPos = placeCtx.getClickedPos().immutable();

                if (!world.getBlockState(targetPos).canBeReplaced(placeCtx)) {
                    return InteractionResult.PASS;
                }

                int radius = (int) Math.ceil(BroadcasterAwipsData.SPC_WFO_PROXIMITY_BLOCKS);
                double maxDistSq = BroadcasterAwipsData.SPC_WFO_PROXIMITY_BLOCKS * BroadcasterAwipsData.SPC_WFO_PROXIMITY_BLOCKS;
                List<BlockPos> nearbyWorldBroadcasters = new ArrayList<>();
                for (BlockPos scanPos : BlockPos.betweenClosed(
                        targetPos.offset(-radius, -16, -radius),
                        targetPos.offset(radius, 16, radius))) {
                    if (!scanPos.equals(targetPos)
                            && scanPos.distSqr(targetPos) <= maxDistSq
                            && (Object) world.getBlockState(scanPos).getBlock() instanceof EasBroadcasterBlock) {
                        nearbyWorldBroadcasters.add(scanPos.immutable());
                    }
                }

                if (!nearbyWorldBroadcasters.isEmpty()) {
                    if (world.isClientSide()) {
                        return InteractionResult.SUCCESS;
                    }
                    if (world instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
                        if (nearbyWorldBroadcasters.size() >= 2) {
                            serverPlayer.sendSystemMessage(Component.literal(
                                    "§c[EAS Improvements] This WFO already has both a WFO and SPC broadcaster."
                            ));
                            return InteractionResult.FAIL;
                        }

                        BlockPos existingPos = nearbyWorldBroadcasters.get(0);
                        BroadcasterAwipsData.BroadcasterConfig existingCfg = BroadcasterAwipsData.getOrCreate(existingPos);
                        BlockPos globalSpc = BroadcasterAwipsData.findActiveSpcBroadcasterPos();

                        BlockState placeState = buildBroadcasterPlacementState(easBlock, placeCtx);

                        if (!existingCfg.spcMode) {
                            if (globalSpc != null) {
                                serverPlayer.sendSystemMessage(Component.literal(
                                        "§c[EAS Improvements] Another WFO already owns the world's only SPC broadcaster at " + globalSpc.toShortString() + "."
                                ));
                                return InteractionResult.FAIL;
                            }
                            if (!BroadcasterAwipsData.hasSpcRole(serverPlayer.getUUID())) {
                                serverPlayer.sendSystemMessage(Component.literal(
                                        "§c[EAS Improvements] Only one WFO broadcaster is allowed per office unless you have the SPC role to place the SPC broadcaster."
                                ));
                                return InteractionResult.FAIL;
                            }

                            if (serverLevel.setBlock(targetPos, placeState, Block.UPDATE_ALL)) {
                                easBlock.setPlacedBy(serverLevel, targetPos, placeState, serverPlayer, stack);
                                if (!serverPlayer.getAbilities().instabuild) {
                                    stack.shrink(1);
                                }
                                SoundType sound = placeState.getSoundType();
                                serverLevel.playSound(null, targetPos, sound.getPlaceSound(), SoundSource.BLOCKS,
                                        (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);

                                BroadcasterAwipsData.SpcToggleResult res = BroadcasterAwipsData.toggleBroadcasterSpcMode(serverLevel, targetPos);
                                if (res == BroadcasterAwipsData.SpcToggleResult.ENABLED) {
                                    String wfoName = BroadcasterAwipsData.getEffectiveBroadcasterName(targetPos);
                                    serverPlayer.sendSystemMessage(Component.literal(
                                            "§b[EAS Improvements] Placed SPC Broadcaster co-located with WFO §f" + wfoName + "§b."
                                    ));
                                }
                                for (ServerPlayer online : serverLevel.getServer().getPlayerList().getPlayers()) {
                                    BroadcasterAwipsNetwork.sendSyncToPlayer(online, targetPos);
                                }
                                return InteractionResult.SUCCESS;
                            }
                        } else {
                            if (serverLevel.setBlock(targetPos, placeState, Block.UPDATE_ALL)) {
                                easBlock.setPlacedBy(serverLevel, targetPos, placeState, serverPlayer, stack);
                                if (!serverPlayer.getAbilities().instabuild) {
                                    stack.shrink(1);
                                }
                                SoundType sound = placeState.getSoundType();
                                serverLevel.playSound(null, targetPos, sound.getPlaceSound(), SoundSource.BLOCKS,
                                        (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);

                                BroadcasterAwipsData.getOrCreate(targetPos);
                                BroadcasterAwipsData.syncSpcNameWithNearbyWfo(serverLevel, targetPos);
                                for (ServerPlayer online : serverLevel.getServer().getPlayerList().getPlayers()) {
                                    BroadcasterAwipsNetwork.sendSyncToPlayer(online, targetPos);
                                    BroadcasterAwipsNetwork.sendSyncToPlayer(online, existingPos);
                                }
                                return InteractionResult.SUCCESS;
                            }
                        }
                    }
                } else {
                    if (world.isClientSide()) {
                        return InteractionResult.SUCCESS;
                    }
                    if (world instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
                        if (!BroadcasterAwipsData.canPlayerManageWfoBroadcaster(serverPlayer.getUUID())) {
                            serverPlayer.sendSystemMessage(Component.literal(
                                    "§c[EAS Improvements] You need WFO Level 3 permission to place a new WFO EAS Broadcaster."
                            ));
                            return InteractionResult.FAIL;
                        }

                        BlockState placeState = buildBroadcasterPlacementState(easBlock, placeCtx);
                        if (serverLevel.setBlock(targetPos, placeState, Block.UPDATE_ALL)) {
                            easBlock.setPlacedBy(serverLevel, targetPos, placeState, serverPlayer, stack);
                            if (!serverPlayer.getAbilities().instabuild) {
                                stack.shrink(1);
                            }
                            SoundType sound = placeState.getSoundType();
                            serverLevel.playSound(null, targetPos, sound.getPlaceSound(), SoundSource.BLOCKS,
                                    (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);

                            BroadcasterAwipsData.getOrCreate(targetPos);
                            for (ServerPlayer online : serverLevel.getServer().getPlayerList().getPlayers()) {
                                BroadcasterAwipsNetwork.sendSyncToPlayer(online, targetPos);
                            }
                            return InteractionResult.SUCCESS;
                        }
                    }
                }
            }

            return InteractionResult.PASS;
        });

        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (!world.isClientSide() && (Object) state.getBlock() instanceof EasBroadcasterBlock && world instanceof ServerLevel serverLevel) {
                BlockPos spcBefore = BroadcasterAwipsData.findActiveSpcBroadcasterPos();
                BroadcasterAwipsData.onBroadcasterRemoved(serverLevel, pos.immutable());
                BlockPos spcAfter = BroadcasterAwipsData.findActiveSpcBroadcasterPos();

                boolean spcConvertedToWfo = (spcBefore != null && !spcBefore.equals(pos.immutable()) && spcAfter == null);
                if (spcConvertedToWfo && player instanceof ServerPlayer serverPlayer) {
                    String newWfoName = BroadcasterAwipsData.getEffectiveBroadcasterName(spcBefore);
                    serverPlayer.sendSystemMessage(Component.literal(
                            "§e[EAS Improvements] Host WFO broadcaster was broken; SPC broadcaster at "
                                    + spcBefore.toShortString() + " assumed WFO §f" + newWfoName + "§e."
                    ));
                }

                for (ServerPlayer online : serverLevel.getServer().getPlayerList().getPlayers()) {
                    BlockPos boundPos = BroadcasterAwipsData.findBoundBroadcasterForPlayer(online.getUUID());
                    BroadcasterAwipsNetwork.sendSyncToPlayer(online, boundPos);
                }
            }
        });

        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            WorldCanvasData.bindServer(server);
            BroadcasterAwipsData.bindServer(server);
            ServerActiveWarnings.bindServer(server);
            LOGGER.info("EAS Improvements Plugin bound to world save directory");
        });

        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            WorldCanvasData.unbindServer();
            BroadcasterAwipsData.unbindServer();
            ServerActiveWarnings.unbindServer();
        });
    }
}