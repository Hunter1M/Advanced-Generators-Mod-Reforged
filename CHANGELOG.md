# Changelog

All notable changes to Advanced Generators Reforged are documented here.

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
