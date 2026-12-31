package com.tac5studios.codexspellbrew.compat;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.client.SeekerNeedle;
import com.tac5studios.codexspellbrew.grimoire.RecipeItem;
import com.tac5studios.codexspellbrew.registry.ModComponents;
import com.tac5studios.codexspellbrew.wish.DragonlingEggItem;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterConditionalItemModelPropertyEvent;
import net.neoforged.neoforge.client.event.RegisterItemModelsEvent;
import net.neoforged.neoforge.client.event.RegisterRangeSelectItemModelPropertyEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4fc;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class Looks5 implements Looks {
    private static final ParticleRenderType GLOW = new ParticleRenderType("SPELLBREW_GLOW", Pipes.GLOW);

    @Override
    public void register(IEventBus modBus) {
        modBus.addListener(Pipes::register);
        modBus.addListener(PadModel5::wrap);
        // A price in the server's currency only shows its name.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (ItemTooltipEvent event) -> {
            if (event.getItemStack().has(ModComponents.PURSE.get()) && event.getToolTip().size() > 1) {
                event.getToolTip().subList(1, event.getToolTip().size()).clear();
            }
        });
        modBus.addListener((RegisterItemModelsEvent event) -> event.register(id("material"), Material.CODEC));
        modBus.addListener((RegisterRangeSelectItemModelPropertyEvent event) -> event.register(id("needle"), Needle.CODEC));
        modBus.addListener((RegisterConditionalItemModelPropertyEvent event) -> event.register(id("beat"), Beat.CODEC));
        modBus.addListener((RegisterColorHandlersEvent.ItemTintSources event) -> event.register(id("part"), Part.CODEC));
    }

    @Override
    public ParticleRenderType glow() {
        return GLOW;
    }

    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, name);
    }

    /** The colour of one part of a dragonling egg or a potion recipe. */
    private record Part(int part) implements ItemTintSource {
        private static final MapCodec<Part> CODEC = com.mojang.serialization.Codec.INT.fieldOf("part").xmap(Part::new, Part::part);

        @Override
        public int calculate(@NotNull ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity holder) {
            return stack.getItem() instanceof DragonlingEggItem ? DragonlingEggItem.tint(stack, part) : RecipeItem.tint(stack, part);
        }

        @Override
        public @NotNull MapCodec<Part> type() {
            return CODEC;
        }
    }

    private record Needle() implements RangeSelectItemModelProperty {
        private static final MapCodec<Needle> CODEC = MapCodec.unit(new Needle());

        @Override
        public float get(@NotNull ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity holder, int seed) {
            return SeekerNeedle.needle(holder);
        }

        @Override
        public @NotNull MapCodec<Needle> type() {
            return CODEC;
        }
    }

    private record Beat() implements ConditionalItemModelProperty {
        private static final MapCodec<Beat> CODEC = MapCodec.unit(new Beat());

        @Override
        public boolean get(@NotNull ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity holder, int seed, @NotNull ItemDisplayContext context) {
            return SeekerNeedle.isLit(holder);
        }

        @Override
        public @NotNull MapCodec<Beat> type() {
            return CODEC;
        }
    }

    /** A warp pad or a lectern as an item, in the material it carries. */
    private record Material(List<BakedQuad> plain, ModelRenderProperties properties, Matrix4fc placed, Map<Block, ItemModel> made) implements ItemModel {
        private static final MapCodec<Unbaked> CODEC = RecordCodecBuilder.mapCodec(it -> it.group(Identifier.CODEC.fieldOf("model").forGetter(Unbaked::model)).apply(it, Unbaked::new));

        @Override
        public void update(@NotNull ItemStackRenderState out, @NotNull ItemStack stack, @NotNull ItemModelResolver resolver, @NotNull ItemDisplayContext context, @Nullable ClientLevel level, @Nullable ItemOwner holder, int seed) {
            made.computeIfAbsent(stack.getOrDefault(ModComponents.MATERIAL.get(), Blocks.STONE), this::dressed).update(out, stack, resolver, context, level, holder, seed);
        }

        private ItemModel dressed(Block block) {
            QuadCollection.Builder quads = new QuadCollection.Builder();
            PadModel5.dress(plain, block).forEach(quads::addUnculledFace);
            return new CuboidItemModelWrapper(List.of(), quads.build(), properties, placed);
        }

        private record Unbaked(Identifier model) implements ItemModel.Unbaked {
            @Override
            public @NotNull MapCodec<Unbaked> type() {
                return CODEC;
            }

            @Override
            public @NotNull ItemModel bake(ItemModel.@NotNull BakingContext context, @NotNull Matrix4fc placed) {
                ModelBaker baker = context.blockModelBaker();
                ResolvedModel resolved = baker.getModel(model);
                TextureSlots textures = resolved.getTopTextureSlots();
                return new Material(resolved.bakeTopGeometry(textures, baker, BlockModelRotation.IDENTITY).getAll(), ModelRenderProperties.fromResolvedModel(baker, resolved, textures), placed, new ConcurrentHashMap<>());
            }

            @Override
            public void resolveDependencies(@NotNull Resolver resolver) {
                resolver.markDependency(model);
            }
        }
    }
}
