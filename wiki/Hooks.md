# Hooks

All optional. A hook only works on the Minecraft versions that mod is made for.

| Mod | What it hooks into |
| --- | --- |
| Elements: Claims | Keeps towers and herbs off claimed land that was generated before the mod was added |
| FTB Chunks | The same |
| Open Parties and Claims | The same |
| Elements: Vault | The Magus can take the server's own currency, and the Server coffers wish can pay it out |
| Codex: Title Scrolls | A title among the wishes |
| ChunkyBorder | The Celestial Stars stay inside its border |

## Overlap guard

When another installed mod already does the same job, that switch in `features.toml` turns itself off. By default this covers the removed "Too Expensive!" limit, for Apothic Enchanting, Easy Anvils and Tax Free Levels.

- `mods`: the list of pairs, written as `"section.switch=modid"`
- `force_on`: switches to keep on anyway, for example `["anvil.no_cost_cap"]`
