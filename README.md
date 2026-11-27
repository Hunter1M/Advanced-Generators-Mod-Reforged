[![](http://cf.way2muchnoise.eu/full_1770293_downloads.svg)](https://www.curseforge.com/projects/1770293)
[![](http://cf.way2muchnoise.eu/versions/1770293.svg)](https://www.curseforge.com/projects/1770293)

# Advanced Generators Reforged - NeoForge 1.21.1 port

Free Form, Multi Block, Modular Power Generators.

Advanced Generators Reforged is a port of Advanced Generators to **Minecraft 1.21.1 / NeoForge 21.1.259+**, maintained by **Hunter1M**.

## Requirements

- Java 21
- NeoForge **21.1.259** or newer for Minecraft 1.21.1

## Notes about this port

- **bdlib is embedded.** There is no bdlib release for 1.21.1 NeoForge, so the
  bdlib sources have been merged into this mod (`net.bdew.lib`). The separate
  `bdlib` and `ScalableCatsForce` dependencies are no longer required.
- The **Scala 2.13 runtime is shaded into the mod jar under a private package**
  (`net.bdew.generators.shaded.scala`). No separate Scala loader is needed, and
  it can coexist with Scala provider mods such as Scalable Cat's Force
  (`kotori_scala`).
- **Energy outputs:**
  - FE / RF through the NeoForge Energy capability (`fe_output`)
  - EU (`eu_output_lv` ... `eu_output_iv`) for **IC2: Nostalgia**, **Modern Industrialization**, and **Industrial Recrafted**
  - Mekanism Joules (`joules_output`) and **Mekanism Gas Intake Valve** (`gas_input`)
  - Electrodynamics Joules (`electrodynamics_output`)
  - BuildCraft Community Edition MJ (`mj_output`)
  - Create rotation / stress units through **4 tiers of Kinetic Converters**
    (`kinetic_converter` through `kinetic_converter_tier4`: 4,096 to 262,144 SU
    at 256 RPM), working both standalone and directly connected inside
    multiblocks with seamless connected textures
- **Universal Wrench (`advgenerators:wrench`):** Works across Create,
  BuildCraft, IC2: Nostalgia, Mekanism, Forestry, and generic rotatable blocks,
  plus **Shift + Left-Click** to instantly pick up any Advanced Generators
  block directly into your inventory.
- **Ambient 3D turbine audio:** Active Gas and Steam Turbines play a looping
  spatial hum (`advgenerators:generator`) within 16 blocks.
- **Fuel configuration.** The `[Fuels]` section in
  `config/advgenerators-common.toml` lets you add fuels from any mod and tune
  existing values:
  - `Multiplier` scales every fuel value.
  - `FuelValues` accepts `"fluid_id=fe_per_mb"` and `"#fluid_tag=fe_per_mb"`
    entries, for example `"minecraft:lava=200"` or
    `"#c:fuel_light=3000"`.
  - Config entries override matching datapack fuel recipes.
- **Optional recipe viewers and tooltip overlays:** JEI and EMI recipe
  categories for turbine fuels (including dynamically discovered BuildCraft and
  Modern Industrialization fuels), steam, syngas, upgrades, and heat exchanger
  recipes; Jade and The One Probe overlays for controller and module status.

## Building

```bash
./gradlew build
```

The jar is written to `build/libs/` as
`AdvancedGeneratorsReforged-<version>-mc<minecraft>.jar`.

## Development runs

```bash
./gradlew runClient
./gradlew runServer
./gradlew runData
```

The `runData` task writes generated blockstates and loot tables to
`src/generated/resources`, which is included in the build.

## Links

- CurseForge: https://www.curseforge.com/projects/1770293
- GitHub: https://github.com/Hunter1M/Advanced-Generators-Mod-Reforged
- Changelog: [CHANGELOG.md](CHANGELOG.md)

## Original project

- CurseForge: https://www.curseforge.com/minecraft/mc-mods/advanced-generators
- Upstream: https://github.com/bdew-minecraft/generators
