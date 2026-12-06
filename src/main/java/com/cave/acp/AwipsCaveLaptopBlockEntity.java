package com.cave.acp;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class AwipsCaveLaptopBlockEntity extends BlockEntity {

    @Nullable
    private BlockPos boundBroadcasterPos;

    @Nullable
    private UUID ownerUuid;

    @Nullable
    private String ownerName;

    public AwipsCaveLaptopBlockEntity(BlockPos pos, BlockState state) {
        super(AwipsCavePlugin.AWIPS_CAVE_LAPTOP_BE, pos, state);
    }

    @Nullable
    public BlockPos getBoundBroadcasterPos() {
        return this.boundBroadcasterPos;
    }

    public void setBoundBroadcasterPos(@Nullable BlockPos pos) {
        this.boundBroadcasterPos = pos;
        if (pos == null) {
            this.ownerUuid = null;
            this.ownerName = null;
        }
        this.setChanged();
    }

    @Nullable
    public UUID getOwnerUuid() {
        return this.ownerUuid;
    }

    @Nullable
    public String getOwnerName() {
        return this.ownerName;
    }

    public void setOwner(@Nullable UUID uuid, @Nullable String name) {
        this.ownerUuid = uuid;
        this.ownerName = name;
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
        if (this.ownerUuid != null) {
            output.putString("BoundOwnerUuid", this.ownerUuid.toString());
        }
        if (this.ownerName != null) {
            output.putString("BoundOwnerName", this.ownerName);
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

        String rawUuid = input.getStringOr("BoundOwnerUuid", "");
        if (!rawUuid.isEmpty()) {
            try {
                this.ownerUuid = UUID.fromString(rawUuid);
            } catch (IllegalArgumentException ignored) {
                this.ownerUuid = null;
            }
        } else {
            this.ownerUuid = null;
        }

        String rawName = input.getStringOr("BoundOwnerName", "");
        this.ownerName = rawName.isEmpty() ? null : rawName;
    }
}