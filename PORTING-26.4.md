# Tectonic 26.4.x port

## Source provenance

This port was prepared from the uploaded `rewrite-squared` archive. Its build metadata identifies it as Tectonic `3.0.25`, with Minecraft targets `26.1` and `26.2`; it is **not** the later upstream `3.1.0-beta3` / 26.3 source tree. The port keeps the uploaded code as its base rather than silently replacing it with a different upstream checkout.

## Added targets

- Fabric: Minecraft `26.4.1`, Fabric Loader `0.20.1`, Fabric API `0.170.1+26.4.1`.
- NeoForge: Minecraft `26.4.1`, NeoForge `26.4.1.5-beta`.
- Shared dependencies for the new target: Apollib `1.2.6` and Lithostitched `2.0.9`; Fabric also declares Mod Menu `22.0.0-rc.3`.
- Java toolchain: 25.

The 26.1 and 26.2 targets are retained.

## Source changes

- Added target-specific `shared:26.4`, `fabric:26.4`, and `neoforge:26.4` sources.
- Ported `HeightStabilizedCount` to the 26.4 `PlacementModifier` contract (`MapCodec`, consumer-based output, and explicit X/Z domain declaration).
- Registered the placement modifier as a codec on both loaders.
- Updated the 26.4 command permission predicate to use `Commands.hasPermission(...)`.
- Updated the preset selector screen to the 26.4 `GuiGraphicsExtractor` render API.
- Added a Fabric overlay condition that selects 26.4-specific optional data only on 26.4.x; the older Fabric targets register the same condition type but do not activate it.

## World-generation data changes

- Added the data-format-129 `overlay.26_4` and a migrated form of the optional mod/compatibility overlays.
- Migrated the Overworld settings to `material_rule`, the new aquifer section, `chunk_surface_level`, the new fluid identifier format, and an explicit `minecraft:beardifier` in final density.
- Migrated density-function codecs and fields, including `interpolated` → `upscale`, `shifted_noise` → `noise` with shift fields, `flat_cache` → `slice`, renamed binary/unary arguments, and the 26.3/26.4 density-function type changes.
- Replaced the old ore-vein enable flag with 26.4 `ore_vein` material rules and matching density functions.
- Added 26.4 variants for the mod, Terratonic, CliffTree, no-carvers, ore-fix, and ultrasmooth overlays.

## Build and validation

Build with a JDK 25 installation:

```bash
./gradlew build
```

Static validation performed for this archive:

- All 482 JSON files in the Tectonic resource-pack tree parse successfully.
- The new 26.4 overlays contain no remaining references to the removed density-function type IDs or the migrated legacy JSON keys checked by the port script.
- The 26.4 noise-settings and material-rule files have the expected top-level structure and explicit stone fallback.

A Gradle build and in-game world-generation test were **not** completed in the preparation environment: it only has Java 21, and the Gradle wrapper could not download Gradle 9.2.0 because network access was unavailable. Treat the archive as a port candidate requiring a real JDK 25 build and a fresh-world smoke test before production use.

## Important testing note

World-generation changes affect newly generated chunks. Validate this port in a new world, with each optional overlay enabled/disabled in turn (especially Terralith, CliffTree, ore-fix, and ultrasmooth). Existing generated terrain is not retroactively reshaped.
