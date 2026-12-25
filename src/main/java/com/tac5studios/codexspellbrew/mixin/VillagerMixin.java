package com.tac5studios.codexspellbrew.mixin;

import com.tac5studios.codexspellbrew.config.MagusSettings;
import com.tac5studios.codexspellbrew.magus.JobSite;
import com.tac5studios.codexspellbrew.magus.Purse;
import com.tac5studios.codexspellbrew.magus.Restocking;
import com.tac5studios.codexspellbrew.registry.ModVillagers;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.gossip.GossipContainer;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Villager.class)
@SuppressWarnings({"unused", "resource"}) // called by the game; levels are the game's to close
public abstract class VillagerMixin extends AbstractVillager {
    @Unique
    private static final int CODEX_SPELLBREW$LOOK_AGAIN = 20;
    @Unique
    private static final double CODEX_SPELLBREW$NEAR = 12;

    private VillagerMixin(EntityType<? extends AbstractVillager> type, Level level) {
        super(type, level);
    }

    @Shadow
    private int numberOfRestocksToday;
    @Shadow
    private long lastRestockGameTime;

    @Shadow
    public abstract VillagerData getVillagerData();

    @Shadow
    public abstract GossipContainer getGossips();

    /** Other villagers learn two random trades per level; the Magus learns all of his, in order. */
    @Inject(method = "updateTrades", at = @At("HEAD"), cancellable = true)
    private void codex_spellbrew$learnAll(CallbackInfo ci) {
        VillagerData data = getVillagerData();
        if (data.getProfession() != ModVillagers.MAGUS.get()) {
            return;
        }
        var trades = VillagerTrades.TRADES.get(data.getProfession());
        VillagerTrades.ItemListing[] learned = trades == null ? null : trades.get(data.getLevel());
        if (learned != null) {
            for (VillagerTrades.ItemListing listing : learned) {
                MerchantOffer offer = listing.getOffer(this, random);
                if (offer != null) {
                    getOffers().add(offer);
                }
            }
        }
        ci.cancel();
    }

    /** The currency may have been switched since he learned his trades. */
    @Inject(method = "startTrading", at = @At("HEAD"))
    private void codex_spellbrew$currency(Player player, CallbackInfo ci) {
        if (getVillagerData().getProfession() == ModVillagers.MAGUS.get()) {
            Purse.refresh(getOffers());
        }
    }

    /** A Magus restocks more often for people he likes. */
    @Inject(method = "allowedToRestock", at = @At("HEAD"), cancellable = true)
    private void codex_spellbrew$restock(CallbackInfoReturnable<Boolean> cir) {
        if (MagusSettings.byReputation && getVillagerData().getProfession() == ModVillagers.MAGUS.get()) {
            cir.setReturnValue(Restocking.allowed(getGossips(), numberOfRestocksToday, level().getGameTime() - lastRestockGameTime));
        }
    }

    /** At work he stands inside the L, facing his blocks. */
    @Inject(method = "customServerAiStep", at = @At("TAIL"))
    private void codex_spellbrew$takePlace(CallbackInfo ci) {
        if (tickCount % CODEX_SPELLBREW$LOOK_AGAIN != 0 || getVillagerData().getProfession() != ModVillagers.MAGUS.get() || isTrading() || !getBrain().isActive(Activity.WORK)) {
            return;
        }
        getBrain().getMemory(MemoryModuleType.JOB_SITE).filter(site -> site.dimension() == level().dimension() && site.pos().closerToCenterThan(position(), CODEX_SPELLBREW$NEAR)).ifPresent(site -> {
            BlockPos spot = JobSite.inside(level(), site.pos());
            if (spot != null && !spot.equals(blockPosition())) {
                getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(spot, 0.5F, 0));
            }
        });
    }
}
