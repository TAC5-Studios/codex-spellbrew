package com.tac5studios.codexspellbrew.warp;

import com.tac5studios.codexspellbrew.registry.ModBlockEntities;
import com.tac5studios.codexspellbrew.registry.ModComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.UUID;

/** What a warp pad is made of and what it is called. */
public class WarpPadBlockEntity extends BlockEntity {
    public static final ModelProperty<Block> MATERIAL = new ModelProperty<>();
    private static final String MADE_OF = "material";
    private static final String NAME = "name";
    private static final String ROOM = "room";
    private static final String OWNER = "owner";

    private Block material = Blocks.STONE;
    private String name = "";
    /** Set on a tower's pads, so their names show in each player's own language. */
    private String room = "";
    /** Who placed it. Null for a tower's pads and for pads placed by machines. */
    private @Nullable UUID owner;

    public WarpPadBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WARP_PAD.get(), pos, state);
    }

    public Block material() {
        return material;
    }

    public Component name() {
        if (!name.isEmpty()) {
            return Component.literal(name);
        }
        return room.isEmpty() ? WarpPadBlock.name(material) : Component.translatable("room.codex_spellbrew." + room);
    }

    public void own(UUID by) {
        owner = by;
        setChanged();
    }

    boolean ownedBy(UUID player) {
        return owner == null || owner.equals(player);
    }

    /** Pads only know the others of the same player. A tower's pads only know each other. */
    boolean linkedTo(WarpPadBlockEntity other) {
        return Objects.equals(owner, other.owner) && room.isEmpty() == other.room.isEmpty();
    }

    public void rename(String to) {
        name = to;
        changed();
    }

    public void furnish(Block madeOf, String inRoom) {
        material = madeOf;
        room = inRoom;
        setChanged();
    }

    private void changed() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public @NotNull ModelData getModelData() {
        return ModelData.of(MATERIAL, material);
    }

    @Override
    protected void applyImplicitComponents(@NotNull DataComponentInput input) {
        super.applyImplicitComponents(input);
        material = input.getOrDefault(ModComponents.MATERIAL.get(), Blocks.STONE);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.@NotNull Builder builder) {
        super.collectImplicitComponents(builder);
        builder.set(ModComponents.MATERIAL.get(), material);
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString(MADE_OF, BuiltInRegistries.BLOCK.getKey(material).toString());
        if (!name.isEmpty()) {
            tag.putString(NAME, name);
        }
        if (!room.isEmpty()) {
            tag.putString(ROOM, room);
        }
        if (owner != null) {
            tag.putUUID(OWNER, owner);
        }
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ResourceLocation id = ResourceLocation.tryParse(tag.getString(MADE_OF));
        // A pad outlives the mod its material came from.
        material = id == null ? Blocks.STONE : BuiltInRegistries.BLOCK.getOptional(id).orElse(Blocks.STONE);
        name = tag.getString(NAME);
        room = tag.getString(ROOM);
        owner = tag.hasUUID(OWNER) ? tag.getUUID(OWNER) : null;
        if (level != null && level.isClientSide()) {
            requestModelDataUpdate();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(@NotNull HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(@NotNull Connection connection, @NotNull ClientboundBlockEntityDataPacket packet, @NotNull HolderLookup.Provider registries) {
        loadWithComponents(packet.getTag(), registries);
    }
}
