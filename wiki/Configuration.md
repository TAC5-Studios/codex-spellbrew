# Configuration

Server files are in `config/codex_spellbrew/`. Each player's own settings are in `config/codex_spellbrew/client.toml` on their PC.

| File | What it holds |
| --- | --- |
| [`features.toml`](#featurestoml) | On/off switches and the overlap guard |
| [`shards.toml`](#shardstoml) | Shard drops, rarity weights and Essence of Magic amounts |
| [`books.toml`](#bookstoml) | Chances, tries, limits per item, the Arcane Table and the Arcane Anvil |
| [`enchants.toml`](#enchantstoml) | Every number of every enchant, with a switch for each |
| [`potions.toml`](#potionstoml) | Every number of the potions, and the Arcane Cauldron |
| [`papers.toml`](#paperstoml) | Potion Recipe and Missing Page drops |
| [`magus.toml`](#magustoml) | Trades, prices, currency and restocking |
| [`tower.toml`](#towertoml) | Magus towers and Warp Pad range |
| [`wishes.toml`](#wishestoml-spoilers) | Celestial Stars, the Star Seeker and wishes |
| `wish_names.toml` | Words for the names of wished-for gear |
| [`client.toml`](#clienttoml) | Each player's effect strength, screen shake and flashes |

`/spellbrew reload` reads every server file again except `features.toml`, which needs a restart. New settings are added to existing files by themselves.

## features.toml

| Section | Key | Default | What it does |
| --- | --- | --- | --- |
| `[shards]` | `mob_drops` | true | Shards drop from mobs |
| | `chest_loot` | true | Shards turn up in loot chests |
| `[essence_of_magic]` | `stonecutter` | true | Essence of Magic from the stonecutter |
| | `anvil` | true | Essence of Magic from the anvil |
| `[arcane_anvil]` | `enabled` | true | The Arcane Anvil and its recipe |
| `[arcane_table]` | `enabled` | true | The Arcane Table and its recipe |
| `[arcane_cauldron]` | `enabled` | true | The Arcane Cauldron and its recipe |
| `[custom_potions]` | `enabled` | true | The twenty [potions](Potions-and-Herbs). When off, no Potion Recipes drop either |
| `[warp_pads]` | `enabled` | true | Crafting Warp Pads. Pads that already stand keep working |
| `[lecterns]` | `enabled` | true | Crafting lecterns from other slabs. Those that already stand stay |
| | `vanilla_books` | true | Those lecterns take vanilla enchanted books too |
| `[attunement]` | `enabled` | true | Only the owner can break an [Arcane block](Arcane-Blocks#attunement) |
| `[magus]` | `server_currency` | false | The [Magus](The-Magus#changing-the-currency) takes the server's own currency |
| `[guide_book]` | `give_on_join` | true | Players get the guide the first time they join |
| `[herbs]` | `wild` | true | Herbs grow wild |
| | `existing_land` | true | Herbs are sown once in land generated before the mod was added |
| `[anvil]` | `no_cost_cap` | true | Removes the vanilla anvil's "Too Expensive!" limit |
| `[overlap_guard]` | `mods` | 3 pairs | See [Overlap guard](Hooks#overlap-guard) |
| | `force_on` | empty | Switches to keep on anyway |

## shards.toml

<details>
<summary>Default file</summary>

```toml
# Codex: Spellbrew shard settings. Reload with /spellbrew reload.

[mobs]
# Each kill first rolls whether it gets a shard roll at all. The chance is picked
# fresh inside this range (whole percent) on every kill.
roll_chance = [10, 30]
# When a kill gets its roll, this is the chance a shard drops.
drop_chance = 40
# Only kills made by a player count.
player_kills_only = true
# Kills made by fake players (machines that act as a player) count too.
fake_player_kills = true
# Mobs that use the miniboss weights. Bosses are found through the c:bosses entity tag.
minibosses = ["minecraft:warden", "minecraft:elder_guardian", "minecraft:ravager", "minecraft:evoker", "minecraft:piglin_brute"]

[chests]
# Chance a loot chest holds a shard. Chests use the normal tier weights.
drop_chance = 40

[divine]
# Share of shard drops (whole percent) that become a Divine Shard instead.
share = 1

# Tier weights: the share of drops for each tier. A dropped shard is a random
# Essence or Ascension Shard of that tier; Common is always an Essence Shard.
[weights.normal]
common = 60
rare = 25
epic = 10
legendary = 4
s_class = 1

[weights.miniboss]
common = 25
rare = 30
epic = 25
legendary = 13
s_class = 7

[weights.boss]
common = 10
rare = 25
epic = 30
legendary = 20
s_class = 15

# Success chance a shard adds to a book, [min, max]. Each shard rolls its own value in
# steps of 5 when it drops. Essence Shards raise the application chance, Ascension
# Shards the ascension chance.
[success]
essence = [5, 100]
ascension = [5, 100]

# Essence of Magic made from one Essence Shard, [min, max] by shard tier.
[essence_of_magic]
common = [1, 2]
rare = [2, 3]
epic = [3, 4]
legendary = [4, 5]
s_class = [5, 6]
```

</details>

## books.toml

<details>
<summary>Default file</summary>

```toml
# Codex: Spellbrew enchant book settings. Reload with /spellbrew reload.

[chances]
# The chances a new book rolls, [min, max] in percent, in steps of 5.
application = [5, 100]
ascension = [5, 100]

[attempts]
# How many tries a new book gets. It is destroyed when the last one fails.
count = 3

[limits]
# How many Spellbrew enchants of each tier one item can hold. 0 means no limit.
common = 0
rare = 0
epic = 4
legendary = 3
s_class = 2
divine = 1

[divine_tomes]
# Chance of a Divine Tome in one of these chests, in percent.
chest_chance = 1
chests = [
    "minecraft:chests/ancient_city", "minecraft:chests/nether_bridge", "minecraft:chests/end_city_treasure",
    "minecraft:chests/stronghold_corridor", "minecraft:chests/stronghold_crossing", "minecraft:chests/stronghold_library"
]

[arcane_anvil]
# How long the ritual takes before the result falls, in ticks (20 = 1 second). 0 applies at once.
ritual_ticks = 50
# How loud the anvil is, in percent.
volume = 100

[arcane_table]
# How long a shard takes to dissolve into the book, in ticks. 0 works at once.
channel_ticks = 36
# How loud the table is, in percent.
volume = 100
```

</details>

## enchants.toml

Lists hold one value per level, starting at level 1. `enabled = false` turns an enchant off. See [Enchants](Enchants) and [Divine Tomes](Divine-Tomes) for what each one does.

<details>
<summary>Default file</summary>

```toml
# Codex: Spellbrew enchant numbers. Reload with /spellbrew reload.
# Lists hold one value per level, starting at level 1.

[nightshade]
enabled = true
# How long the poison lasts, in seconds. Poisoned targets can't heal.
seconds = [2, 3, 4, 5, 6]
# 1 = Poison I, 2 = Poison II.
strength = [1, 1, 1, 2, 2]

[bloodwake]
enabled = true
# Percent of the damage dealt that comes back as health.
heal = [5, 10, 15]
# Healing past full health turns into absorption: at most this many hearts, gone after this many seconds.
absorption_hearts = 4
fade_seconds = 5

[second_skin]
enabled = true
# Blocks one hit every this many seconds. Only the best piece counts.
seconds = [30, 25, 20]

[rimefang]
enabled = true
# Percent chance per hit, and how long the target stays frozen.
chance = [10, 15, 20]
seconds = [2, 3, 4]
# Percent slower while frozen. 100 for move_slow holds the target in place.
move_slow = 100
attack_slow = 30

[tempest_edge]
enabled = true
# Percent chance per hit to call lightning, the hearts it deals, and the seconds until it can strike again.
chance = [8, 12, 16]
hearts = 5
cooldown = 10

[featherstep]
enabled = true
# No fall damage up to this many blocks. Higher falls deal this many percent less.
blocks = 30
reduction = 50

# Weapons

[runebrand]
enabled = true
# This many brands inside this many seconds go off together, for this many hearts.
brands = 3
seconds = 4
hearts = [2, 2.5, 3]
# How hard the blast throws the target, as a level of the vanilla Knockback enchant. 0 turns it off.
knockback = 3

[brewblade]
enabled = true
# A potion every this many kills. Divine potions are left out unless this is true.
kills = [20, 15, 10]
divine_potions = false

[spellthief]
enabled = true
# How long a borrowed enchant stays, in seconds.
seconds = [60, 90, 120]

[grudgebearer]
enabled = true
# Percent more damage to the last mob that hurt you.
damage = [10, 15, 20]

[hexmark]
enabled = true
# Percent more damage the marked target takes from everyone.
damage = [5, 10, 15]
seconds = 5
cooldown = 10

[anchor_rune]
enabled = true
seconds = 10
blocks = 6
hearts = [1, 2, 3]

[guardians_oath]
enabled = true
# Percent more damage to mobs attacking your pets or villagers. 100 = double.
damage = [100, 100, 100]

[essence_surge]
enabled = true
# The sword's other Spellbrew enchants act one level higher for this many seconds, never past Legendary.
seconds = [5, 8, 10]
cooldown = 60

[shardseeker]
enabled = true
chance = [10, 15, 20]

[wardbreaker]
enabled = true
# Percent of the target's armor a hit ignores.
armor = [5, 10, 15]

[counterglyph]
enabled = true
# Blocks needed, and the extra hearts of the attack after them.
blocks = 10
hearts = [3, 4, 5]

[quakeheart]
enabled = true
blocks = 4
seconds = [1, 1.5, 2]
cooldown = 60

# Bows and crossbows

[glyphshot]
enabled = true
blocks = 3
seconds = [3, 4, 5]
cooldown = 15

[echo_volley]
enabled = true
arrows = [3, 5, 8]
blocks = 16
cooldown = 20

[runefuse]
enabled = true
# Seconds until the bolt bursts, its hearts, and the percent more against armor.
fuse = 2
hearts = [3, 4]
armored = 25

[wayshot]
enabled = true
seconds = 3
cooldown = 10

[essence_draw]
enabled = true
# Seconds to hold a full draw, and the percent more damage.
hold = 3
damage = 25
cooldown = 10

# Armor

[alchemists_eye]
enabled = true
chance = [10, 15, 20]

[transmute]
enabled = true
chance = [20, 35, 50]

[rune_mirror]
enabled = true
chance = [5, 10, 15]

[concord]
enabled = true
# Percent of your healing that players within this many blocks get too.
heal = [10, 20, 30]
blocks = 8

[spellguard]
enabled = true
chance = [10, 20, 30]

[aftertaste]
enabled = true
# Percent of the potion's time it comes back for.
duration = [25, 35, 50]

[rune_step]
enabled = true
blocks = [5, 8, 10]
cooldown = 20

[wraithstep]
enabled = true
# Starts below this many hearts.
hearts = 4
seconds = [2, 3, 4]
cooldown = 60

[lanternstep]
enabled = true
minutes = [1, 2, 3]

[depthforged]
enabled = true
# One point of armor toughness for every this many blocks below Y 0, up to a cap. Only the best piece counts.
blocks = 16
cap = [2, 3, 4]

# Tools

[essence_tap]
enabled = true
chance = [2, 4, 6]

[verdant_rune]
enabled = true
# The herbs of Divine potions are left out unless this is true.
chance = [3, 6, 9]
divine_herbs = false

[archivist]
enabled = true
chance = [5, 10, 15]
# Weights of what drops.
vanilla = 30
common = 20
rare = 20
epic = 15
legendary = 10
s_class = 5
# Success chance of Epic books and better from a bookshelf.
success = 5

[deepcall]
enabled = true
chance = [5, 10, 15]
# Weights of what comes up.
essence_shard = 50
nautilus_shell = 30
herb = 20

[runemend]
enabled = true
# Seconds per point of durability.
seconds = [30, 20, 10]

[attunement]
enabled = true
# Percentage points added to the chance of the item's other Spellbrew enchants.
chance = [5, 10, 15]

# Divine enchants

[divine]
# Every Divine enchant, in minutes.
cooldown = 15
# Leviathan and Vritra only answer when you sneak while throwing or shooting.
sneak_to_call = true
# While one is at work, no other can be called. Ouroboros works by itself and doesn't count.
one_at_a_time = true

[ouroboros]
enabled = true
# Times the usual durability, set when the book is applied.
durability = 2
# Percent more damage and mining speed for each rebirth, and how many of them count.
rebirth = 5
most_rebirths = 5

[bahamut]
enabled = true
# Seconds to hold right-click.
charge = 2
# The blast is this many TNT along each side of a cube: 3 = 27 TNT at once.
tnt = 3
break_blocks = true

[leviathan]
enabled = true
blocks = 12
slow_seconds = 5
# Seconds of drowning (1 heart each) within a quarter, half, three quarters and all of the range.
drowning = [15, 10, 5, 3]

[tiamat]
enabled = true
blocks = 16
hearts = 8
# No boost pushes a head past this.
most_hearts = 10
burn = 5
frost = 8
poison_hearts = 3
stun = 2
acid_armor = 25
acid_seconds = 10

[fafnir]
enabled = true
seconds = 10
# Percent less damage from everywhere but behind.
protection = 90

[quetzalcoatl]
enabled = true
seconds = 10
blocks = 10
height = 20

[nidhoggr]
enabled = true
seconds = 30
ally_minutes = 5
allies = 5

[jormungandr]
enabled = true
seconds = 20
# Blocks across.
size = 9
venom = 4

[apophis]
enabled = true
seconds = 20
blocks = 15

[vritra]
enabled = true
# Hearts against bosses and players; anything else is erased by a direct hit.
boss_hearts = 15
ground_hearts = 8
blocks = 12
slow_seconds = 30
```

</details>

## potions.toml

<details>
<summary>Default file</summary>

```toml
# Codex: Spellbrew potion settings. Reload with /spellbrew reload.

[arcane_cauldron]
# How long a brew takes, in ticks (20 = 1 second). 0 finishes at once.
brew_ticks = 60
# How loud the cauldron is, in percent.
volume = 100

# Percentages below are whole numbers, ranges are in blocks.

[stoneskin]
seconds = 180
less_damage = 20

[magnetism]
seconds = 300
range = 8

[calm]
seconds = 180

[surefoot]
seconds = 180

[windward]
seconds = 180

[kinship]
seconds = 300
pets = 5
range = 16
# Half a heart every this many seconds.
heal_every = 2
more_damage = 100

[plunder]
seconds = 300
# 2 = double loot and experience.
multiplier = 2

[hunters_sense]
seconds = 180
range = 30

[prospector]
seconds = 180
range = 10

[purity]
seconds = 240

[shardcaller]
seconds = 300
multiplier = 2

[timeless]
seconds = 300

[undying]
seconds = 30

[renewal]
# Per player, before another one can be drunk.
cooldown_minutes = 30

[iron_gut]
seconds = 300
more_food = 25

[titan]
seconds = 60
more_size = 100
more_reach = 100
more_attack = 100
more_health = 100

[dragonheart]
seconds = 120

[wyrmblood]
seconds = 30

[wyrmheart]
hearts = 3
max_drinks = 3

[dominion]
seconds = 60
range = 20
```

</details>

## papers.toml

Chances are in percent and can have decimals. 0 turns that source off.

| Section | Key | Default | What it does |
| --- | --- | --- | --- |
| `[potion_recipes]` | `mob_chance` | 1.0 | Chance that a killed mob drops one |
| | `chest_chance` | 10.0 | Chance that a loot chest holds one |
| | `only_new` | true | Only recipes the player doesn't know and isn't carrying |
| `[potion_recipes.weights]` | `epic` | 60 | How often each rarity comes up |
| | `legendary` | 28 | |
| | `s_class` | 10 | |
| | `divine` | 2 | |
| `[missing_pages]` | `mob_chance` | 0.5 | Chance that a killed mob drops one |
| | `chest_chance` | 6.0 | Chance that a loot chest holds one |
| | `only_new` | true | Only pages the player hasn't returned and isn't carrying |

`player_kills_only` and `fake_player_kills` in `shards.toml` count here too.

## magus.toml

<details>
<summary>Default file</summary>

```toml
# Codex: Spellbrew Magus settings. Reload with /spellbrew reload.
# A Magus keeps the prices he had when he learned a trade; new trades use these.

[currency]
# The item he takes for everything but Divine Tomes.
item = "minecraft:emerald"
# With server_currency switched on in features.toml, every 1 in the prices below costs this much of the server's currency.
worth = 10

[restock]
# A Magus restocks more often the better somebody has treated him: trade with him, or cure him as a zombie.
by_reputation = true
# How often a day at most. Other villagers restock twice.
most_per_day = 6
# The reputation it takes for that. Trading alone gets up to 25, a cure to 125.
full_reputation = 100

[grimoire]
# Sold by an Apprentice: this much of the currency (one stack at most) and this many Essence of Magic.
price = 64
essence_of_magic = 1
stock = 1
# The Arcane Table, Anvil and Cauldron can only be crafted by a player who has opened a Grimoire.
lock_crafting = true
# Off: a Grimoire on a lectern only opens for players who have already read one of their own.
lectern_teaches = false

[books]
# Price of a random enchant book with a 50% apply chance, by tier. Better chances cost more, worse ones less.
# Up to two stacks; 0 leaves the trade out.
common = 8
rare = 20
epic = 36
legendary = 60
s_class = 96
# How many he sells before he has to restock.
stock = 3

[essence_shards]
# The same, by how much the shard adds.
common = 4
rare = 8
epic = 14
legendary = 24
s_class = 40
stock = 8

[divine_tomes]
# A Master sells one random Divine Tome, for this many Divine Shards. 0 means he never has that one.
ouroboros = 6
bahamut = 8
leviathan = 6
tiamat = 8
fafnir = 5
quetzalcoatl = 6
nidhoggr = 6
jormungandr = 5
apophis = 6
vritra = 7
stock = 1
```

</details>

## tower.toml

Explained on [Magus Towers](Magus-Towers#settings).

<details>
<summary>Default file</summary>

```toml
# Codex: Spellbrew towers and warp pads. Reload with /spellbrew reload.

[tower]
# Magus towers in the world.
enabled = true
# Towers stand on their own, anywhere in the biomes that suit them, away from villages.
# Each kind has its biomes in the tags codex_spellbrew:magus_tower/plains, desert, savanna, taiga and snowy.
random_placement = true
# Chunks between two such towers on average, and at least.
spacing = 40
separation = 16
# Towers stand close to villages, in the village's own style. For servers with villages of their own design.
near_villages = false
# Also raise them in land that was generated before this mod was added, as players come near.
# Never on claimed land (Elements: Claims, FTB Chunks, Open Parties and Claims) or where anything has been built.
existing_land = true
# With near_villages: one tower for this many villages, rolled anew for each village between the two numbers.
villages_per_tower = [1, 3]
# With near_villages: how far from the middle of the village, in blocks. At most 88.
distance = [70, 88]
# Most Runeleaf growing wild around a tower.
runeleaf = 9

[warp_pads]
# How far a warp pad reaches, in blocks.
range = 32
```

</details>

## wishes.toml (spoilers)

This file gives away what the Celestial Stars do.

<details>
<summary>Show the default file</summary>

```toml
# Codex: Spellbrew Celestial Stars. Reload with /spellbrew reload.

[stars]
# Seven stars lie hidden in the Overworld. There are never more than seven on a server.
enabled = true
# They scatter anywhere inside the world border. The game's own border and ChunkyBorder are both noticed.
# Stars left outside when the border shrinks hide again inside it.
within_border = true
# Without a border, or with within_border off: how far from the world spawn they scatter, in blocks.
distance = [300, 3000]
# A star nobody has carried for this many real days slips away and hides again. 0 keeps it forever.
lost_after_days = 7

[summoning]
# Right-clicking a star with all seven in your pockets calls Aurelios. Only in the Overworld, under open sky.
enabled = true
# He stays until the caller says farewell. If the caller logs off, dies, goes out of sight or is AFK,
# he waits this long for them to come back, in seconds.
waits = 180
# How far away players see him and the dark sky, in blocks.
seen_from = 256

[wishes]
# How many wishes he offers, picked at random.
offers = 5
# Wishes he never offers, for example without = ["dragons_hoard", "unbreakable"].
without = []
# Shards in the Shard trove and the Shard rain.
trove = 32
rain = 64
# What the Server coffers pay, in the server's money. Needs Elements: Vault. 0 turns it off.
coffers = 10000
# Dragon wings glide like an elytra, without wearing down. false makes them looks only.
wings_fly = true

[seeker]
# The Star Seeker also points to stars other players carry.
finds_carried = false
```

</details>

## client.toml

Read at startup and every time a Spellbrew menu is opened.

<details>
<summary>Default file</summary>

```toml
# Codex: Spellbrew client settings. Read at startup and every time a Spellbrew menu is opened.

[arcane_anvil]
# Strength in percent, 0 turns that part off.
effects = 100
lightning = 100
shake = 100
# The menu lighting up on a strike. Always off while the game's "Hide Lightning Flashes" option is on.
flash = 100

[arcane_table]
effects = 100

[arcane_cauldron]
effects = 100
shake = 100

[magus_tower]
# The runes rising around Magus towers.
runes = 100

[warp_pad]
# How fast the runes turn, in percent. 0 keeps them still.
spin = 100

[aurelios]
# The aurora around him, in percent.
aurora = 100
# Whether the sky turns to night while he is there.
dark_sky = true

[second_skin]
# The shell that lights up around your screen when Second Skin blocks a hit for you.
screen_flash = 100
```

</details>
