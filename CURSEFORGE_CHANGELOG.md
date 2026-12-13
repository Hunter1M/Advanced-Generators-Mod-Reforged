## 1.7.0.5 - Deep Audit Fixes & Performance Update

### Fixed

- **Create Kinetic Converter SU duplication:** converters no longer permanently inflate generated SU on every chunk/world reload.
- **Universal Wrench:** fixed sneak-right-click opening IC2/vanilla GUIs instead of wrenching; added rotation exclusions, spawn-protection checks, and a pickup cooldown. Shift-left-click now validates loaded chunks, reach, world border, build height, and land/spawn protection.
- **Industrial Recrafted EU:** cables connect and transport EU again (unsided capability queries), and output is limited to the configured face instead of all six sides.
- **Electrodynamics:** fixed initial wire voltage selection and added the producer capability needed for visual/electrical connections.
- **BuildCraft MJ:** pipes now connect and pull MJ via connector/passive-provider capabilities instead of never connecting to MJ output modules.
- **IC2 EU:** output modules reconnect correctly when the controller chunk loads after the output chunk.
- **Fuel Turbine precision:** `burnTime` is now double precision, credits actual drained fuel, prevents 32-bit capacity overflow, and preserves legacy unloaded turbine state.
- **Mekanism:** fixed client/server Rotary recipe cache thrashing and amount-dependent cache poisoning; removed phantom null-side Joules output faces.
- **Generator sound:** fixed stuck-silent audio after F3+T/`/stopsound`, dimension-change iteration bugs, and unloaded client-level retention.
- **Multiblock modules:** modules no longer reattach to the wrong controller while their own controller chunk is unloaded; validation respects module caps; output faces and upgrade-kit permissions are safer.
- **Cross-chunk force-loads:** guarded output faces, fluid/item helpers, output neighbors, efficiency upgrades, and upgrade-kit lookups against unloaded chunks.
- **Transfer safety:** item pushes no longer risk duplication with mutating handlers; fluid multi-tank drains accumulate correctly; bucket sneak interactions are consistent on both sides.
- **Syngas/Exchanger:** high-heat syngas sensor is reachable again; exchanger heat cannot become non-finite; recipe serializers validate values and module types.
- **GUI/network/NBT:** fixed double button clicks, tank load notification storms, invalid buffer-dump packets, unclamped gauges, empty-pane offset, stale redstone output widgets, invalid NBT directions/fluids/counts, and client-side block-entity recreation.
- **JEI/EMI:** tag fuels with different values are grouped and displayed correctly; exchanger amounts round instead of truncating.
- **Registries:** fuel/carbon/exchanger lookups are thread-safe and deterministic across reloads.

### Performance

- Cached turbine fuel values, carbon values, exchanger recipe lookups, and the Syngas output handler; caches clear on reload.
- Replaced per-tick output-tracking maps with a primitive array and precomputed faces; moving averages now use a running sum instead of per-update O(N) summation.
- Replaced side-capability map lookups with an ordinal array, removed duplicate output redstone checks, and cached hot `Direction.values()` calls.
- Mekanism Rotary recipes are queried by recipe type instead of scanning all recipes; JEI icons, sensor icon stacks, and small GUI/resource objects are cached.

### Compatibility

- Existing worlds and configs from 1.7.0.1–1.7.0.4 load cleanly without migration.
- Minecraft 1.21.1, NeoForge 21.1.259+, Java 21.
- No block IDs, item IDs, or config paths changed.

---

## 1.7.0.4 - Stability, Duplication, Kinetic Converter Tiers & Mod Integration Update

### Added

- **4 tiers of Create Kinetic Converters** matching the turbine naming scheme, with 4 new texture sets, tooltips, per-tier config, and progressive Create recipes:
  - **Basic Kinetic Converter** — 4,096 SU @ 256 RPM (100 FE/t)
  - **Enhanced Kinetic Converter** — 16,384 SU @ 256 RPM (400 FE/t)
  - **Advanced Kinetic Converter** — 65,536 SU @ 256 RPM (1,600 FE/t)
  - **Reinforced Kinetic Converter** — 262,144 SU @ 256 RPM (6,400 FE/t)
  - Existing placed `advgenerators:kinetic_converter` blocks seamlessly become Tier 1 (Basic).
  - They now seamlessly intregrate within the multiblock generator and also can be used entirely on there own with a connected FE cable
- **Ambient generator sound:** Gas Turbine and Steam Turbine controllers now play a looping positional hum when they actively have FE and a player is nearby, tied to block sounds slider for volume.
- **Universal Wrench (`advgenerators:wrench`):** works across Create, BuildCraft, IC2: Nostalgia, Mekanism, Forestry, vanilla, and other tech mods, plus **Shift + Left-Click** to instantly pick up any Advanced Generators block directly into your inventory (respecting land claims).
- **Mekanism Gas Intake Valve (`advgenerators:gas_input`):** re-enabled for 1.21.1 NeoForge with cached Rotary Condensentrator conversion so Mekanism gaseous fuels and steam can be piped directly into multiblocks.
- **Modern Industrialization & Industrial Recrafted EU support:** EU Emitter modules (`LV`–`IV`) now natively power Modern Industrialization cables and Industrial Recrafted networks/machines (with tier-burnout protection), complete with crafting recipes and Industrial Recrafted Bio Fuel support.
- **Dynamic external fuel discovery:** Gas Turbines, JEI, and EMI now automatically pick up liquid fuels registered by Modern Industrialization and BuildCraft Community Edition at runtime (with `[Fuels]` TOML overrides taking precedence).
- Updated every block texture in the game to match the new style of the Kinetic Converters with seamless connected edges.

### Fixed

- **Missing pickaxe & steam tags:** added `minecraft:mineable/pickaxe` for all controllers, modules, outputs, and Kinetic Converters, plus `neoforge:steam` and `forge:steam` fluid tags alongside `c:steam`.
- **Chunk-unload fuel/energy loss:** controllers now remember module block IDs across unloaded chunks, preserving stored fuel/FE, capacities, module limits, and bridge connectivity without force-loading chunks (100% compatible with existing saves).
- **GUI, output-face & upgrade kit safety:** open GUIs now close immediately if a block is broken/replaced, the 6-output-face limit is strictly enforced on external FE pulls, output configs survive adjacent chunk unloads, and `UpgradeKit` reconnects upgraded bridge modules cleanly without consuming the kit on failure.
- **Dedicated-server safety:** removed direct client `Minecraft` references from `RecipeReloadListener` and `ItemResource`.

- **Item voiding on Heat Exchanger Item Output:** fixed `RestrictedItemHandler` and `InventoryItemHandler` returning `ItemStack.EMPTY` on rejected insertions instead of the uninserted stack.
- **Multiblock validation freeze / OOM:** fixed exponential BFS traversal in `Tools.findReachableModules` and added chunk-load checks to prevent cross-chunk module loss and cascading chunk loads.
- **Tier-3 Capacitor FE duplication:** upgraded `DataSlotPower` from 32-bit `Float` to `Double` (fully compatible with existing 1.7.0.x saves), fixed negative clamp/fill edge cases, and prevented fractional FE voiding.
- **Fuel Turbine `burnTime` duplication & buffer deadlock:** rescaled `burnTime` when turbines change, summed capacitor capacities in `Double` to prevent `Int` overflow, and allowed partial-buffer generation.
- **Steam Turbine & Syngas Producer fixes:** fixed `NaN` inertia when 0 turbines are installed, capped RPM to `maxRPM`, cleared stale moving averages on shutdown, eliminated per-tick water voiding, and fixed sub-1 mB/t syngas stalls.
- **BuildCraft MJ output:** fixed inverted `receivePower` excess handling and added the `1,000,000` microMJ-per-MJ conversion.
- **Mekanism Joules output:** fixed inverted `insertEnergy` remainder handling, corrected default `FEPerJoule` to `0.4` (2.5 J/FE, preserving the config key), and prioritized sided capabilities to respect Mekanism side config.
- **Create Kinetic Converter:** fixed 256× stress capacity inflation so `StressCapacity` behaves as total SU as documented, stopped free 256 RPM rotation after power loss, fixed re-attach/small-buffer startup, persisted FE inserts, and enabled client-side kinetic ticking.
- **IC2 EU output:** refreshed IC2 `EnergyNet` connections when attaching or detaching from a controller.
- **1.21.1 `DataComponents` & inventory safety:** preserved full item/fluid `DataComponents` on save/load with legacy 1.7.0.x NBT fallback, fixed shared `CustomData` mutation, respected max stack sizes and components on shift-click, and stopped removed-mod fluids/items from bricking Heat Exchanger tanks.
- **Fluid output valves, redstone sensors & automation:** enabled bucket/container interaction on Fluid Output Valves, fixed strong-power neighbor updates and GUI crashes on Redstone Sensor Modules, and fixed null-player/null-placer crashes in `UpgradeKit` and `RotatedHelper`.
- **Tooltips, JEI/EMI, GUI & resources:** fixed literal `%s: ` in Jade/TOP tooltips, fixed JEI/EMI Heat Exchanger HU values for item inputs, fixed animated fluid textures and rendering edge cases, required op permissions on `/dumpregistry`, fixed multiplayer recipe reload leaks, added missing `MJ`/`J` unit translations, fixed invalid JSON in `bdlib` `ru_ru.json`, fixed `BlockStates` datagen registration, and added `create` load conditions to Create+IC2 compat recipes.
-Removed the duplicate textures/blocks and textures/items folders shrinking the jar

### Compatibility

- Minecraft 1.21.1
- NeoForge 21.1.259+
- Java 21
- Existing worlds and configs from 1.7.0.1–1.7.0.3 load cleanly without migration.

---

## 1.7.0.3 - Recipe Viewer, Tooltip, Crash Fix Update 

### Added

- JEI recipe categories for turbine fuels, steam, syngas, upgrades, and heat exchanger heating/cooling.
- EMI recipe categories for the same recipe types.
- Jade tooltip overlays for controllers, modules, and the Create kinetic converter.
- The One Probe tooltip overlays for controllers, modules, and the Create kinetic converter.
- Optional dependency metadata for JEI, EMI, Jade, and The One Probe.

### Changed

- Recipe viewer and tooltip integrations now load only when their host mods are installed.
- Updated project documentation and metadata.
- No block IDs, item IDs, config paths, or world data were changed.

### Fixed

- Added safe fallback handling for older or incomplete NBT data.
- Improved multiblock module re-adoption across chunk loads.
- Made module connection/removal server-authoritative.
- Added unsided capability fallbacks for FE, fluid, item, and BuildCraft MJ outputs.
- FE output now respects output-face redstone settings when pulled externally.
- Persisted the Create converter FE buffer across world reloads.
- Added configuration bounds for RPM, heat, and capacity values.
- GUI tank capacity sync — DataSlotResource.load read the synced capacity value but never assigned it. Heat exchanger tank/fluid gauges could show stale or zero capacity on the client. Capacity is now synced correctly.
- Multiblock modules left disconnected after chunk load — if a module’s chunk loaded before the controller, it could stay unconnected until manually clicked. The controller now re-adopts adjacent modules during validation, and the connection cascades through the structure.
- Client-side module state mutation — module connection/removal logic was running on the client as well as the server. It is now server-authoritative; clients receive the synchronized state.
- FE output capability compatibility — energy, fluid, item, and BuildCraft MJ outputs now fall back to an unsided capability if the target does not expose a side-specific one. This fixes compatibility with pipes/cables that only expose unsided handlers.
- FE output ignored face redstone config when pulled externally — the output block’s energy capability is now gated by the same face/redstone check as its active push logic.
- Create converter FE buffer was not saved — the buffer reset on world reload. It now persists in NBT.
- Legacy/corrupt NBT could crash — unknown redstone modes, unknown fluid slots, missing capacity tags, and invalid output config entries now fall back safely instead of throwing.
- Latent server ticker bug — HasTETickingBoth was calling clientTick in the server ticker. It now calls serverTick correctly.
- Config divide-by-zero risks — added minimum bounds for steam RPM/density, syngas/exchanger heat, tank capacity, and heat-transfer values.
- Datagen hard dependency on Create — blockstate generation no longer directly loads the Create converter class, so runData can run without Create present.
Compatibility improvements
- Added optional dependency declarations and AFTER ordering for IC2, Mekanism, BuildCraft Energy, Create, Electrodynamics, and Voltaic.
- Added API preflight checks so an installed mod with an incompatible/missing API is skipped with a log message instead of crashing during registration.
- Existing block/item IDs, config path, and NBT names were left unchanged, so 1.7.0.1 worlds should load normally.
- Scala 2.13.16 is now shaded directly into the mod jar under net.bdew.generators.shaded.scala.
- All references in the compiled mod classes are relocated to that private package.
- The nested scala.library Jar-in-Jar has been removed entirely.
- The resulting jar contains zero unrelocated scala/ packages, so it cannot conflict with kotori_scala or other scalalibs that will cause a crash when both load.
- Scala's BSD license is included under META-INF/licenses/scala/; the mod's MIT license is under META-INF/LICENSE.

### Compatibility

- Minecraft 1.21.1
- NeoForge 21.1.259+
- Java 21
- Optional integrations: IC2: Nostalgia, Mekanism, BuildCraft Community Edition, Create, Electrodynamics, JEI, EMI, Jade, The One Probe
- Existing worlds from 1.7.0.2 should load without migration.

---

Maintained by **Hunter1M**.
CurseForge project ID: **1770293**.
