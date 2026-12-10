package com.cave.acp;

import com.cave.acp.network.BroadcasterAwipsNetwork;
import com.cave.acp.network.CaveNetwork;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

public class AwipsCaveLaptopBlock extends Block implements EntityBlock {

    public static final MapCodec<AwipsCaveLaptopBlock> CODEC =
            simpleCodec(AwipsCaveLaptopBlock::new);

    public static final EnumProperty<Direction> FACING =
            BlockStateProperties.HORIZONTAL_FACING;

    public AwipsCaveLaptopBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AwipsCaveLaptopBlockEntity(pos, state);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(
                FACING,
                context.getHorizontalDirection().getOpposite()
        );
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Nullable
    private static UUID resolveBoundOwnerUuid(BlockPos boundPos, @Nullable BlockPos laptopPos, @Nullable CompoundTag tag) {
        if (tag != null && tag.contains("BoundOwnerUuid")) {
            String raw = tag.getStringOr("BoundOwnerUuid", "");
            if (!raw.isEmpty()) {
                try {
                    return UUID.fromString(raw);
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
        if (boundPos != null && laptopPos != null) {
            BroadcasterAwipsData.BroadcasterConfig cfg = BroadcasterAwipsData.getOrCreate(boundPos);
            for (BroadcasterAwipsData.BoundTerminal t : cfg.terminals) {
                if (laptopPos.equals(t.laptopPos())) {
                    return t.playerUuid();
                }
            }
        }
        return null;
    }

    @Nullable
    private static String resolveBoundOwnerName(BlockPos boundPos, @Nullable UUID ownerUuid, @Nullable CompoundTag tag) {
        if (tag != null && tag.contains("BoundOwnerName")) {
            String raw = tag.getStringOr("BoundOwnerName", "");
            if (!raw.isEmpty()) return raw;
        }
        if (boundPos != null && ownerUuid != null) {
            BroadcasterAwipsData.BroadcasterConfig cfg = BroadcasterAwipsData.getOrCreate(boundPos);
            for (BroadcasterAwipsData.BoundTerminal t : cfg.terminals) {
                if (ownerUuid.equals(t.playerUuid())) {
                    return t.playerName();
                }
            }
        }
        return null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof AwipsCaveLaptopBlockEntity laptopBe) {
            CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
            if (customData != null) {
                CompoundTag tag = customData.copyTag();
                if (tag.contains("BoundEasX") && tag.contains("BoundEasY") && tag.contains("BoundEasZ")) {
                    BlockPos boundPos = new BlockPos(
                            tag.getInt("BoundEasX").orElse(0),
                            tag.getInt("BoundEasY").orElse(0),
                            tag.getInt("BoundEasZ").orElse(0)
                    );
                    UUID ownerUuid = resolveBoundOwnerUuid(boundPos, null, tag);
                    String ownerName = resolveBoundOwnerName(boundPos, ownerUuid, tag);

                    if (ownerUuid != null
                            && BroadcasterAwipsData.isTerminalBound(boundPos, ownerUuid, null)
                            && BroadcasterAwipsData.canPlayerBindBroadcaster(boundPos, ownerUuid)) {
                        laptopBe.setBoundBroadcasterPos(boundPos);
                        laptopBe.setOwner(ownerUuid, ownerName);
                        if (placer instanceof ServerPlayer sp && sp.getUUID().equals(ownerUuid)) {
                            BroadcasterAwipsData.bindPlayerTerminal(boundPos, ownerUuid, sp.getName().getString(), pos);
                        } else if (ownerName != null) {
                            BroadcasterAwipsData.bindPlayerTerminal(boundPos, ownerUuid, ownerName, pos);
                        }
                    } else {
                        laptopBe.setBoundBroadcasterPos(null);
                        tag.remove("BoundEasX");
                        tag.remove("BoundEasY");
                        tag.remove("BoundEasZ");
                        tag.remove("BoundOwnerUuid");
                        tag.remove("BoundOwnerName");
                        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
                    }
                }
            }
        }
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        ItemStack drop = new ItemStack(this);
        BlockEntity be = builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (be instanceof AwipsCaveLaptopBlockEntity laptopBe) {
            BlockPos boundPos = laptopBe.getBoundBroadcasterPos();
            UUID ownerUuid = laptopBe.getOwnerUuid();
            String ownerName = laptopBe.getOwnerName();

            if (boundPos != null && ownerUuid == null) {
                ownerUuid = resolveBoundOwnerUuid(boundPos, laptopBe.getBlockPos(), null);
                ownerName = resolveBoundOwnerName(boundPos, ownerUuid, null);
            }

            if (boundPos != null && ownerUuid != null && BroadcasterAwipsData.isTerminalBound(boundPos, ownerUuid, null)) {
                CompoundTag tag = new CompoundTag();
                tag.putInt("BoundEasX", boundPos.getX());
                tag.putInt("BoundEasY", boundPos.getY());
                tag.putInt("BoundEasZ", boundPos.getZ());
                tag.putString("BoundOwnerUuid", ownerUuid.toString());
                if (ownerName != null && !ownerName.isEmpty()) {
                    tag.putString("BoundOwnerName", ownerName);
                }
                drop.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            }
        }
        return List.of(drop);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof AwipsCaveLaptopBlockEntity laptopBe) {
            BlockPos boundPos = laptopBe.getBoundBroadcasterPos();
            if (boundPos != null) {
                if (player != null && player.isCreative()) {
                    BlockPos removedFrom = BroadcasterAwipsData.removeTerminalByLaptopPos(pos);
                    if (removedFrom != null && level instanceof ServerLevel serverLevel) {
                        for (ServerPlayer online : serverLevel.getServer().getPlayerList().getPlayers()) {
                            BroadcasterAwipsNetwork.sendSyncToPlayer(online, removedFrom);
                        }
                    }
                } else {
                    BroadcasterAwipsData.markTerminalPickedUp(boundPos, pos);
                }
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected InteractionResult useWithoutItem(
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            BlockHitResult hit
    ) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            BlockPos boundEas = null;
            UUID ownerUuid = null;
            String ownerName = null;

            if (level.getBlockEntity(pos) instanceof AwipsCaveLaptopBlockEntity laptopBe) {
                boundEas = laptopBe.getBoundBroadcasterPos();
                ownerUuid = laptopBe.getOwnerUuid();
                ownerName = laptopBe.getOwnerName();

                if (boundEas != null && ownerUuid == null) {
                    ownerUuid = resolveBoundOwnerUuid(boundEas, pos, null);
                    ownerName = resolveBoundOwnerName(boundEas, ownerUuid, null);
                    if (ownerUuid != null) {
                        laptopBe.setOwner(ownerUuid, ownerName);
                    }
                }

                if (boundEas != null && (ownerUuid == null || !BroadcasterAwipsData.isTerminalBound(boundEas, ownerUuid, null))) {
                    laptopBe.setBoundBroadcasterPos(null);
                    boundEas = null;
                    ownerUuid = null;
                }
            }

            if (boundEas == null) {
                serverPlayer.sendSystemMessage(Component.literal(
                        "§cThis laptop is not bound to an EAS Broadcaster! Shift + Right-Click an EAS Broadcaster while holding it first."
                ));
                return InteractionResult.CONSUME;
            }

            if (!serverPlayer.getUUID().equals(ownerUuid)) {
                String label = (ownerName != null && !ownerName.isEmpty()) ? ownerName : "another forecaster";
                serverPlayer.sendSystemMessage(Component.literal(
                        "§cAccess denied: this CAVE laptop belongs to " + label + "."
                ));
                return InteractionResult.CONSUME;
            }

            if (!BroadcasterAwipsData.bindPlayerTerminal(boundEas, serverPlayer.getUUID(), serverPlayer.getName().getString(), pos)) {
                serverPlayer.sendSystemMessage(Component.literal(
                        "§c[AWIPS] You do not have the SPC role required to access an SPC Broadcaster."
                ));
                return InteractionResult.CONSUME;
            }

            BroadcasterAwipsNetwork.sendSyncToPlayer(serverPlayer, boundEas);
            CaveNetwork.openCaveUI(serverPlayer);
        }

        return InteractionResult.SUCCESS;
    }
}