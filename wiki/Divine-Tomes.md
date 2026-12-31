# Divine Tomes

Ten enchants named after dragons. A Divine Tome always goes on, has one level, and an item can hold only one.

| Divine enchant | Fits | How to use it | What it does |
| --- | --- | --- | --- |
| Ouroboros | Any weapon or tool | Works by itself | Doubles durability. Instead of breaking, the item is reborn at full durability with 5% more damage or mining speed, up to 5 times |
| Bahamut | Sword, mace | Hold right-click for 2 s, then let go | A fireball with the blast of 27 TNT |
| Leviathan | Trident | Sneak while throwing | A tidal wave with a 12-block radius that throws back, slows and drowns enemies |
| Tiamat | Chestplate | Divine key | Five heads strike the five nearest enemies within 16 blocks for 8 hearts each: fire, frost, poison, lightning and acid |
| Fafnir | Leggings | Divine key | 90% less damage for 10 s from everywhere but behind |
| Quetzalcoatl | Boots | Divine key | A cyclone lifts enemies within 10 blocks about 20 blocks up and drops them. Bosses aren't lifted |
| Níðhöggr | Axe | Right-click | For 30 s, mobs you kill rise and fight for you for 5 min, up to 5 at once |
| Jörmungandr | Shield | Divine key | A ring 9 blocks across keeps hostile mobs and projectiles out for 20 s |
| Apophis | Helmet | Divine key | Hostile mobs within 15 blocks attack each other for 20 s |
| Vritra | Bow | Sneak while shooting | A direct hit destroys a regular mob, or deals 15 hearts to bosses, minibosses and players. A ground hit deals 8 hearts and slows within 12 blocks |

- The Divine key is Z by default. Change it in the controls under **Codex: Spellbrew**. With several Divine enchants worn, hold it to pick one.
- Each has a 15-minute cooldown.
- Only one can be at work at a time. Ouroboros doesn't count.

## Where to find them

- A Master [Magus](The-Magus) sells one, chosen at random, for 5-8 Divine Shards.
- 1% chance in ancient city, stronghold, nether fortress and end city chests.

## Settings

| File | Section | Key | Default | What it does |
| --- | --- | --- | --- | --- |
| `enchants.toml` | `[divine]` | `cooldown` | 15 | Cooldown in minutes |
| | | `sneak_to_call` | true | Leviathan and Vritra only answer while sneaking |
| | | `one_at_a_time` | true | Only one can be at work at a time |
| | `[bahamut]` | `tnt` | 3 | TNT along each side of a cube, so 3 is 27 TNT |
| | | `break_blocks` | true | Whether the blast breaks blocks |
| `books.toml` | `[divine_tomes]` | `chest_chance` | 1 | Chance in percent |
| | | `chests` | 6 loot tables | Which chests can hold one |
| `magus.toml` | `[divine_tomes]` | one per enchant | 5-8 | Price in Divine Shards. 0 means it is never sold |
