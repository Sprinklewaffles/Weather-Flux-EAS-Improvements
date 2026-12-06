package com.cave.acp;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

public class AwipsCaveLaptopBlockEntity extends BlockEntity {

    @Nullable
    private BlockPos boundBroadcasterPos;

    public AwipsCaveLaptopBlockEntity(BlockPos pos, BlockState state) {
        super(AwipsCavePlugin.AWIPS_CAVE_LAPTOP_BE, pos, state);
    }

    @Nullable
    public BlockPos getBoundBroadcasterPos() {
        return this.boundBroadcasterPos;
    }

    public void setBoundBroadcasterPos(@Nullable BlockPos pos) {
        this.boundBroadcasterPos = pos;
        this.setChanged();
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (this.boundBroadcasterPos != null) {
            output.putInt("BoundEasX", this.boundBroadcasterPos.getX());
            output.putInt("BoundEasY", this.boundBroadcasterPos.getY());
            output.putInt("BoundEasZ", this.boundBroadcasterPos.getZ());
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        int x = input.getIntOr("BoundEasX", Integer.MIN_VALUE);
        int y = input.getIntOr("BoundEasY", Integer.MIN_VALUE);
        int z = input.getIntOr("BoundEasZ", Integer.MIN_VALUE);
        if (x != Integer.MIN_VALUE && y != Integer.MIN_VALUE && z != Integer.MIN_VALUE) {
            this.boundBroadcasterPos = new BlockPos(x, y, z);
        } else {
            this.boundBroadcasterPos = null;
        }
    }
}