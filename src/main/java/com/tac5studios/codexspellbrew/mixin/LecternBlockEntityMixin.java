package com.tac5studios.codexspellbrew.mixin;

import com.tac5studios.codexspellbrew.grimoire.GrimoireLectern;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

/** Players only see a Grimoire or a guide book on a lectern if their game knows it is one. Other books stay as they are. */
@SuppressWarnings("DataFlowIssue") // "this" is the class it is mixed into
@Mixin(LecternBlockEntity.class)
public abstract class LecternBlockEntityMixin extends BlockEntity {
    private LecternBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(@NotNull HolderLookup.Provider registries) {
        return GrimoireLectern.isOne(((LecternBlockEntity) (Object) this).getBook()) ? saveCustomOnly(registries) : super.getUpdateTag(registries);
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return GrimoireLectern.isOne(((LecternBlockEntity) (Object) this).getBook()) ? ClientboundBlockEntityDataPacket.create(this) : super.getUpdatePacket();
    }
}
