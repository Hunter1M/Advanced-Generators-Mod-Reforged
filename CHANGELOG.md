# Changelog

All notable changes to Advanced Generators Reforged are documented here.

## [1.7.0.4] - 2026-11-26

### Added

- **4-tier Create Kinetic Converters** matching the turbine naming scheme, each
  with custom side/end textures, item tooltips, per-tier config, and progressive
  Create recipes:
  - **Basic Kinetic Converter** (`advgenerators:kinetic_converter`): 4,096 SU at
    256 RPM (100 FE/t)
  - **Enhanced Kinetic Converter** (`advgenerators:kinetic_converter_tier2`):
    16,384 SU at 256 RPM (400 FE/t)
  - **Advanced Kinetic Converter** (`advgenerators:kinetic_converter_tier3`):
    65,536 SU at 256 RPM (1,600 FE/t)
  - **Reinforced Kinetic Converter** (`advgenerators:kinetic_converter_tier4`):
    262,144 SU at 256 RPM (6,400 FE/t)
- **Ambient generator sound** (`advgenerators:generator`): Gas Turbine and Steam
  Turbine controllers now play a looping 3D positional hum when they actively
  hold FE and a player is nearby.
- **Universal Wrench** (`advgenerators:wrench`): works across Create,
  BuildCraft, IC2: Nostalgia, Mekanism, Forestry, vanilla, and other tech mods
  (tagged in `c`, `neoforge`, `forge`, and `ic2` wrench tags plus isolated
  Create & IC2 API hooks), with **Shift + Left-Click** instant pickup into your
  inventory for any Advanced Generators block (respecting land-claim protection).
- **Mekanism Gas Intake Valve** (`advgenerators:gas_input`): re-enabled for
  1.21.1 NeoForge using Mekanism's `IChemicalHandler` and cached Rotary
  Condensentrator recipe lookups so gaseous fuels (Hydrogen, Ethene, Steam, etc.)
  feed directly into controllers.
- **Modern Industrialization & Industrial Recrafted EU integration:** EU Emitter
  modules (`eu_output_lv`–`iv`) now activate and expose native energy handlers
  for IC2: Nostalgia, Modern Industrialization (`EnergyApi.SIDED`, chunk-load
  safe), and Industrial Recrafted (`IRCapabilities.ENERGY_BLOCK`, with tier
  burnout protection), complete with mod-specific crafting recipes and
  `indrec:bio_fuel` turbine fuel support.
- **Dynamic external fuel discovery:** Gas Turbines, JEI, and EMI now
  automatically discover liquid fuels from BuildCraft Community Edition and
  Modern Industrialization's runtime fuel registries (with `[Fuels]` config
  overrides remaining highest priority).
- **Modernized seamless multiblock textures:** refreshed block textures across
  the mod with seamless connected edges (including inline Kinetic Converters).
- **Automated JUnit 5 test suite & GitHub Actions CI:** verifies JSON/asset/tag
  integrity, dedicated-server client-class & optional-mod bytecode isolation,
  core math/precision, and 1.7.0.x save compatibility fixtures.

### Fixed

- **Missing pickaxe & steam tags:** added `minecraft:mineable/pickaxe` covering
  all controllers, modules, outputs, and Kinetic Converters, plus `neoforge:steam`
  and `forge:steam` fluid tags alongside `c:steam`.
- **Chunk-unload fuel/energy loss:** persisted module block IDs (`moduleKinds`)
  alongside module positions on controllers so partial chunk unloads preserve
  capacities, module limits, bridge topology, and stored fuel/FE without
  force-loading chunks (fully compatible with existing saves).
- **Menu validity, output-face cap & upgrade kit safety:** closed open machine
  GUIs immediately when a block is broken/replaced or across dimensions,
  strictly enforced the 6-output-face cap on external FE pulls, preserved output
  configs across unloaded neighbor chunks, and made `UpgradeKit` reconnect
  upgraded bridge modules before notifying neighbors without consuming the kit
  on failure.
- **Dedicated-server safety:** removed direct `Minecraft` references from
  `RecipeReloadListener` and `ItemResource`.
- **Removed duplicate legacy texture folders** (`textures/blocks` and
  `textures/items`).

- **Item output voiding:** fixed `RestrictedItemHandler` and `InventoryItemHandler`
  returning `ItemStack.EMPTY` when rejecting insertions, which caused hoppers and
  pipes pushing into a Heat Exchanger Item Output to delete items.
- **Multiblock validation freeze / OOM:** fixed `Tools.findReachableModules`
  exponential BFS enqueueing on large 3D multiblocks and added chunk-load checks
  to prevent cross-chunk module pruning and chunk-load cascades.
- **Tier-3 Capacitor FE duplication & negative transfer:** upgraded `DataSlotPower`
  from 32-bit `Float` to `Double` (with seamless loading of existing 1.7.0.x
  `Float` saves), fixed `Misc.clamp` when `max < min`, guarded `TankEmulator.fill`
  against negative fills, and prevented fractional FE voiding on extraction.
- **Fuel Turbine `burnTime` duplication & buffer deadlock:** rescaled `burnTime`
  when turbines are added or removed, summed capacitor capacities in `Double` to
  prevent 32-bit `Int` overflow, enabled partial-tick buffer filling so turbines
  cannot deadlock when capacity is small, and synced `maxFEPerTick` to clients for
  sensor tooltips.
- **Steam Turbine physics & telemetry:** fixed `NaN` `inertiaMultiplier` when 0
  turbines are attached, capped RPM to `maxRPM`, and reset moving averages when
  all turbines are removed.
- **Syngas Producer conservation & low-throughput support:** eliminated per-tick
  water voiding from `.ceil` rounding and added fractional work accumulation so
  sub-1 mB/t mixing throughput configs no longer stall.
- **BuildCraft MJ output:** fixed inverted `IMjReceiver.receivePower` excess
  return handling and added the `1,000,000` microMJ-per-MJ unit conversion.
- **Mekanism Joules output:** fixed inverted `IStrictEnergyHandler.insertEnergy`
  remainder handling, corrected the default `FEPerJoule` ratio to `0.4`
  (2.5 J/FE, keeping the existing config key), and queried sided capabilities
  before the unsided fallback to respect Mekanism side configuration.
- **Create Kinetic Converter:** divided configured total `StressCapacity` by
  `SpeedRPM` internally so total SU matches config documentation and goggles,
  stopped free 256 RPM rotation after power loss, fixed re-attachment and small
  buffer startup thresholds, persisted FE inserts with `setChanged()`, reset
  buffered energy on NBT reload, and enabled client-side kinetic ticking.
- **IC2 EU output:** refreshed IC2 `EnergyNet` registration when connecting to or
  disconnecting from a controller.
- **1.21.1 `DataComponents` & inventory handling:** preserved full item/fluid
  `DataComponents` on save/load with legacy 1.7.0.x NBT fallback, replaced
  in-place `CustomData.getUnsafe` mutation with copy-on-write updates, fixed
  `ItemUtils.isSameItem` component checks, and respected item max stack sizes and
  `mayPickup` during shift-click transfers.
- **Removed-mod resources:** ignored missing registry entries (`Fluids.EMPTY` /
  `Items.AIR`) when loading Heat Exchanger buffers so tanks cannot brick if a mod
  is removed.
- **Fluid output bucket interaction:** passed the clicked face to
  `FluidHelper.blockFluidInteract` so buckets and fluid containers work on Fluid
  Output Valves.
- **Redstone sensors & automation safety:** updated target-block neighbors on
  strong-power sensor toggle/wrench/break, guarded `SensorGeneration` divide-by-zero
  and broken-block state reads in `GuiSensor`, and added null checks for
  automation/null players in `UpgradeKit` and `RotatedHelper`.
- **Networking, commands & lifecycle:** guarded `MultiblockNetHandler` against
  stale output indices, synced `outputConfig` on face add/remove, fixed
  `RecipeReloadListener` multiplayer tag/recipe reloads, required op permission
  level 2 for `/dumpregistry`, guarded `BlockController`/`BreakBroadcastingBlock`
  `onRemove` with `!newState.is(this)`, and checked `BlockEntityType` in
  `HasTE.getTicker`.
- **Tooltips, recipe viewers, GUI & resources:** fixed literal `%s: ` in Jade/TOP
  controller tooltips, fixed Heat Exchanger HU display for item inputs in JEI/EMI,
  rendered animated fluid sprites via `Texture.block(...)`, fixed `WidgetPowerGauge`
  divide-by-zero, `BakedModelAdditionalFaceQuads` null-side lookup, off-thread
  `BlockModule.canConnect`, and double-transformed `SimpleDrawTarget.drawItem`,
  removed the screenless `output_config` menu registration, fixed `BlockStates`
  datagen client flag, added `bdlib.unit.mj`/`bdlib.unit.j` translations, fixed a
  trailing comma in `bdlib` `ru_ru.json`, and added `create` mod conditions to
  Create+IC2 compat recipes.

### Compatibility

- Existing block IDs, item IDs, config paths, `FEPerJoule` config key, and world
  saves from 1.7.0.1–1.7.0.3 load cleanly without migration.

## [1.7.0.3] - 2026-11-05

### Added

- **JEI recipe categories** for turbine fuels, steam turbine power, syngas
  conversion, upgrade kits, and heat exchanger heating/cooling.
- **EMI recipe categories** for the same recipe types, including workstations
  and input/output stacks.
- **Jade tooltip overlay** for controllers, modules, and the Create kinetic
  converter.
- **The One Probe tooltip overlay** for controllers, modules, and the Create
  kinetic converter.
- Optional dependency metadata and load ordering for JEI, EMI, Jade, and
  The One Probe.

### Changed

- Recipe viewer and tooltip integrations are now optional and only load when
  their host mod is present.
- Updated the CurseForge and GitHub project metadata and documentation.
- Documented the remaining disabled Mekanism gas input integration.

### Fixed

- Added safe fallback handling for older or incomplete output-config and
  tank-capacity NBT data.
- Improved multiblock module re-adoption when modules and controllers load in
  different chunk order.
- Made block/module connection and removal logic server-authoritative.
- Added unsided capability fallbacks for FE, fluid, item, and BuildCraft MJ
  outputs.
- FE output now respects output-face redstone configuration when energy is
  pulled externally.
- Persisted the Create converter's FE buffer across world reloads.
- Added configuration bounds to prevent invalid RPM, heat, and capacity values.

### Compatibility

- No hard dependency on JEI, EMI, Jade, The One Probe, IC2, Mekanism,
  BuildCraft, Create, or Electrodynamics.
- Existing block IDs, item IDs, config paths, and world data remain compatible
  with 1.7.0.2.

## [1.7.0.2] - 2026-11-05

### Fixed

- **Critical Scala conflict:** the bundled Scala runtime no longer creates a
  separate `scala.library` module, fixing crashes with Scalable Cat's Force
  (`kotori_scala`) and other Scala provider mods.
- Scala is now shaded under a private package inside the mod jar.
- Improved multiblock module reconnect behavior on chunk load.
- Fixed client-side tank capacity synchronization in machine GUIs.
- Hardened legacy NBT handling for redstone modes, fluid slots, and output
  configuration.
- Added safer capability fallbacks and configuration validation.

## [1.7.0.1] - 2026-10-28

### Added

- Initial Minecraft 1.21.1 / NeoForge port of Advanced Generators.
- Gas Turbine, Steam Turbine, Syngas Producer, and Heat Exchanger multiblocks.
- FE/RF, IC2: Nostalgia EU, Mekanism Joules, BuildCraft MJ, Electrodynamics
  Joules, and Create SU outputs.
- Modular multiblock construction, redstone control, sensor modules, and
  in-place upgrades.
- Datapack fuel recipes and configurable fuel values.

---

Maintained by **Hunter1M**.

CurseForge project ID: **1770293**.
