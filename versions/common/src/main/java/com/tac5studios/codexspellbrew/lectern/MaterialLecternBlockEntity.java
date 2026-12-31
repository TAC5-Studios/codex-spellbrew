package com.tac5studios.codexspellbrew.lectern;

import com.tac5studios.codexspellbrew.compat.Nbt;
import com.tac5studios.codexspellbrew.compat.SpellBlockEntity;
import net.minecraft.world.Containers;
import com.tac5studios.codexspellbrew.registry.ModBlockEntities;
import com.tac5studios.codexspellbrew.registry.ModComponents;
import com.tac5studios.codexspellbrew.warp.WarpPadBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** What a lectern is made of and the book lying on it. */
public class MaterialLecternBlockEntity extends SpellBlockEntity {
    private static final String MADE_OF = "material";
    private static final String BOOK = "book";
    private static final float OPENS = 0.09F;

    private Block material = Blocks.STONE;
    private ItemStack book = ItemStack.EMPTY;
    private float open;
    private float wasOpen;

    public MaterialLecternBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LECTERN.get(), pos, state);
    }

    public Block material() {
        return material;
    }

    public ItemStack book() {
        return book;
    }

    public void lay(ItemStack stack) {
        book = stack;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** Client only: a new book opens its pages. */
    void unfold() {
        wasOpen = open;
        open = book.isEmpty() ? 0 : Math.min(1, open + OPENS);
    }

    public float open(float partialTick) {
        float t = Mth.lerp(partialTick, wasOpen, open);
        return t * t * (3 - 2 * t);
    }

    @Override
    public @NotNull ModelData getModelData() {
        return ModelData.of(WarpPadBlockEntity.MATERIAL, material);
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
    protected void write(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putString(MADE_OF, BuiltInRegistries.BLOCK.getKey(material).toString());
        if (!book.isEmpty()) {
            tag.put(BOOK, Nbt.save(book, registries));
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries) {
        ResourceLocation id = ResourceLocation.tryParse(tag.getString(MADE_OF));
        material = id == null ? Blocks.STONE : BuiltInRegistries.BLOCK.getOptional(id).orElse(Blocks.STONE);
        book = tag.contains(BOOK) ? Nbt.item(tag.getCompound(BOOK), registries) : ItemStack.EMPTY;
        if (level != null && level.isClientSide()) {
            requestModelDataUpdate();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** Its book falls out when it is broken. */
    public void preRemoveSideEffects(@NotNull BlockPos pos, @NotNull BlockState state) {
        if (level != null && !book.isEmpty()) {
            Containers.dropItemStack(level, pos.getX(), pos.getY() + 1, pos.getZ(), book);
        }
    }
}
