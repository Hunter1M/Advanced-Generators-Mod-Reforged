# Changelog

All notable changes to Advanced Generators Reforged are documented here.

## [1.7.0.5] - 2026-12-13

Deep-audit fix pass focused on save safety, optional-mod integration, multiblock
robustness, GUI/network edge cases, and low-risk hot-path optimizations.

### Fixed

- **Create Kinetic Converter SU duplication on reload:** `calculateAddedStressCapacity`
  now records `lastCapacityProvided`, preventing Create's network from adding the
  converter's full capacity again on every chunk/world reload.
- **Universal Wrench sneak/bypass behavior:** the wrench only bypasses sneak use
  for blocks that handle wrenches themselves. Shift-right-click no longer opens
  IC2 machine GUIs, vanilla containers, or toggles repeaters/levers instead of
  wrenching. Added rotation exclusions for portals, stems, pistons, command blocks,
  iterative rotation around obstructed wall mounts, and a spawn-protection check.
- **Universal Wrench shift-left-click hardening:** validated chunk load state,
  world border, build height, reach distance, spawn protection, and block type
  before removing blocks; added a short pickup cooldown and excluded fluid blocks.
- **Industrial Recrafted cable/EU output:** capabilities now answer unsided queries
  (`side == null`) used by IR cable connection and network transport, and EU pushes
  are restricted to the configured output face instead of all six sides.
- **Cross-chunk force-loading:** added loaded-position guards to output-face ticks,
  `FluidHelper`/`ItemHelper`, integration output neighbors, upgrade-kit module
  lookup, and efficiency-upgrade neighbor scans.
- **Fuel Turbine `burnTime` precision exploit:** migrated `burnTime` to `Double`,
  computed fuel demand without 32-bit float truncation, credited the amount actually
  drained, guarded 32-bit tank-capacity overflow, and preserved burn time / max FE
  while legacy turbine chunks are still unloaded.
- **Electrodynamics integration:** fixed initial wire voltage selection (no more
  permanent 120 V under-voltage path) and added a producer-only
  `CAPABILITY_ELECTRODYNAMIC_BLOCK` marker so wires visually and electrically connect.
- **BuildCraft MJ integration:** registered connector/passive-provider capabilities,
  implemented `IMjPassiveProvider`, filtered non-receiving targets, and removed the
  null-side phantom capability fallback.
- **IC2 EU output reconnects:** `emitsEnergyTo` no longer depends on the controller
  being loaded when the output chunk registers with IC2's EnergyNet.
- **Mekanism integration:** separated client/server Rotary Condensentrator caches,
  switched matching to `testType` and recipe input/output amounts instead of a
  hardcoded 1:1 ratio, and removed the null-side strict-energy fallback that could
  create phantom output faces.
- **Generator sound lifecycle:** snapshot and stop sounds safely on dimension
  change/logout/unload, recover from F3+T/`/stopsound` leaving stale non-stopped
  instances, avoid retaining unloaded client levels, and retry rejected sounds.
- **Multiblock module/controller safety:** modules no longer steal themselves into
  another adjacent controller while their original controller chunk is unloaded;
  controller validation now respects module caps/compatibility and avoids redundant
  client syncs; output faces register lazily without bypassing redstone/tracking.
- **Upgrade Kit permissions and chunk safety:** filters unloaded module positions,
  preserves pending module revalidation, and enforces `mayBuild`, `mayInteract`, and
  `BreakEvent` protection.
- **Item/fluid transfer safety:** item pushes copy simulated stacks and extract only
  the inserted amount; fluid pushes drain explicit `FluidStack`s and multi-handlers
  accumulate across matching tanks instead of stopping after the first.
- **Syngas/Exchanger sensors and recipes:** syngas heat loss now runs before heating
  so the high-heat sensor can fire; exchanger decay snaps to zero and guards
  non-finite heat; exchanger, carbon-source, and upgrade serializers validate
  finite positive values and module block types.
- **GUI/network edge cases:** removed the double `WidgetButton` click, made tank
  loading non-notifying, validated container validity for buffer dumps, clamped
  gauge fill bars, fixed the double-offset empty output pane, and made redstone
  output widgets tolerate outputs removed while open.
- **Shift-right-click bucket desync** on fluid input/output valves by making the
  sneak interaction a consistent no-op on both sides.
- **JEI/EMI multi-fluid tag recipes:** all fluids in a tag are grouped by their
  effective fuel value instead of showing one arbitrary `headOption` value; EMI
  slot contexts and exchanger output rounding were corrected.
- **Registry thread safety:** fuel/carbon/exchanger registries use volatile
  snapshots, synchronized reloads, deterministic lists, null-fluid guards, and
  re-arm external fuel discovery after config/recipe reload failures.
- **Sensors:** parameter tooltip formatting is lazy, zero-capacity tanks no longer
  report full, and power sensors read double storage when available.
- **Client/render/NBT fixes:** `BlockControl` no longer mutates block state from the
  client, `DecFormat` uses thread-local formats and handles negatives, `HasTE` no
  longer recreates block entities on the client, connected borders invalidate
  neighboring sections, NBT converters reject invalid directions/empty fluids and
  zero-count legacy stacks, and model enhancers pass non-null `ModelData` and keep
  composed ambient occlusion.
- **Small low-severity fixes:** syngas buffer underflow clamping, EU per-tick output
  budget, kinetic converter schematic rotation and reload hysteresis, sensor module
  connection/config ordering, client-side `SAVE`/`UPDATE` guards, `Items.AIR` in
  `hasAnyOf`, `NBT.currentRegistries` closure return, and the turbine inertia comment.

### Performance

- Cached resolved turbine fuel values, per-item carbon values, and
  `ResourceKind -> ExchangerRecipe` lookups; all caches clear on recipe/config reload.
- Cached the Syngas fluid-output handler instead of allocating one per output call.
- Replaced per-tick output-tracking maps with a primitive ordinal array and
  precomputed face keys; `DataSlotMovingAverage` now maintains a running sum.
- Replaced `SidedCapHandler` map lookups with an ordinal array and removed duplicate
  `checkCanOutput` calls in fluid/item output ticks.
- Cached `Direction.values()` in hot output/kinetic paths.
- Mekanism gas conversion queries the Rotary recipe type directly instead of scanning
  every loaded recipe; JEI category icons are cached; sensor icon stacks, resource
  locations, data-slot flags, and rate-tooltip text are evaluated once.

### Compatibility

- Existing block IDs, item IDs, config paths, and world saves from
  1.7.0.1–1.7.0.4 load without migration.
- Minecraft 1.21.1, NeoForge 21.1.259+, Java 21.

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
