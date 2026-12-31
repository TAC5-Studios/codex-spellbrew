# Grimoire and Guide

## Spellbrew Guide

Given to every player the first time they join. It explains how everything in the mod works. A lost one can be crafted from a book and an Essence of Magic.

`give_on_join` under `[guide_book]` in `features.toml` turns the free copy off.

## Grimoire

Sold by the Magus from Apprentice level.

- It starts with the recipes for the three [Arcane blocks](Arcane-Blocks).
- An enchant's page fills in the first time you hold its book.
- A potion's page fills in when you brew it, or when you use its Potion Recipe.
- What you know is stored on you, not in the book. A new Grimoire shows the same pages.

### On a lectern

A Grimoire on a [lectern](Warp-Pads-and-Lecterns) shows each reader their own pages. It only opens for players who have already read one of their own. `lectern_teaches = true` under `[grimoire]` in `magus.toml` lifts that.

## Missing Pages

Seven pages were torn out of the Grimoire. They drop from mobs (0.5%) and turn up in loot chests (6%). Use one while carrying the Grimoire to put it back.

Nobody can read them until all seven are back.
