# Lunarnether-Backport-Compat

An unofficial compatibility fork of **Lunarnether-Backport** for Minecraft **1.12.2**.

This fork is based on **Lunarnether-Backport**, which is itself an unofficial 1.12.2 port of **Lunar Nether** by **Xbxbxb123**. The goal of this fork is to fix mod compatibility issues and keep the 1.12.2 backport maintained.

> This project is **not** an official continuation of Lunar Nether or Lunarnether-Backport, and it is not affiliated with or endorsed by the original authors.

## Origin

- Original mod: **Lunar Nether** by **Xbxbxb123**
  - https://www.curseforge.com/minecraft/mc-mods/lunar-nether
- 1.12.2 backport: **Lunarnether-Backport** by **Arduino Ali**
  - https://www.curseforge.com/minecraft/mc-mods/lunar-nether-backport
- This fork: **Lunarnether-Backport-Compat**
  - Maintainer: **Fuskirby**
  - https://www.curseforge.com/minecraft/mc-mods/lunar-nether-backport-compat/preview

## What this fork changes

- Fixes mod compatibility issues
- Maintains the 1.12.2 backport
- Stability and worldgen fixes found while testing with other Nether mods

Compatibility improvements in this fork:
- No longer unregisters and replaces the vanilla Nether dimension type. Dimension -1 stays on the
  original DimensionType.NETHER and WorldProviderHell, so mods that check for DimensionType.NETHER
  (for example Better Nether) no longer stop generating their content when this mod is installed.
- Terrain generation is no longer hard-wired to the vanilla ChunkGeneratorHell. The lunar terrain
  runs through a generator-agnostic pass with a fast path for ChunkGeneratorHell and a generic
  fallback for dimensions that use other chunk generators, such as Nether API / Unseen Nether
  Backport.
- The lunar ceiling height is detected from the chunk instead of being hard-coded, and the fallback
  path uses the full 256-block chunk height. This fixes flat moon terrain with missing lunar dust
  when Nether API's tallNether setting is disabled (its provider reports a height of 128).
- Terrain is only written into air, and only vanilla bedrock is converted to astral rock. Terrain,
  ores and structures added by other mods are preserved.
- The generic fallback writes only to the chunk being populated instead of using World.setBlockState,
  preventing recursive chunk population and a StackOverflowError crash.
- Sky, brightness and celestial angle above the lunar ceiling are handled by client-side hooks on
  the vanilla provider, and a sky renderer set by another mod is left alone.
- Terrain generation uses per-chunk random values derived from the world seed and chunk
  coordinates, so generation is deterministic and thread-safe instead of sharing one static Random.

Adds the Moon, without being a tech mod. The Nether's usual bedrock ceiling is replaced with a new layer of rock hiding an interesting landscape above. Nether Portals work as usual.

Current Features: 

1 new Biome: Outrocks(pseudo biome so it works with any mod that adds biomes or NetherApi if world height is not altered)
Several new world gen features
New stone type, including polished and cut variants 
1 new Ore: Ilmenite, can be smelted into Titanium which is purely decorational
1 new material: Titanium, can make building blocks just like copper
