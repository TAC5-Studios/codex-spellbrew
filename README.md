# Codex: Spellbrew

![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-62B47A?style=for-the-badge) ![NeoForge](https://img.shields.io/badge/NeoForge-21.1.x-E68A2E?style=for-the-badge) ![Environment](https://img.shields.io/badge/Environment-Client%20%26%20Server-5865F2?style=for-the-badge) ![Type](https://img.shields.io/badge/Type-Enchanting%20%26%20Alchemy-8A2BE2?style=for-the-badge) [![Source](https://img.shields.io/badge/Source-GitHub-181717?style=for-the-badge&logo=github)](https://github.com/TAC5-Studios/codex-spellbrew)

An enchanting and alchemy mod for NeoForge 1.21.1. It adds tiered enchant books, shards to improve them, potions brewed from nine ingredients, a villager who trades in all of it, and a dragon who grants wishes. Install it on both the server and the client.

Players get a guide book the first time they join. It covers how everything works, so this page is mostly for server owners.

## Tiers

Common, Rare, Epic, Legendary, S Class and Divine. How many Spellbrew enchants one item can hold depends on the tier: 1 Divine, 2 S Class, 3 Legendary, 4 Epic, and any number of Rare and Common. The limits are in `books.toml`.

## Shards

- **Essence Shard:** raises the chance that a book goes onto gear. It has to match the book's rarity. It can also be turned into Essence of Magic in a stonecutter or an anvil.
- **Ascension Shard:** raises a book's rarity, then its level, up to the limit of the enchant.
- **Divine Shard:** what a Master Magus takes for Divine Tomes.

Shards drop from mobs and turn up in loot chests. Bosses and minibosses roll better tiers.

## Arcane blocks

| Block | What it does |
| --- | --- |
| Arcane Table | Puts shards into enchant books |
| Arcane Anvil | Puts enchant books onto gear, for one Essence of Magic and no levels |
| Arcane Cauldron | Brews the custom potions from nine ingredients in any order |

Every enchant book shows its chance to go on, its chance to ascend and how many tries are left. A failed try never harms the gear.

Their recipes are only shown in the Grimoire, and can't be crafted before the player has opened one. A placed block is attuned to its owner: anyone can use it, only the owner can break it.

## Enchants

Modded gear is supported. What an enchant fits is decided by item tags (`codex_spellbrew:fits/...`).

| Enchant | Rarity | Levels | Fits | What it does |
| --- | --- | --- | --- | --- |
| Grudgebearer | Common to Epic | 1-3 | Sword, axe | More damage to the last mob that hurt you |
| Guardian's Oath | Common to Epic | 1-3 | Sword | Double damage to mobs attacking your pets or villagers |
| Lanternstep | Common to Rare | 1-3 | Boots | Hostile mobs can't spawn where you walked |
| Nightshade | Common to S Class | 1-5 | Bladed weapons (swords, daggers, knives) | Poison that also stops the target from healing |
| Shardseeker | Common to Rare | 1-3 | Melee weapons | Chance for Essence Shards from kills to be one tier higher |
| Verdant Rune | Common to Epic | 1-3 | Hoe | Chance for crops to drop a herb you have found before |
| Aftertaste | Rare to Legendary | 1-3 | Leggings | A potion's effect comes back once, for part of its time |
| Anchor Rune | Rare to Epic | 1-3 | Sword, mace | Holds the target inside a 6-block ring |
| Archivist | Rare | 1-3 | Axe | Chance for bookshelves to drop an enchant book |
| Attunement | Rare to Epic | 1-3 | Any | The item's other Spellbrew enchants trigger more often |
| Bloodwake | Rare to Legendary | 1-3 | Melee weapons | Heals you for part of the damage dealt. Healing past full health becomes absorption |
| Depthforged | Rare to Epic | 1-3 | All armor | More armor toughness the deeper you are |
| Essence Tap | Rare to Legendary | 1-3 | Pickaxe | Chance for ores to drop Essence of Magic |
| Glyphshot | Rare to Legendary | 1-3 | Bow, crossbow | The arrow plants a ward hostile mobs can't enter |
| Hexmark | Rare to Legendary | 1-3 | Bow | Marked targets take more damage from everyone |
| Rune Mirror | Rare to Legendary | 1-3 | Chestplate | Chance to throw an attack back at the attacker |
| Runebrand | Rare to Legendary | 1-3 | Sword, axe | Hits brand a rune on the target, the third one sets them all off |
| Second Skin | Rare to Legendary | 1-3 | All four armor pieces, shield | Fully blocks one hit every 30 to 20 seconds |
| Wardbreaker | Rare to Legendary | 1-3 | Axe | Hits ignore part of the target's armor |
| Brewblade | Epic to S Class | 1-3 | Sword | Every 20 to 10 kills brews a potion you have brewed before |
| Counterglyph | Epic to S Class | 1-3 | Shield | Blocking stores glyphs, ten of them add damage to your next attack |
| Deepcall | Epic to Legendary | 1-3 | Fishing rod | Chance to fish up shards, nautilus shells and rare herbs |
| Echo Volley | Epic to S Class | 1-3 | Bow | Arrows stuck in blocks fly out at the target again |
| Quakeheart | Epic to S Class | 1-3 | Mace | Smash attacks stun mobs around you |
| Rimefang | Epic to S Class | 1-3 | Melee and ranged weapons | Chance to freeze the target in ice |
| Rune Step | Epic to Legendary | 1-3 | Boots | Double-tap sneak to blink forward |
| Runefuse | Epic to Legendary | 1-2 | Crossbow | Bolts stick, then burst |
| Runemend | Epic | 1-3 | Any | Repairs the item over time |
| Tempest Edge | Epic to S Class | 1-3 | Sword and mace | Chance to call lightning on the target |
| Transmute | Epic to S Class | 1-3 | Helmet | Chance to turn a bad effect into its good opposite |
| Alchemist's Eye | Legendary to S Class | 1-3 | Helmet | Chance of a bonus potion at the Arcane Cauldron |
| Concord | Legendary to S Class | 1-3 | Chestplate | Players within 8 blocks share part of your healing |
| Essence Draw | Legendary | 1 | Bow | Hold a full draw for 3 seconds to fire a bolt that goes through every mob in its path |
| Essence Surge | Legendary | 1-3 | Sword | Spends 1 Essence of Magic to raise the sword's other Spellbrew enchants one level for a few seconds |
| Spellguard | Legendary to S Class | 1-3 | Chestplate | Chance to stop projectiles dead |
| Spellthief | Legendary to S Class | 1-3 | Sword | Killing a mob in enchanted gear lends you one of its enchants |
| Wraithstep | Legendary | 1-3 | Boots | Below 4 hearts, mobs lose track of you for a few seconds |
| Featherstep | S Class | 1 | Boots | No fall damage from up to 30 blocks, half from higher |
| Wayshot | S Class | 1 | Bow | Roots whatever it hits for 3 seconds |

These can't share an item: Runemend and Mending, Rimefang and Fire Aspect, Rune Step and Wraithstep, Spellguard and Rune Mirror, Essence Draw and Wayshot.

## Divine Tomes

Ten enchants named after dragons. They always go on, have one level and a 15-minute cooldown, and an item can hold only one. The ones on armor are used with a key (Z by default). With several worn, hold the key to pick one.

| Divine enchant | Fits | What it does |
| --- | --- | --- |
| Ouroboros | Any weapon or tool | Doubles durability. Instead of breaking, the item is reborn a little stronger, up to 5 times |
| Bahamut | Sword, mace | A charged fireball with the blast of 27 TNT |
| Leviathan | Trident | A tidal wave where the trident lands |
| Tiamat | Chestplate | Five heads strike the five nearest enemies |
| Fafnir | Leggings | 90% less damage from the front and sides for 10 seconds |
| Quetzalcoatl | Boots | A cyclone that lifts and drops everything around you |
| Níðhöggr | Axe | Mobs you kill rise and fight for you |
| Jörmungandr | Shield | A serpent ring that keeps hostile mobs and projectiles out |
| Apophis | Helmet | Hostile mobs around you attack each other |
| Vritra | Bow | Destroys a regular mob in one hit, or sends out a shockwave |

A Master Magus sells them, and there's a small chance to find one in ancient city, stronghold, nether fortress and end city chests.

## Potions and herbs

Twenty potions, Epic to Divine: Stoneskin, Magnetism, Calm, Surefoot, Windward, Kinship, Plunder, Hunter's Sense, Prospector, Purity, Shardcaller, Timeless, Undying, Renewal, Iron Gut, Titan, Dragonheart, Wyrmblood, Wyrmheart and Dominion. None of them repeats a vanilla effect.

Each potion needs its own herb. Every herb grows wild in its own biome or structure, and can drop seeds to farm.

Players find the recipes themselves, by brewing or with Potion Recipes from mobs and loot chests.

## Grimoire

Bought from the Magus. It fills itself in with every enchant and potion the player finds. What a player knows is stored on the player, so a lost Grimoire can be replaced without losing anything.

Seven of its pages are missing. They drop from mobs and loot chests, and can only be read once all seven are back in the book.

## The Magus

A villager without a job becomes a Magus at an Arcane Table with the Arcane Anvil beside it and the Arcane Cauldron in front of it. He sells enchant books, shards, the Grimoire and, as a Master, Divine Tomes. He restocks more often for players he likes.

He takes emeralds, or any item set in `magus.toml`. With `server_currency = true` in `features.toml` he takes the server's own currency from the player's balance. That needs Elements: Vault and an economy.

## Magus towers

Generated towers with a Magus, his three blocks, loot and a greenhouse, in five styles: plains, desert, savanna, taiga and snowy.

- `random_placement` (on): towers stand on their own in the biomes that suit their style. The biomes are in the tags `codex_spellbrew:magus_tower/<style>`.
- `near_villages` (off): towers stand close to villages, in the village's style. For servers with villages of their own design.
- `existing_land` (on): land that was generated before the mod was added gets towers too, as players come near. Never on claimed land or where anything has been built. Blocks that count as untouched land are in the block tag `codex_spellbrew:wild_land`.

`/locate structure codex_spellbrew:magus_tower` finds the nearest one. In land that was generated before the mod was added, it may have to place that tower first, which can lag the server for a few seconds.

## Warp Pads and lecterns

- **Warp Pad:** stand on one to pick another of the same player's pads within 32 blocks. Made from any block with a slab or pressure plate, except wood. Pads can be named.
- **Lecterns:** made from any slab that isn't wood. They show enchant books open, and also hold the Grimoire, the guide and vanilla enchanted books. Villagers don't use them.

## Celestial Stars

Seven stars are hidden in the Overworld, inside the world border (vanilla or ChunkyBorder). There are never more than seven on a server. The Star Seeker points to the nearest one. What they are for is written on the Grimoire's Missing Pages.

A star nobody has carried for 7 days hides again. Everything about the stars and the 50 wishes is in `wishes.toml`.

## Commands

| Command | Permission | Default |
| --- | --- | --- |
| `/spellbrew book <players> <enchant> [tier] [level]` | `spellbrew.give` | OP 2 |
| `/spellbrew tower <style> [seed]` | `spellbrew.tower` | OP 3 |
| `/spellbrew stars` / `stars scatter` / `stars gather` | `spellbrew.stars` | OP 3 |
| `/spellbrew wish [wish]` / `wish clear` | `spellbrew.stars` | OP 3 |
| `/spellbrew reload` | `spellbrew.reload` | OP 3 |

`spellbrew.unattune` (OP 2) lets staff break attuned blocks in creative mode.

## Config

`config/codex_spellbrew/`

- `features.toml`: the on/off switches and the overlap guard. Needs a restart.
- `shards.toml`: shard drops, tier weights and Essence of Magic amounts
- `books.toml`: chances, tries, enchant limits per item and the Arcane Table and Anvil
- `enchants.toml`: every number of every enchant, with a switch for each
- `potions.toml`: every number of the potions and the Arcane Cauldron
- `papers.toml`: Potion Recipe and Missing Page drops
- `magus.toml`: trades, prices, currency and restocking
- `tower.toml`: towers and Warp Pad range
- `wishes.toml`: Celestial Stars, the Star Seeker and wishes
- `wish_names.toml`: words for the names of wished-for gear
- `client.toml` (each player's own): strength of effects, screen shake and flashes

`/spellbrew reload` rereads everything on the server except `features.toml`. New settings are added to existing files by themselves.

Recipes, loot tables, tags and advancements are datapack files under the `codex_spellbrew` namespace.

## Overlap guard

When another installed mod already does the same job, that switch in `features.toml` turns itself off. The list is `overlap_guard.mods`, written as `"section.switch=modid"`. By default it covers the removed "Too Expensive!" limit, for Apothic Enchanting, Easy Anvils and Tax Free Levels. Add a switch to `overlap_guard.force_on` to keep it on anyway.

## Hooks

All optional:

- Elements: Claims, FTB Chunks and Open Parties and Claims, to keep towers and herbs out of claimed land that was generated before the mod was added
- Elements: Vault, for the Magus's prices and the Server coffers wish
- Codex: Title Scrolls, for a title from Aurelios
- ChunkyBorder, for where the stars hide

## Building

`gradlew build` (Java 21). The jar lands in `build/libs/`.

## License

Free to use in any modpack. Credit Telmarine. No resale. See LICENSE.
