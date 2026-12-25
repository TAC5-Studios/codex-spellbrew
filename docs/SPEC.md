# Codex: Spellbrew - Spec

Enchanting and alchemy mod for NeoForge, Codex family. Client and server (own particles, models and textures).
Versions: 1.21.1, 1.21.3-1.21.10, 1.21.11, 26.1, 26.2, 26.3 (same split as the other mods).

Status: design settled 20 Dec 2026 (Divine Tomes, potions, numbers, conflicts, visuals, guide, lecterns). 

Multi-loader planned from the start: NeoForge and Fabric, shared common code.

## 1. Tiers

Common, Rare, Epic, Legendary, S Class, plus Divine above S Class (shown in aqua).

- Divine enchants have one level only. One Divine enchant per item.
- Each enchant has its own starting tier, rarity cap and max level.
- Custom enchants per item, capped by tier: Divine 1, S Class 2, Legendary 3, Epic 4, Rare and Common no cap.

## 2. Enchant engine

- Own engine built on 1.21 data-driven enchantments (data/<ns>/enchantment/*.json) with the mod's own effect component types.
- Config-driven per enchant: trigger, effects per level, cooldown, chance, conditions.
- Other mods and plugins (AdvancedEnchantments, EcoEnchants) are inspiration only. No code or design copied.
- Modded gear is picked up through detection (no hard dependencies).

## 3. Enchants

40 enchants (6 starters + 34), tier-ranked, every one checked against existing enchant mods and plugins (see research.md). Numbers set 20 Dec 2026; values listed per level. "Test" marks numbers to confirm in game.

Starter set:

| Enchant | Start -> cap | Levels | Fits | What it does |
| --- | --- | --- | --- | --- |
| Bloodwake | Rare -> Legendary | 1-3 | Melee weapons | Heals 5/10/15% of damage dealt; healing past full health becomes absorption, up to 4 hearts, fading over 5 s |
| Rimefang | Epic -> S Class | 1-3 | Melee and ranged weapons | 10/15/20% chance to freeze the target for 2/3/4 s; frozen targets attack 30% slower |
| Nightshade | Common -> S Class | 1-5 | Bladed weapons (swords, daggers, knives) | Poison for 2 s at level 1 up to 6 s at level 5 (Poison I at levels 1-3, Poison II at 4-5); poisoned targets can't heal or regenerate |
| Tempest Edge | Epic -> S Class | 1-3 | Sword and mace | 8/12/16% chance to call lightning on the target for 5 hearts; 10 s cooldown. No Divine Tome |
| Second Skin | Rare -> Legendary | 1-3 | All four armor pieces, shield | Fully blocks one hit every 30/25/20 s; pieces don't stack, the best one counts |
| Featherstep | S Class | 1 | Boots | No fall damage from up to 30 blocks; higher falls take half damage |

Starter set as built (21 Dec 2026), every number in enchants.toml (reloads with /spellbrew reload):

- Bloodwake: only damage the target actually had left counts. Its absorption is separate from golden apples and never saved with the player.
- Rimefang: frozen means held in place, jumping included; attacks 30% slower for players and mobs, melee and ranged. A frozen target can't be frozen again until it thaws. Mobs that can't freeze (strays, polar bears and the like) are immune.
- Rimefang look: ice crystals burst out of the ground around the target and a clear block of ice locks it in for as long as it is frozen, then shatters when it thaws or dies.
- Nightshade: undead and other poison-immune mobs get neither the poison nor the healing block. Curing the poison brings healing back.
- Tempest Edge: own bolt in the tier's color, no fire, no blocks touched, only the target is hit. Cooldown is per wielder.
- Second Skin: counts hits from mobs, players, projectiles and explosions; not fire, falls, drowning, poison or the void. A raised shield or a hit right after another one doesn't use it up. Armor counts when worn, shields when held.
- Second Skin look: others see a glowing outline of the wearer; the wearer sees a pale shell of scales flash around their own screen (screen_flash in client.toml).
- Featherstep: feathers puff out on landings that would have hurt.
- Weapon enchants only trigger on real weapon hits (damage type tag codex_spellbrew:melee_hits) and projectiles fired from the weapon, never on thorns.

Enchant list:

| Enchant | Start -> cap | Levels | Fits | What it does |
| --- | --- | --- | --- | --- |
| Runebrand | Rare -> Legendary | 1-3 | Sword, axe | Hits brand a rune on the target; the 3rd brand within 4 s detonates all of them for 2/2.5/3 hearts and throws the target back like Knockback III |
| Brewblade | Epic -> S Class | 1-3 | Sword | Every 20/15/10 kills, brews a random potion you have brewed before into your inventory |
| Spellthief | Legendary -> S Class | 1-3 | Sword | Killing a mob in enchanted gear lends you one of its enchants on your matching piece for 60/90/120 s |
| Grudgebearer | Common -> Epic | 1-3 | Sword, axe | +10/15/20% damage to the last mob that hurt you, until it dies |
| Hexmark | Rare -> Legendary | 1-3 | Bow | Marks the target for 5 s: it takes +5/10/15% damage from everyone, you included; 10 s cooldown |
| Anchor Rune | Rare -> Epic | 1-3 | Sword, mace | First hit plants a rune under the target for 10 s; leaving its 6-block ring yanks it back for 1/2/3 hearts |
| Guardian's Oath | Common -> Epic | 1-3 | Sword | Double damage to mobs attacking your pets or villagers |
| Essence Surge | Legendary | 1-3 | Sword | Right-click spends 1 Essence of Magic: the item's other Spellbrew enchants act one level higher for 5/8/10 s, never past Legendary; 60 s cooldown |
| Shardseeker | Common -> Rare | 1-3 | Melee weapons | Essence Shards from kills have a 10/15/20% chance to roll one tier higher |
| Wardbreaker | Rare -> Legendary | 1-3 | Axe | Hits ignore 5/10/15% of the target's armor |
| Glyphshot | Rare -> Legendary | 1-3 | Bow, crossbow | Arrow plants a 3-block rune ward that hostile mobs can't enter for 3/4/5 s; 15 s cooldown |
| Echo Volley | Epic -> S Class | 1-3 | Bow | When you hit a mob, up to 3/5/8 of your arrows stuck in blocks within 16 blocks fly out at it again; 20 s cooldown (test) |
| Runefuse | Epic -> Legendary | 1-2 | Crossbow | Bolts stick and burst after 2 s for 3 hearts (Epic) / 4 hearts (Legendary), +25% vs armored targets |
| Wayshot | S Class | 1 | Bow | An arrow roots whatever it hits in place for 3 s; 10 s cooldown |
| Essence Draw | Legendary | 1 | Bow | Hold fully drawn for 3 s to charge an essence bolt: pierces every mob in its path, +25% damage, uses a normal arrow (no Essence of Magic); 10 s cooldown between charged shots (test) |
| Alchemist's Eye | Legendary -> S Class | 1-3 | Helmet | 10/15/20% chance of a bonus potion when brewing at the Arcane Cauldron, only potions already in the player's Grimoire |
| Transmute | Epic -> S Class | 1-3 | Helmet | 20/35/50% chance a bad effect on you flips to its good opposite at full duration: Poison -> Regeneration, Slowness -> Speed, Weakness -> Strength, Mining Fatigue -> Haste, Blindness -> Night Vision. Darkness can't flip |
| Rune Mirror | Rare -> Legendary | 1-3 | Chestplate | Any attack on you has a 5/10/15% chance to bounce back at the attacker |
| Concord | Legendary -> S Class | 1-3 | Chestplate | When you heal, any player within 8 blocks (no team needed) heals 10/20/30% of that amount; never anyone you're fighting |
| Spellguard | Legendary -> S Class | 1-3 | Chestplate | Arrows and other projectiles have a 10/20/30% chance to stop dead and drop at your feet |
| Counterglyph | Epic -> S Class | 1-3 | Shield | Each block stores a glyph on the shield, up to 10; at 10, your next attack deals +3/4/5 hearts, then it resets. Look: a ring of different glyphs lighting up one by one |
| Aftertaste | Rare -> Legendary | 1-3 | Leggings | When a drunk potion's effect ends, it comes back once at 25/35/50% of its duration |
| Rune Step | Epic -> Legendary | 1-3 | Boots | Double-tap sneak to blink 5/8/10 blocks forward in a rune flash; stops at the first wall; 20 s cooldown; ShieldWall hook |
| Wraithstep | Legendary | 1-3 | Boots | Below 4 hearts you turn into a ghost for 2/3/4 s: mobs lose track of you and you pass through them; 60 s cooldown |
| Lanternstep | Common -> Rare | 1-3 | Boots | Hostile mobs can't spawn on blocks you walked on for 1/2/3 min |
| Depthforged | Rare -> Epic | 1-3 | All armor | From Y 0 down, +1 armor toughness per 16 blocks, capped at 2/3/4 by level |
| Essence Tap | Rare -> Legendary | 1-3 | Pickaxe | Ores mined have a 2/4/6% chance to drop an Essence of Magic |
| Verdant Rune | Common -> Epic | 1-3 | Hoe | Crops grown on tilled soil have a 3/6/9% chance to drop a herb you've already found in the wild, broken or harvested by right-click |
| Archivist | Rare | 1-3 | Axe | Breaking a bookshelf has a 5/10/15% chance to drop a book. Roll: vanilla enchanted book 30%, Common 20%, Rare 20%, Epic 15%, Legendary 10%, S Class 5%. Epic and up from Archivist drop at 5% success |
| Deepcall | Epic -> Legendary | 1-3 | Fishing rod | 5/10/15% chance a catch comes from the deep instead (Essence Shard, nautilus shell, rare herb) |
| Quakeheart | Epic -> S Class | 1-3 | Mace | A smash attack sends a tremor stunning mobs within 4 blocks for 1/1.5/2 s; 60 s cooldown |
| Runemend | Epic | 1-3 | Any | Repairs 1 durability every 30/20/10 s |
| Attunement | Rare -> Epic | 1-3 | Any | The item's other Spellbrew enchants get +5/10/15% proc chance |

Enchant list as built (21 Dec 2026), every number in enchants.toml. A newer version adds its missing sections to an existing file and leaves the rest alone:

- Attunement adds percentage points: a 10% chance with +15 is 25%. Essence Surge raises the sword's other Spellbrew enchants one level, never past what a Legendary book reaches; with something usable in the other hand (a shield) it needs sneak + right-click.
- Runebrand, Runefuse, Anchor Rune bursts are magic damage on top of the hit and leave the normal hit timing alone.
- Brewblade and Alchemist's Eye use the potions a player has brewed (Arcane Cauldron or brewing stand), Verdant Rune the herbs picked in the wild. Both lists stay with the player through death and will feed the Grimoire. Divine potions and the Divine potions' herbs are left out (divine_potions, divine_herbs).
- Spellthief never writes on the item: the borrowed enchant is a note with an end time, shown in the tooltip. Curses, Spellbrew enchants, conflicts and anything the item can't hold are skipped.
- Glyphshot's ward pushes hostile mobs out, bosses excluded. Echo Volley only calls arrows with a clear line to the target. Essence Draw's bolt pierces every mob in its path.
- Rune Mirror sends the hit back as thorns damage, which can't bounce again. Spellguard drops arrows at your feet; other projectiles fizzle out.
- Depthforged: the best piece counts, pieces don't add up. Counterglyph stores its glyphs on the shield (tooltip).
- Lanternstep doesn't stop spawners, spawn eggs or commands. Essence Tap and Archivist do nothing with Silk Touch, so a block can't be placed and broken again for more rolls.
- Wraithstep: mobs forget you, can't target you and don't bump into you; you are drawn see-through.
- Rune Step goes straight ahead, takes steps of one block and stops at the first wall.
- When an enchant's cap is reached, every level of it can be found at that tier.
- Looks: runes, ground rings, rune circles, streams of light, potion swirls, ghosts, embers, pages and head marks (grudge, hex, oath, stun) are the mod's own particles, tinted by the enchant's tier. All 35 sounds are the mod's own.
- Open: ShieldWall hook for Rune Step.

Removed after the first in-game test (21 Dec 2026): Metronome. Dropped before it was built (24 Dec 2026): the shuriken enchant.

Removed: Magus' Favor, Magus Tongue and Magus Bond. Anything tied to the Magus is reputation only, never an enchant (faster restock and the like come from reputation). Wardbreaker, Counterglyph and Quakeheart replace them.

Conflicts (vanilla-style, can't share an item): Runemend / Mending, Rimefang / Fire Aspect, Rune Step / Wraithstep, Spellguard / Rune Mirror, Essence Draw / Wayshot. Everything else stacks.

Later maybe: vein miner, tree chopper.

## 4. Books and shards

- Every book carries an apply chance and an ascension chance. All book success chances and Essence Shard boosts go in 5% steps only (5, 10, 15, 20 ...), never odd values.
- One book item per tier (Common to S Class); enchant, level, both chances and attempts left are stored on the book. Ranges and attempts in books.toml. Every book's tooltip has a short line on what the enchant does (21 Dec 2026); exact numbers stay in the Grimoire.
- `/spellbrew book <players> <enchant> [tier] [level]` gives a book (spellbrew.give).
- Essence Shard: raises the apply chance by a random amount in 5% steps, stackable up to 100%. The value is rolled when the shard drops and shown on the shard. Tier must match the book's tier. No Divine tier Essence Shard.
- Ascension Shard: levels a book up. Alternates tier then level: a next-tier shard raises the tier, a second shard of that tier raises the level. Tiers step one at a time (Rare shard for Common books, Epic for Rare, Legendary for Epic, S Class for Legendary). No Common Ascension Shard. S Class books can't ascend to Divine. At the rarity cap, shards go straight to level; a fully capped book takes none. A failed ascension uses up the shard only. Each shard also carries its own ascension chance bonus (5% steps, rolled when it drops, shown on the shard), added to the book's ascension chance for that attempt, capped at 100%.
- Shard bonuses: 5-100% by default for both kinds, ranges in shards.toml ([success]). Shards only stack with the same tier and value. Every shard has a line of lore; the Divine Shard has no percentage because Divine Tomes always succeed.
- Divine Shard: tradable currency for Divine Tomes at the Master Magus.
- Shards are applied to books at the Arcane Table.
- Drops (20 Dec 2026): each kill first gets a roll at 10-30% (picked fresh per kill), then a 40% chance a shard drops, so about 4-12% of kills drop one. The shard is a random Essence or Ascension Shard of the rolled tier (Common is always Essence); 1% of drops are a Divine Shard instead. Tier weights - normal mobs: Common 60, Rare 25, Epic 10, Legendary 4, S Class 1; minibosses (config list, default Warden, Elder Guardian, Ravager, Evoker, Piglin Brute): 25/30/25/13/7; bosses (c:bosses entity tag): 10/25/30/20/15. Loot chests: 40% chance of a shard, normal weights. All numbers in shards.toml.

- Divine Tomes can also turn up in ancient city, nether fortress, end city and stronghold chests, 1% by default (books.toml [divine_tomes]).

## 5. Applying enchants

- Books go onto gear at the Arcane Anvil (21 Dec 2026), the mod's own anvil block, no XP cost and it never wears out. Three slots: book, gear, Essence of Magic. Every apply costs one Essence of Magic, even at 100%.
- Arcane Anvil recipe: anvil in the center, Essence of Magic above it, amethyst blocks in the four corners, crying obsidian in the other three slots. Switch in features.toml.
- Arcane Anvil menu: own obsidian panel; a turning spell circle around the gear, ringed by 20 gems that light up for the success chance (5% each); small gems under the book show attempts left.
- Applying runs a ritual (21 Dec 2026, 2.5 seconds, ritual_ticks in books.toml): the book comes apart into pages and runes, the Essence turns to light and both stream into the gear. The result is only rolled when it ends. Nothing can be moved in or out of the three slots meanwhile; closing the menu early gives everything back unused.
- Success is lightning with a thunder crack that grows with the tier, each tier with its own finish and sound matching its book: Common one bolt and a candle flame; Rare two bolts and ripples of blue light; Epic three bolts and a violet eye that opens, blinks and closes behind the gear while smoke pours down; Legendary four bolts and a golden sun rising behind the gear with sweeping beams; S Class five bolts and molten cracks across the panel beating like a heart, then sealing; Divine a five-strike storm over the whole screen with swirling runes the last strike drives into the gear. The enchant's name rises from the gear.
- Failure looks the same for every tier: the spell circle shatters and the book drops back in its slot; on the last attempt the book burns up.
- All anvil sounds are the mod's own. Volume in books.toml; effects, lightning, shake and flash strength per player in client.toml. The game's "Hide Lightning Flashes" option turns the flashes off.
- A book only replaces the same enchant on the gear when its level or tier is higher. Per-tier limits are in books.toml. What fits is decided by item class plus the tags codex_spellbrew:fits/*, so packs can add gear.
- Spellbrew enchants can't come from the enchanting table, loot or /enchant, and a vanilla anvil never moves or raises them. Gear with Spellbrew enchants can be repaired there but not used up as the second item; the grindstone refuses that too when it would destroy an Epic or higher enchant.
- A failed apply uses up the Essence of Magic. The book is destroyed on its third failed attempt (tooltip shows attempts left).
- No anvil combining of same books. Vanilla's "Too Expensive" cap is removed.
- Grindstone strips Common and Rare enchants only.

## 6. Essence of Magic

Dust made from an Essence Shard in the anvil (shard in, dust out) or the stonecutter. Amount by shard tier: Common 1-2, Rare 2-3, Epic 3-4, Legendary 4-5, S Class 5-6.

## 7. Divine Tomes

- One level, always succeed.
- Obtained two ways: Master Magus trade (Divine Shards) or a 1% chest find, only in ancient city, stronghold, nether fortress and end city chests. No boss drops.
- Own loot table for Divine Tome rarity.

### Divine enchants (20 Dec 2026)

- New enchants named after legendary dragons; effects take inspiration from Overlord's World Items (not their names). More can come later, and server owners can make their own, always under the one-Divine-enchant-per-item rule.
- Every Divine enchant has a 15-minute cooldown.
- Armor Divine enchants fire with a keybind, default Z (rebindable; check against the pack's controls on Test). Wearing more than one: hold Z for a radial menu to pick.
- Divine enchants can never go on Crystal Tools items.

| Divine enchant | Fits | What it does | Look |
| --- | --- | --- | --- |
| Ouroboros | Any weapon or tool | Max durability doubled. Never breaks: at 0 it's reborn at full, +5% per rebirth (damage on weapons, mining speed on tools), capped at 5 rebirths (+25%), bonus stays | A glowing gold serpent wraps the player, swallows its tail and bursts into gold sparks as durability refills |
| Bahamut | Sword, mace | One giant charged fireball, much bigger than a ghast's; blast equals a 3x3x3 block of TNT going off at once; respects claims | Hold to charge: a small sun forms (white-hot core, dark violet shell), flies trailing gold embers, hits with a blinding white flash and a rolling ring of fire (test) |
| Leviathan | Trident | Tidal wave where the trident lands, 12-block radius: strong knockback and slowness. Drowning by distance from impact: within 3 blocks 15 s, 6 -> 10 s, 9 -> 5 s, 12 -> 3 s (1 heart/s, armor doesn't block it). Water is visual only, no blocks | The ground swirls into a whirlpool, a water serpent rears up and crashes down, rings of water roll out, bubbles hang in the air |
| Tiamat | Chestplate | Five heads hit the five nearest enemies, 8 hearts each, no boost can push a head past 10 hearts (armor and resistance still apply). Fire burns 5 s, frost slows 8 s, poison +3 hearts over 6 s, lightning stuns 2 s, acid -25% armor for 10 s (test) | Five great heads rear up behind the caster in a private's chevron, the middle one highest, and roar; then each turns to its target and breathes its element (fire, frost, venom, lightning, acid), about 6 s in all. In first person the necks arch overhead, clear of the aim |
| Fafnir | Leggings | 10 s of 90% less damage from the front and sides, full damage from behind | Glowing gold scales on legs and back, with a dull cracked patch on the back (test) |
| Quetzalcoatl | Boots | A cyclone forms for 10 s: enemies within 10 blocks are lifted about 20 blocks and dropped (fall damage); the player stays planted in the eye | A towering cyclone full of jade and turquoise feathers around a calm glowing eye; holds 1-2 s, then expands outward explosively |
| Níðhöggr | Axe | For 30 s, every mob you kill rises as an undead ally for 5 minutes, up to 5 at once | Black roots burst up and wrap the mob; it rises in dark green smoke with glowing eyes |
| Jörmungandr | Shield | A serpent ring 9 blocks across for 20 s keeps hostiles out; projectiles bounce off; touching it applies venom; the player can step out any time | Sea-green serpent ring at knee height, mostly see-through so it never blocks the view; head rises behind the player |
| Apophis | Helmet | Hostile mobs within 15 blocks attack each other for 20 s; players caught in it get nausea and a scrambled hotbar | A red-and-black eclipse over the head; turned mobs get red-glowing eyes |
| Vritra | Bow | Direct hit: any regular mob is erased; bosses and players take 15 hearts. Ground hit: shockwave of 8 hearts plus Slowness IV for 30 s within 12 blocks | Direct hit: the target dries out and crumbles into sand. Ground hit: cracks rip out in a ring with a rolling dust wall (test) |

Divine enchants as built (21 Dec 2026), every number in enchants.toml:

- How each is called: Z for armor and Jormungandr's shield (either hand); with more than one, holding Z opens a wheel with the time each still needs. Bahamut: hold right-click 2 s and let go (letting go early costs nothing). Nidhoggr: right-click. Leviathan and Vritra: sneak while throwing or shooting (sneak_to_call), so an ordinary shot never spends the cooldown. Ouroboros works by itself.
- Only one Divine enchant works at a time: until it is over, no other can be called (one_at_a_time). Fafnir, Quetzalcoatl, Jormungandr, Apophis and Nidhoggr count for as long as they last, Bahamut from the moment it charges, the single strikes for 3.5 s. A refused call costs nothing. Ouroboros works by itself: it is never blocked and blocks nothing.
- Enemies are hostile mobs, anything hunting you and players you fought in the last 30 s. Pets, allies and bystanders are left alone; Bahamut's blast hurts everyone but the caster.
- Ouroboros: while its cooldown runs, the item holds on to its last point of durability instead of breaking. Rebirths and the bonus show in the tooltip.
- Bahamut: 27 explosions of TNT strength in the caster's name, so claims and grief protection apply. break_blocks turns block damage off.
- Tiamat: dragon damage, armor and resistance count, capped at 10 hearts per head before armor.
- Fafnir counts anything from behind as unprotected; damage with no direction is reduced.
- Quetzalcoatl doesn't lift bosses. Jormungandr's venom is Poison II, so undead mobs are kept out but not poisoned.
- Nidhoggr: mobs that can't fight, and creepers, come back as zombies. The risen drop nothing, don't burn in the sun, follow their owner and survive a restart. Bosses and minibosses don't rise.
- Vritra: bosses, minibosses and players take 15 hearts instead of being erased.
- Looks are the mod's own geometry (DragonArt), no entities or blocks. Sounds are the mod's own.

### Aurelios, the 7-Star Dragon (seven Celestial Stars and a wish)

- Lore: Aurelios is also known as the 7-Star Dragon, a celestial being of light and peace. His name appears with that title when he is summoned, and he speaks in the wish screen as a calm, kind being, never a threat.
- Seven orbs on the whole server, never more. After each wish they scatter to random surface spots: reachable, never buried, not out in the open (under trees, in tall grass, on cliff ledges). Claimed land is fair game.
- Seeker: a craftable compass-like item (Essence of Magic) that points to the nearest orb and pulses faster the closer you get. No coordinates.
- Celestial Stars: glass orbs, one per rainbow colour, with 1-7 aqua runes swirling inside. They hum and glow brighter near each other.
- As built (23 Dec 2026): the stars hide in the Overworld, anywhere inside the world border (24 Dec 2026; the game's own or ChunkyBorder's, round ones too). With no border, or with wishes.toml [stars] within_border off, 300-3,000 blocks from the world spawn (distance). Stars outside a border that shrank hide again inside it. Each is laid out when someone first comes near: under leaves, in tall plants or on a ledge where there is one. A star that lands in water hides again elsewhere. Right-click picks one up.
- A star can't go into backpacks or shulker boxes. One that is destroyed, falls into the void or isn't carried for 7 real days (lost_after_days, 0 = never) hides again. Copies and stars from the creative menu or /give fade within a second.
- Tooltip: "One of seven." and "When all seven share the sky, the stars align." It never says what the stars do.
- Seeker recipe: amethyst shards in the corners, 4 Essence of Magic on the sides, a compass in the middle. The needle turns freely and stays silent when no star is hidden. It doesn't point to stars other players carry unless seeker.finds_carried is on.
- Staff: /spellbrew stars lists all seven, "scatter" hides them again, "gather" puts all seven in your pockets (spellbrew.stars).
- Summon: the sky darkens (no rain ever falls), an aurora ripples, the stars rise and orbit, and Aurelios forms from starlight (translucent indigo body dotted with stars, mane in the seven orb colours) and hovers high in the air. After the wish he breaks into starlight and the stars shoot off in seven directions.
- As built (23 Dec 2026): right-click any star with all seven in your pockets, in the Overworld under open sky. The stars circle the caller and climb, an aurora opens, a beam joins ground and sky, and Aurelios forms from the tail to the head out of starlight streaming in from all over. He flies like a serpent: his body follows the line his head takes, with waves running down it. His mane runs through all seven colours. Name and title show when he opens his eyes, high in the aurora; then he sweeps down, flies round the caller one and a half times with the stars winding round him, and threads himself into a lying eight (infinity) with his head out in front, bowed to the caller. The seven stars run through a smaller eight inside his. The wish screen opens as he comes to rest. He stays until the caller presses Farewell, before or after the wish; without a wish he asks once more, since the stars go with him. If the caller logs off, dies, goes out of sight or is AFK (no input at all) he waits 180 s for them (wishes.toml [summoning] waits). Then he breaks into starlight and the stars shoot off seven ways and hide again.
- Only one summoning at a time. If the server stops during one, the stars hide again on the next start. Players within 256 blocks (seen_from) see the night come; it is only drawn, so the real time and weather don't change. client.toml [aurelios]: aurora strength, dark_sky on or off.
- As built (23 Dec 2026), wish screen: a panel at the bottom of the screen with the log on top and the answers below, no dimming, so he stays in view. Ask who he is, why he grants wishes, what it costs and what becomes of the stars, then hear the wishes; each is confirmed before it counts. Wishes that need an item, a name or a colour ask for it in the same panel. Closing the screen does not end the talk: right-click reopens it. Only the caller can wish. Wishes that can't apply (already granted, nothing that fits, a mod missing) are not offered.
- wishes.toml [wishes]: offers, without, trove, rain, coffers. wish_names.toml holds the word lists for the names of the perfect pieces. Permanent wishes stay with the player through death.
- Commands (node spellbrew.stars): /spellbrew wish opens the talk without a summoning, /spellbrew wish <id> offers just that one, /spellbrew wish clear takes all permanent wishes off again.
- As built (23 Dec 2026), all 50 wishes are in. Dragon wings: one item per Divine dragon, random. Use them to wear them over any armor (a place of their own on the back, kept through death); a button in the inventory takes them off. They fold, open on a run or a stretch, and beat in the air. They glide like an elytra (jump in the air, rockets work) and never wear down; wishes.toml [wishes] wings_fly = false makes them looks only. An elytra or cape underneath is hidden, and an elytra doesn't wear down while the wings carry. Used on a wall they hang there, used on an armor stand it wears them (sneak with an empty hand to take them off).
- Dragonling: comes as an egg in the colours of a random Divine dragon. Use it on a block to hatch it; a name on the egg becomes its name. Right-click: follow, sit, then up on a shoulder (one on each side). It stays up there through jumps, damage, death, teleports and dimensions. Sneak and right-click the ground with an empty hand, or use the button in the inventory, to set it down. Sneak and right-click with an empty hand: back into the egg. It follows through teleports and dimensions and can't be hurt.
- Dragon Scale trim: the wish gives 4 smithing templates. Copying one takes 7 diamonds and an Essence of Magic.
- Wish screen: a dialogue screen with a conversation log between the player and Aurelios. Each summon offers 5 wishes picked fully at random from the pool of 50 (the groups below only organize the pool).
- Gear and books: random Divine Tome; Max book (any Spellbrew or vanilla enchant at its highest tier and level, 100% success); Perfect piece (netherite armor piece or weapon with a generated name and 3 random Legendary enchants that fit that exact item; names come from config word lists of a few thousand words, separate pools for weapons, armor and tools, owners can add words); Ascension (chosen item's enchants go up one tier, to their caps; inventory picker); Unbreakable (chosen item never loses durability; inventory picker); Shard trove (32 Ascension Shards across tiers).
- Potions and herbs: Brewer's crate (5 random custom potions, learned or not); Herb garden (seeds for any herbs, found or not); Elixir of the dragon (a random Divine potion); Endless draught (one Epic potion becomes infinite; Epic only); Grimoire page (unlocks one random undiscovered recipe); Alchemist's Satchel (everything needed to brew one random custom potion, in Spellbrew's own container).
- Riches: Dragon's Hoard (the ultimate wish: a 27-slot chest of random loot from every installed mod, vanilla and Spellbrew); Ore vein (a stack each of diamonds, emeralds and netherite scrap); Shard rain (Essence Shards across tiers); Divine gift (5 Divine Shards); Experience (30 levels); Server coffers (a big payout in the server's currency, if it has one).
- Permanent power-ups: Dragon's vigor (+2 hearts); Swiftness of wind (+10% speed); Dragon's sight (Night Vision); Iron will (-10% damage taken); Steady hunger (hunger drains 25% slower); Dragon's luck (+5 Luck).
- Fun: Dragon wings (wearable, detachable for display on walls and armor stands; one style per Divine dragon, random); title "Dragon's Favor" (with Title Scrolls); Dragon pet (a tiny tamed dragon that follows you); Rename (Aurelios asks the player to type the name; animated glowing name, colours picked by the player, default gold to aqua); Dragon Scale armor trim; Dragon's gaze (eyes glow in a chosen colour).
- More permanent wishes: Dragonhide (immune to fire and lava), Gills of the Deep (breathe underwater), Scholar's mind (+25% XP), Dragon's grip (+15% mining speed), Venomblood (immune to poison), Witherproof (immune to wither), Enderkin (endermen don't anger when looked at), Piglin's friend (piglins stay calm without gold), Village hero (always Hero of the Village discounts), Frostborn (never freeze, walk on powder snow), sculk shriekers never go off for you (a Warden already there still hunts), Wyrmscale (armor loses durability 25% slower), Beastmaster (animals tame on the first try), Deep pockets (an extra row of 9 inventory slots), Lightbearer (gives off torch light), Soulkeeper (keep XP levels on death), Tideward (immune to Mining Fatigue), Smith's blessing (anvils never chip), Creeper's respect (creepers never target you), Webwalker (cobwebs don't slow you).


## 8. The three blocks

Changed 21 Dec 2026: one block per job. Arcane Anvil = putting books on gear (section 5), Arcane Table = shards on books, Arcane Cauldron = potions only.

### Arcane Table

- One block, crafted only: rune-carved crying obsidian with glowing aqua runes, a rune circle on top and a floating book that opens and turns towards whoever comes close.
- Recipe (shaped): amethyst block / Essence of Magic / amethyst block; crying obsidian / enchanting table / crying obsidian; amethyst block / crying obsidian / amethyst block. Needs a pickaxe, like the Arcane Anvil.
- Menu: an open spellbook. Left page: the book floats in a turning rune circle, the shard goes in the slot below it. Right page: name, tier and level with what the shard would change, 20 gems for the chance (5% each), and the button.
- An Essence Shard of the book's tier always works. An Ascension Shard rolls the book's ascension chance plus the shard's bonus. Wrong or useless shards are refused with the reason on the button and nothing is used up.
- The rune circle takes the color of the book's tier, and one light circles the book for each of its levels.
- Every ascension has its tier's own look and sound, smaller than the Arcane Anvil's and growing with the tier: Rare = rings on water with bowed glass; Epic = the eye opens and blinks over a dark choir; Legendary = a sun with beams over both pages, harp, drums and horns; S Class = burning cracks and a heartbeat that shakes the menu, gong and low horn. A new level plays the same show smaller, faster and quieter.
- The table's sounds are strings, glass, bowls and turning pages; chimes and thunder belong to the anvil.
- Using a shard takes 1.8 seconds with its own animation and sounds; the result is decided at the end, the slots are locked until then, and closing the menu early gives everything back.
- Switch in features.toml, time and volume in books.toml ([arcane_table]), effect strength in the client settings.

### Arcane Cauldron

- One block, crafted only (also part of the Magus job site, see section 9). Potions only, see section 12. Right-click opens its menu.
- Crying obsidian, fixed glowing aqua runes; liquid is an animated rotating rainbow gradient, bubbling and glittering.
- Recipe (shaped): amethyst block / crying obsidian / amethyst block; crying obsidian / nether star / crying obsidian; amethyst block / cauldron / amethyst block. Any tool gets it back, since it holds a nether star.
- Menu: the cauldron from above, a round stone slab with nine sockets around the brew, one ingredient each in any order. Shift-click drops one item into the next empty socket. No recipe hints: the button counts the ingredients and says "Nothing stirs" when nine of them make nothing (nothing is used up). When they do make something, the brew takes on the potion's tier color.
- Brewing takes 3 seconds: the ingredients leap in one by one, the brew boils up and fire climbs around the rim. The sockets are locked meanwhile; closing the menu early gives everything back. The potion rises out of the middle and has to be taken before the next brew. Honey and dragon's breath leave their bottle in the socket.
- Every tier has its own ending and sound: Epic = giant bubbles, the biggest carries the potion and bursts; Legendary = a golden fountain that falls back into the nine sockets; S Class = a whirlpool with a black throat that throws the potion out in a pillar of fire; Divine = the brew turns to light and two wyrms, aqua and gold, climb around each other and meet above it.
- The cauldron's sounds are water, fire, organ, drums and voices; nothing shared with the anvil or the table.
- Recipes are datapack files: data/<namespace>/recipe/ with type codex_spellbrew:arcane_brewing, nine ingredients and a result.
- Switch in features.toml, time and volume in potions.toml ([arcane_cauldron]), effect and shake strength in the client settings.

## 9. Magus

- Villager profession. Vanilla villager mechanics.
- Job site (22 Dec 2026): all three Spellbrew blocks together in an L, not one block. The Arcane Table is the corner, the Arcane Cauldron and the Arcane Anvil touch two neighbouring sides of it. Any direction and mirrored both count; which way the anvil faces doesn't matter. The open spot inside the L is where the Magus stands.
- Taking any of the three away breaks the job site: a Magus nobody has traded with loses the job, one with trades keeps them but can't restock until it is put back (as with vanilla job blocks).
- Look: pointy hat, mask over nose and mouth, black robe with glowing aqua runes and purple trim, hat matches robe; eye whites glow aqua, pupils visible.
- As built (22 Dec 2026): each level sells a random enchant book and an Essence Shard of its tier; a Master also sells one random Divine Tome for 5-8 Divine Shards. He knows every trade of his level, not two random ones. Better chances cost more: the price in magus.toml is for 50%. Books 8/20/36/60/96 emeralds, shards 4/8/14/24/40. Prices, stock and the item he takes are in magus.toml. Vault money comes later, with the Economy hook.
- At work he stands in the open spot of the L.
- Trades: one tier up per level (Novice Common -> Master S Class), two trades per level; Master adds a third trade selling a random Divine Tome for Divine Shards (price by book and reputation; Hero of the Village and curing lower it).
- Anything tied to the Magus works through reputation only, never through enchants (e.g. faster restock comes from reputation).
- Apprentice level also sells the Grimoire (see 14).
- Trade currency set in config: emeralds by default, any item, or a Vault balance via Elements: Vault.
- As built (23 Dec 2026): emeralds by default (item in magus.toml). The switch is features.toml [magus] server_currency (restart): he then takes the server's own currency straight from the player's balance, through Elements: Vault. Prices are written the way the server's economy writes them, with no icon or item of our own. Each 1 of a price in magus.toml costs `worth` of it. Every Magus changes over, both ways, the next time somebody trades with him. Discounts, demand and the Grimoire's Essence of Magic work as before; Divine Tomes still cost Divine Shards. Without an economy he takes the item.
- Restocking (magus.toml [restock]): twice a day like any villager, up to 6 times with the best reputation anyone has with him (trading alone gives a third, a cure all of them), and with shorter breaks in between.

## 10. Magus tower

- Placement (24 Dec 2026), two switches in tower.toml:
  - random_placement, on by default: towers stand on their own in the biomes that suit each kind (biome tags codex_spellbrew:magus_tower/plains, desert, savanna, taiga, snowy), at least 12 chunks from a village. spacing 40 and separation 16 chunks.
  - near_villages, off by default: one per 1-3 villages, close to the village and in its style. For servers with villages of their own design.
- Land generated before the mod was added gets towers too (existing_land, on by default): raised as a player comes near, never on claimed land (Elements: Claims, FTB Chunks, Open Parties and Claims), where anything was built, in water or within 64 blocks of a player. Trees are felled and the ground is graded. Untouched land is the block tag codex_spellbrew:wild_land.
- /locate structure codex_spellbrew:magus_tower finds them, and raises the nearest one in old land if it is still due.
- Three levels: bottom = loot chests and chiseled bookshelves with real books; middle = living quarters; top = the Magus and his job site (Table, Cauldron and Anvil in their L). Floors linked by warp pads.
- Style matches the villages of its biome: same block palette and build design as that village type (plains, desert, savanna, taiga, snowy), always with crying obsidian, colour accents and glowing aqua runes. Must look nothing like Terralith's Mage Tower.
- Aqua rune particles rise from within 4 blocks of the walls to half the tower's height above the roof, light and thinning; client setting to turn them down or off.
- Structure: a compound tower, not a single tower (inspiration pics, no copies):
  - A tall main tower whose top floor flares out over the walls, with a ring balcony and a tall pointed roof.
  - 1-3 smaller turrets with their own pointed roofs, joined to the main tower by short wall bridges, placed evenly around it.
  - Bay rooms jutting out from the upper floors on corbels.
  - A rocky stone mound at the base with steps winding up to the entrance.
  - Roofs, walls and timber use the village's blocks.
- Generation (different from the template, jigsaw and code-piece methods in research.md):
  - The shell is built in code: main tower height and width, turret count and height, and bay rooms change every time.
  - Each floor's interior is picked from the room set below.
  - No stairs inside: floors connect only by warp pads.
  - Rune particles and the village's palette go on top.
- Rooms (one picked per floor, laid out symmetrically):
  - Bottom: Archive (rows of chiseled bookshelves, lectern in the middle, loot chests at the row ends), Reliquary (loot chests in rune-lit wall alcoves, display pedestal in the center), Scriptorium (writing desks, chiseled bookshelves behind them, chests under the desks), Hearth Room (fireplace, dining table, pantry).
  - Middle: Bedchamber (the Magus's bed, wardrobe, small desk), Study (reading nook, ingredient shelves, work table).
  - Top (the job site and the Magus): Ritual Hall (the L in a rune circle set into the floor), Observatory (the L under an open or glass roof, star-chart floor), Balcony Hall (the L in the center, open arches onto the ring balcony all the way round).
- Greenhouse: a separate glass building next to the tower, growing alchemy ingredients, in the village's blocks.
- Built 22 Dec 2026. With near_villages the tower stands 70-88 blocks from the middle of its village (config, at most 88), on the flattest dry spot of the ring, with its door toward the houses and the greenhouse behind it. Everything is worked out from one seed; both sides of the entrance match.
- Turrets hold a small store room each. The bedchamber's bed or the study's reading nook sits in the front bay.
- The Magus starts as an Apprentice, so he sells the Grimoire from the first day. His Table, Cauldron and Anvil are attuned to him.
- Runeleaf grows wild around the tower (config) and in the greenhouse, nowhere else.
- New blocks: Runed Obsidian (crying obsidian with one of six glowing runes) and the Rune Heart on the tip of the roof, which sends up the runes. Strength of those runes is a client setting (client.toml, [magus_tower]).
- Loot tables: codex_spellbrew:chests/magus_tower, magus_turret, magus_pantry.
- Command for staff: /spellbrew tower <plains|desert|savanna|taiga|snowy> [seed] raises one at your feet (spellbrew.tower).
- Settings: tower.toml.

## 11. Warp pads

- Hub network: a player's own pads within 32 blocks join one network (other players' pads never do; a tower's pads only link to each other; only the owner can rename a pad, anyone can use it); stepping on a pad opens a menu of the others (named pads).
- The runes on a placed pad turn slowly one way, the middle circle the other way (client.toml [warp_pad] spin, 0 = still).
- Recipe: 3 slabs/plates/shards on top, Essence of Magic in the middle, 3 blocks on the bottom; yields 2. Versions: stone, polished blackstone, copper, gold, iron, amethyst. Other mods' non-wood blocks with a matching slab or plate get versions automatically.
- Placement blocked in others' claims (Elements: Claims, FTB Chunks, OPAC): those mods stop it themselves, like any other block.
- Standing on a pad for a moment opens the list; so does right-clicking it. The name of the pad you stand on can be typed over at the top. Range in tower.toml.
- Later maybe: a long-distance block.

## 12. Potions

- Vanilla potions stay in the brewing stand. Every custom potion is brewed only in the Arcane Cauldron, with all nine slots filled.
- Custom potions never repeat a vanilla potion's effect.
- Divine tier potions exist (replaces the old "no Divine tier" line).
- Chunks generated before the mod was added are sown once, except claimed ones and ones with chests, beds and the like near the surface (features.toml, [herbs] existing_land).
- Herbs: each grows wild as small, rare patches in its own biome. Harvesting gives the herb plus a 30% seed drop; seeds can be farmed anywhere and grow faster in the Greenhouse.
- Herb plants stand on any sturdy ground or farmland (Hollowroot on sculk only) and grow through four stages, twice as fast on wet farmland. Right-click a grown one to harvest it: planted herbs start over, wild ones are picked once. Hollowroot drops a seed 1% of the time. Wild herbs only appear in newly generated chunks; Elderblooms open on the main End island each time the dragon dies (6 per kill); Runeleaf has no wild spot until the Magus towers exist. `[herbs] wild` in features.toml turns wild herbs off.
- Every potion number (seconds, percents, ranges, caps) lives in `config/codex_spellbrew/potions.toml` and is synced to players, so tooltips always show the server's values.
- Details: Calm ends for a mob you hit. Plunder never copies worn or carried gear. Undying and Wyrmblood don't stop /kill or the void. Dominion mobs only attack monsters, whatever you fight and whatever struck them first. Wyrmheart hearts stay after death.

| Potion | Tier | Effect | Recipe (9 slots) | Herb (where it grows) |
| --- | --- | --- | --- | --- |
| Stoneskin | Epic | 3 min: no knockback, 20% less damage | Awkward Potion, 3 Ironroot, 3 iron ingots, obsidian, Essence of Magic | Ironroot: gray, tough-stemmed (stony peaks, mountains) |
| Magnetism | Epic | 5 min: items and XP orbs within 8 blocks pulled to you | Awkward Potion, 3 Ferrobloom, 2 redstone, compass, iron ingot, Essence of Magic | Ferrobloom: rusty red flower (badlands) |
| Calm | Epic | 3 min: hostile mobs ignore you unless you hit them | Awkward Potion, 3 Hushpetal, 2 white wool, lily of the valley, amethyst shard, Essence of Magic | Hushpetal: soft white flower (flower forests) |
| Surefoot | Epic | 3 min: nothing slows you (cobwebs, powder snow, soul sand, honey, Slowness) | Awkward Potion, 3 Frostfern, 2 sugar, rabbit's foot, string, Essence of Magic | Frostfern: blue fern (snowy slopes) |
| Windward | Epic | 3 min: arrows, tridents and other projectiles slide off you | Awkward Potion, 3 Galefern, 2 feathers, breeze rod, phantom membrane, Essence of Magic | Galefern: feathery gray fern (windswept hills) |
| Kinship | Epic | 5 min: up to 5 tamed pets near you heal steadily and deal double damage | Awkward Potion, 3 Hearthclover, 2 golden carrots, bone, name tag, Essence of Magic | Hearthclover: four-leaf clover (meadows) |
| Plunder | Legendary | 5 min: double loot and XP from kills; spawner mobs excluded | Magnetism, 3 Gildweed, 2 gold blocks, emerald, Bottle o' Enchanting, Essence of Magic | Gildweed: gold-flecked reed (swamps) |
| Hunter's Sense | Legendary | 3 min: mobs within 30 blocks glow through walls, only for you | Night Vision, 3 Echomoss, 2 spider eyes, glow ink sac, spectral arrow, Essence of Magic | Echomoss: pulsing moss (lush caves) |
| Prospector | Legendary | 3 min: shows ores within 10 blocks; ShieldWall hook ignores players under it | Night Vision, 3 Glintmoss, diamond, emerald, lapis lazuli, redstone, Essence of Magic | Glintmoss: sparkly yellow moss (dripstone caves) |
| Purity | Legendary | 4 min: immune to every negative effect | Healing, 3 Saltbloom, 2 honey bottles, golden apple, nether quartz, Essence of Magic | Saltbloom: white crystal flower (deserts) |
| Shardcaller | Legendary | 5 min: double chance of Essence and Ascension Shards from kills | Regeneration, 3 Runeleaf, 2 amethyst shards, Essence Shard (any tier), Bottle o' Enchanting, Essence of Magic | Runeleaf: aqua-veined leaf (only around Magus towers) |
| Timeless | Legendary | 5 min: no gear loses durability | Stoneskin, 3 Agemoss, 2 diamonds, netherite scrap, clock, Essence of Magic | Agemoss: gray-green moss (old growth taiga) |
| Undying | S Class | Splash only. 30 s: nothing takes you below half a heart | Stoneskin, Healing, 3 Soulvine, Totem of Undying, gunpowder, echo shard, Essence of Magic | Soulvine: faint glowing vine (Deep Dark only) |
| Renewal | S Class | Clears the cooldown of one random Divine enchant you wear; the potion has its own 30-min cooldown per player | Shardcaller, Swiftness, 3 Dragonbloom, dragon's breath, end crystal, popped chorus fruit, Essence of Magic | Dragonbloom: pale violet flower (End islands) |
| Iron Gut | S Class | 5 min: food never gives bad effects; food fills 25% more | Purity, Regeneration, 3 Sunroot, golden carrot, rotten flesh, pufferfish, Essence of Magic | Sunroot: orange tuber (savannas) |
| Titan | S Class | 1 min: twice your size, double reach, attack damage and health | Stoneskin, Strength, 3 Giantcap, golden apple, iron block, blaze powder, Essence of Magic | Giantcap: huge red mushroom (mushroom fields) |
| Dragonheart | S Class | 2 min: explosions, falls and lava can't hurt you | Fire Resistance, Slow Falling, 3 Emberroot, magma cream, dragon's breath, fire charge, Essence of Magic | Emberroot: smoldering red root (basalt deltas) |
| Wyrmblood | Divine | 30 s: no damage of any kind | Undying, Dragonheart, 3 Elderbloom, nether star, dragon's breath, Divine Shard, Essence of Magic | Elderbloom: gold-white flower (main End island, only after the dragon is beaten) |
| Wyrmheart | Divine | Permanent +3 hearts per drink, max 3 drinks (9 hearts) | Titan, Iron Gut, 3 Hollowroot, enchanted golden apple, nether star, Divine Shard, Essence of Magic | Hollowroot: pale glowing root (ancient cities: at most one per city, 5% chance a city has one; grows only on sculk; 1% seed drop) |
| Dominion | Divine | 1 min: hostile mobs within 20 blocks fight for you; bosses excluded | Calm, Hunter's Sense, 3 Crownthorn, wither skeleton skull, goat horn, Divine Shard, Essence of Magic | Crownthorn: black-gold thorn (bastion remnants) |

## 13. Visuals

Own particle types, models and textures, all built from scratch. No effect library.

- Shared particle set: rune glyph (Runebrand, Hexmark, Anchor Rune, Rune Step, Glyphshot, Verdant Rune; also the flash where something warps you, replacing a separate warp sparkle), essence mote (test), frost shard (Rimefang, test), blood wisp (Bloodwake), nightshade spore (Nightshade), storm arc (Tempest Edge), pulse ring (Concord), potion swirl (Brewblade, Aftertaste, Transmute, Alchemist's Eye, Spellguard, Rune Mirror; test), ghost trail (Wraithstep, Echo Volley), lantern ember (Lanternstep, test).
- Own visuals: Grudgebearer red mark over the last attacker; Guardian's Oath shield glyph over the protected pet; Spellthief purple glint streaming into your gear; Archivist pages fluttering out (test); Deepcall bubble swirl at the bobber; Depthforged dark gray shimmer that thickens deeper down; Second Skin pale outline that flashes when it blocks (test); Featherstep feathers puffing out on landing; Essence Draw light swirling in front of the bow, glowing arrowhead and a chime at full charge (test); Counterglyph glyph ring.
- Gear look by highest enchant, shown everywhere (hand, inventory, worn armor): Common normal glint; Rare blue shimmer; Epic purple shimmer with faint motes; Legendary gold shimmer with sparks; S Class slow crimson pulse with embers; Divine aqua runes circling the item. Client setting to turn the particles down.
- Divine Tomes have a soft ambient glow in the book's own color and five small see-through runes swirling around the book, no starburst (21 Dec 2026).
- Book effects are their own, never the shards' effects: Common candlelight leaking from the pages; Rare ripples of blue light from the cover gem; Epic violet smoke and an eye that blinks; Legendary a sun that swells with light while slow golden sunbeams turn behind the book; S Class molten cracks and a pulsing red aura; Divine a quiet ambient aqua glow with five small see-through aqua runes (60% opacity) swirling around the book in different directions, passing in front and behind.
- Shards use the rarity effects dimmed: Ascension and Divine 60%, Essence 30%. Essence of Magic has a faint aqua glow.
- Books keep their full look everywhere: inventory, hotbar, on the ground, in chiseled bookshelves (own rendering) and in item frames.

## 14. Guide and Grimoire

- Guide book: given free on a player's first join; a lost copy can be crafted from a book and Essence of Magic. A how-to manual only: the Arcane Table, the Arcane Anvil, the Arcane Cauldron, shards and Essence of Magic, applying and ascending books, warp pads, material lecterns, how to make a Magus, and a page showing each rarity's look. No enchant, potion or herb lists: those are discovery only.
- Player side only (24 Dec 2026): it says what exists and what to do with it. Never where or how things generate, and nothing about settings.
- Built 23 Dec 2026: thirteen chapters (Getting Started, Shards, Essence of Magic, Enchant Books, Arcane Table, Arcane Anvil, Arcane Cauldron, The Grimoire, Attunement, Making a Magus, Warp Pads, Lecterns, Rarities) in a teal and brass book. Pictures show the item's tooltip on hover. It lies on lecterns too. features.toml [guide_book] give_on_join; players who joined before the update get theirs the next time they join.
- How to make a Magus (guide book only, never the Grimoire): put the Arcane Anvil beside the Arcane Table and the Arcane Cauldron in front of it. A villager without a job takes up the work as a Magus. All three blocks are needed, and breaking one takes the job away. Don't describe the layout as an "L".
- Grimoire: sold by the Magus at Apprentice level. When a player discovers an enchant or brews a new potion, a page fills in with how it works and its recipe. Discoveries are stored on the player, so a new copy shows all their pages.
- Attunement (22 Dec 2026): each Arcane Table, Anvil and Cauldron is attuned to the player who placed it, and only that player can break it. A tower's are attuned to its Magus, so no player can. Anyone else is thrown back in a burst of runes and reads "The magic in the <block> repels you. You are not attuned to it." Its runes are dark when it is placed and light up at the flash that ends the binding. Placing one plays a 3.6-second binding: a rune circle wakes around the block, three strands of light are drawn from the player's chest into it, the runes circle and sink in, light closes over its edges, and a flash sends one ring out and closes another around the player's feet (aqua for the Table, violet for the Anvil, gold for the Cauldron). Everyone can still use them. Withers, the dragon and Create's machines can't take them either. Staff can remove one in creative mode (spellbrew.unattune, OP by default). Switch in features.toml ([attunement]).
- Potion Recipes (24 Dec 2026): papers that write one potion's page into the Grimoire the player carries. From mobs (1%) and loot chests (10%), weighted by tier (Epic 60, Legendary 28, S Class 10, Divine 2). By default only recipes the finder doesn't know and isn't carrying. papers.toml.
- Missing Pages (24 Dec 2026): seven torn pages about Aurelios, the Celestial Stars, the Star Seeker and how to call him. From mobs (0.5%) and loot chests (6%), papers.toml. Use one with the Grimoire on you to put it back. They have their own bookmark, and show only runes until all seven are back; then each decodes itself, word by word, the first time it is opened. The tooltips and the guide never say what they are about.
- The Arcane Table, Anvil and Cauldron are never sold, only crafted, and the Grimoire is the only place their recipes are shown (22 Dec 2026). They are its first three entries, filled in from the start. The Grimoire is expensive, to match the power of the enchants and potions behind it. Price: 64 emeralds and 1 Essence of Magic (configurable).
- The first Grimoire always comes from a tower's Magus, since the job site needs the blocks.
- The three can't be crafted until the player has opened a Grimoire once, and their recipes are hidden from JEI and the recipe book.
- A page fills in when an enchant's book is first held, or a potion first brewed in the Arcane Cauldron. Until then its entry is a dashed line.
- The first time a new page is looked at, it writes itself in front of the player with its own sound, and the recipe items appear one by one. Pages not looked at yet glow in the list and on their bookmark, and the Grimoire opens on one of them.
- Hovering an item in a recipe shows its full tooltip.
- A Grimoire can lie on a lectern with its own cover. Everyone reads their own discoveries in it, but only players who have already read a Grimoire of their own; magus.toml [grimoire] lectern_teaches lifts that. Sneak and right-click with empty hands to take it back.

## 15. Material lecterns

- Spellbrew makes a lectern for every craftable building block (vanilla and modded), using the vanilla lectern pattern in that material.
- Player-only: never a villager job block. The vanilla lectern stays untouched and stays the Librarian's.
- Material lecterns hold enchanted books in full glory: a placed book opens and its runes drift up out of the pages, any tier. Spellbrew books go only on material lecterns.
- Built 23 Dec 2026: four slabs and a bookshelf, any slab that isn't wood (wooden slabs make the game's own lectern). One lectern block that takes on its material, so modded slabs work without extra files. Every rarity has its own open book and rune color, and rarer books send up more runes. Right-click lays a book down, an empty hand takes it back. Vanilla enchanted books, the Grimoire and the guide fit too.

## 16. Standard rules

- features.toml switch for every feature, overlap guard, all permission nodes registered at startup.
- Overlap guard (24 Dec 2026): `[overlap_guard] mods` lists "section.switch=modid" pairs; a switch in features.toml turns itself off while that mod is installed, unless it is in `force_on`. By default the "Too Expensive!" switch, for Apothic Enchanting, Easy Anvils and Tax Free Levels.
- Switches added 24 Dec 2026: custom_potions, warp_pads, lecterns (and vanilla_books on them). Pads and lecterns that already stand keep working. Without custom potions the Grimoire has no Potions bookmark, no Potion Recipes drop and Aurelios doesn't offer potion wishes.
- Advancements (24 Dec 2026): twelve under one tab, from the first Essence Shard to every potion recipe, a Divine Tome on gear and all Missing Pages. The two about the Celestial Stars and Aurelios are hidden until reached.
- Soulkeeper sets the player's XP after every other mod has had its turn, so a mod that keeps part of it on death can't add to it.
- `/spellbrew reload` reloads everything except features.toml switches.
- Works stand-alone; all hooks optional.
- Hexerei (GPLv3) is inspiration only. No code or assets copied.
