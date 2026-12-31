package com.tac5studios.codexspellbrew.registry;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.Tier;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, CodexSpellbrew.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> ANVIL_CHARGE = sound("arcane_anvil.charge");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANVIL_FAIL = sound("arcane_anvil.fail");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANVIL_DESTROYED = sound("arcane_anvil.destroyed");
    public static final DeferredHolder<SoundEvent, SoundEvent> TABLE_CHANNEL = sound("arcane_table.channel");
    public static final DeferredHolder<SoundEvent, SoundEvent> TABLE_INFUSE = sound("arcane_table.infuse");
    public static final DeferredHolder<SoundEvent, SoundEvent> TABLE_FAIL = sound("arcane_table.fail");
    public static final DeferredHolder<SoundEvent, SoundEvent> CAULDRON_BREW = sound("arcane_cauldron.brew");
    public static final DeferredHolder<SoundEvent, SoundEvent> MAGUS_WORK = sound("magus.work");
    public static final DeferredHolder<SoundEvent, SoundEvent> MAGUS_REPEL = sound("magus.repel");
    public static final DeferredHolder<SoundEvent, SoundEvent> ATTUNE = sound("magus.attune");
    public static final DeferredHolder<SoundEvent, SoundEvent> GRIMOIRE_OPEN = sound("grimoire.open");
    public static final DeferredHolder<SoundEvent, SoundEvent> GRIMOIRE_PAGE = sound("grimoire.page");
    public static final DeferredHolder<SoundEvent, SoundEvent> GRIMOIRE_WRITE = sound("grimoire.write");
    public static final DeferredHolder<SoundEvent, SoundEvent> GRIMOIRE_REVEAL = sound("grimoire.reveal");
    public static final DeferredHolder<SoundEvent, SoundEvent> WARP = sound("warp.go");
    public static final DeferredHolder<SoundEvent, SoundEvent> WARP_OPEN = sound("warp.open");
    public static final DeferredHolder<SoundEvent, SoundEvent> WARP_PICK = sound("warp.pick");
    public static final DeferredHolder<SoundEvent, SoundEvent> STAR_HUM = sound("star.hum");
    public static final DeferredHolder<SoundEvent, SoundEvent> STAR_TAKE = sound("star.take");
    public static final DeferredHolder<SoundEvent, SoundEvent> AURELIOS_RISE = sound("aurelios.rise");
    public static final DeferredHolder<SoundEvent, SoundEvent> AURELIOS_FORM = sound("aurelios.form");
    public static final DeferredHolder<SoundEvent, SoundEvent> AURELIOS_FLIGHT = sound("aurelios.flight");
    public static final DeferredHolder<SoundEvent, SoundEvent> AURELIOS_VOICE = sound("aurelios.voice");
    public static final DeferredHolder<SoundEvent, SoundEvent> AURELIOS_PRESENCE = sound("aurelios.presence");
    public static final DeferredHolder<SoundEvent, SoundEvent> AURELIOS_LEAVE = sound("aurelios.leave");
    public static final DeferredHolder<SoundEvent, SoundEvent> AURELIOS_SCATTER = sound("aurelios.scatter");
    public static final DeferredHolder<SoundEvent, SoundEvent> WISH_GRANTED = sound("wish.granted");
    public static final DeferredHolder<SoundEvent, SoundEvent> AURELIOS_SPEAK = sound("aurelios.speak");
    public static final DeferredHolder<SoundEvent, SoundEvent> WINGS_UNFOLD = sound("wings.unfold");
    public static final DeferredHolder<SoundEvent, SoundEvent> DRAGONLING_CHIRP = sound("dragonling.chirp");
    public static final DeferredHolder<SoundEvent, SoundEvent> DRAGONLING_PURR = sound("dragonling.purr");
    public static final DeferredHolder<SoundEvent, SoundEvent> DRAGONLING_FLAP = sound("dragonling.flap");
    public static final DeferredHolder<SoundEvent, SoundEvent> DRAGONLING_HATCH = sound("dragonling.hatch");
    public static final DeferredHolder<SoundEvent, SoundEvent> SEEKER_BEAT = sound("seeker.beat");
    /** Tempest Edge's bolt. */
    public static final DeferredHolder<SoundEvent, SoundEvent> TEMPEST_EDGE = sound("enchant.tempest_edge");
    /** One sound per name, for the enchants after the starter set. */
    public static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> ENCHANTS = new HashMap<>();
    /** The thunder grows with the book's tier. */
    public static final Map<Tier, DeferredHolder<SoundEvent, SoundEvent>> ANVIL_SUCCESS = new EnumMap<>(Tier.class);

    /** The Arcane Table's, by the tier the book has now. Ascension Shards start at Rare and end at S Class. */
    public static final Map<Tier, DeferredHolder<SoundEvent, SoundEvent>> TABLE_ASCEND = new EnumMap<>(Tier.class);

    /** The Arcane Cauldron's, by the finished potion's tier. */
    public static final Map<Tier, DeferredHolder<SoundEvent, SoundEvent>> CAULDRON_DONE = new EnumMap<>(Tier.class);

    static {
        for (String name : List.of("runebrand", "runebrand_burst", "brewblade", "spellthief", "hexmark", "anchor_rune", "anchor_yank", "guardians_oath", "essence_surge", "wardbreaker", "counterglyph", "counterglyph_full",
                "counterglyph_spend", "quakeheart", "ward", "echo_volley", "echo_shot", "runefuse", "runefuse_burst",
                "wayshot", "essence_draw", "essence_shot", "alchemists_eye", "transmute", "rune_mirror", "spellguard",
                "aftertaste", "rune_step", "wraithstep", "essence_tap", "verdant_rune", "archivist", "deepcall",
                "ouroboros", "bahamut_charge", "bahamut_launch", "bahamut_blast", "leviathan", "tiamat",
                "tiamat_fire", "tiamat_frost", "tiamat_venom", "tiamat_storm", "tiamat_acid", "fafnir", "fafnir_block", "quetzalcoatl", "nidhoggr", "nidhoggr_rise",
                "jormungandr", "apophis", "vritra", "vritra_ground")) {
            ENCHANTS.put(name, sound("enchant." + name));
        }
        for (Tier tier : new Tier[]{Tier.EPIC, Tier.LEGENDARY, Tier.S_CLASS, Tier.GOD}) {
            CAULDRON_DONE.put(tier, sound("arcane_cauldron.done." + tier.id()));
        }
        for (Tier tier : Tier.values()) {
            ANVIL_SUCCESS.put(tier, sound("arcane_anvil.success." + tier.id()));
        }
        for (Tier tier : new Tier[]{Tier.RARE, Tier.EPIC, Tier.LEGENDARY, Tier.S_CLASS}) {
            TABLE_ASCEND.put(tier, sound("arcane_table.ascend." + tier.id()));
        }
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, SoundEvent::createVariableRangeEvent);
    }

    private ModSounds() {
    }
}
