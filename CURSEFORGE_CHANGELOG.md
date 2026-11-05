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
