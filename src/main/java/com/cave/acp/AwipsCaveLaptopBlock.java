package com.cave.acp;

import com.cave.acp.network.BroadcasterAwipsNetwork;
import com.cave.acp.network.CaveNetwork;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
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
                    laptopBe.setBoundBroadcasterPos(boundPos);
                    if (placer instanceof ServerPlayer serverPlayer) {
                        BroadcasterAwipsData.bindPlayerTerminal(boundPos, serverPlayer.getUUID(), serverPlayer.getName().getString(), pos);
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
            if (boundPos != null) {
                CompoundTag tag = new CompoundTag();
                tag.putInt("BoundEasX", boundPos.getX());
                tag.putInt("BoundEasY", boundPos.getY());
                tag.putInt("BoundEasZ", boundPos.getZ());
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
                BroadcasterAwipsData.markTerminalPickedUp(boundPos, pos);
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
            if (level.getBlockEntity(pos) instanceof AwipsCaveLaptopBlockEntity laptopBe) {
                boundEas = laptopBe.getBoundBroadcasterPos();
            }

            if (boundEas == null) {
                serverPlayer.sendSystemMessage(Component.literal("§cThis laptop is not bound to an EAS Broadcaster! Shift + Right-Click an EAS Broadcaster while holding it first."));
                return InteractionResult.CONSUME;
            }

            BroadcasterAwipsNetwork.sendSyncToPlayer(serverPlayer, boundEas);
            CaveNetwork.openCaveUI(serverPlayer);
        }

        return InteractionResult.SUCCESS;
    }
}