package com.cave.acp.mixin;

import com.cave.acp.AwipsCavePlugin;
import com.cave.acp.BroadcasterAwipsData;
import com.cave.acp.network.BroadcasterAwipsNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Mixin(Entity.class)
public abstract class ItemEntityMixin {

    @Shadow
    public abstract Level level();

    @Inject(method = "remove", at = @At("HEAD"))
    private void acp$onEntityRemoved(Entity.RemovalReason reason, CallbackInfo ci) {
        if (!((Object) this instanceof ItemEntity itemEntity)) return;
        if (level().isClientSide()) return;
        if (reason != Entity.RemovalReason.DISCARDED && reason != Entity.RemovalReason.KILLED) return;

        ItemStack stack = itemEntity.getItem();
        if (stack.isEmpty() || !stack.is(AwipsCavePlugin.AWIPS_CAVE_LAPTOP_ITEM)) return;

        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData == null) return;

        CompoundTag tag = customData.copyTag();
        if (!tag.contains("BoundEasX") || !tag.contains("BoundEasY") || !tag.contains("BoundEasZ")) return;

        BlockPos broadcasterPos = new BlockPos(
                tag.getIntOr("BoundEasX", 0),
                tag.getIntOr("BoundEasY", 0),
                tag.getIntOr("BoundEasZ", 0)
        );

        UUID ownerUuid = null;
        if (tag.contains("BoundOwnerUuid")) {
            try {
                ownerUuid = UUID.fromString(tag.getStringOr("BoundOwnerUuid", ""));
            } catch (Exception ignored) {
            }
        }
        if (ownerUuid == null && itemEntity.getOwner() != null) {
            ownerUuid = itemEntity.getOwner().getUUID();
        }

        if (ownerUuid != null && BroadcasterAwipsData.removeTerminalByPlayerUuid(broadcasterPos, ownerUuid)) {
            if (level() instanceof ServerLevel serverLevel) {
                for (ServerPlayer online : serverLevel.getServer().getPlayerList().getPlayers()) {
                    BroadcasterAwipsNetwork.sendSyncToPlayer(online, broadcasterPos);
                }
            }
        }
    }
}