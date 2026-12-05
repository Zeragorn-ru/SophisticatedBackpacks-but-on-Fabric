# M4 spec: common / fabric / neoforge split (decided by the owner)

DECISION (owner): do M4 fully, BUT the NeoForge side is NOT implemented. The `neoforge` module is a stub and the build must say so loudly:
**"currently only fabric compiles"**. Do not write NeoForge adapters.

## Layout (same in both repos: Core and Backpacks)
```
<repo>/
  settings.gradle        reads -Ploader=fabric|neoforge (default fabric); includes ':common' and ':fabric'; for -Ploader=neoforge include ':neoforge'
  build.gradle           root: only shared config (group, version, repositories) if needed
  common/                platform-free code + all data/assets (assets/, data/, lang, models, generated resources)
    build.gradle         compiles standalone against vanilla Minecraft (+ the Fabric Transfer API vocabulary, see below)
  fabric/                everything Fabric: entrypoints, mixins, fabric.mod.json, classtweaker registration, event/network/config/client registration, gametests
    build.gradle         the current Loom build; compiles fabric sources TOGETHER with common sources (srcDir ../common/src/main/java and resources) so Loom/dev runs/mixins/classtweaker keep working
  neoforge/              STUB: README.md + build.gradle that fails at configuration with
                         "NeoForge adapter is not implemented: currently only fabric compiles (see docs/M4_SPEC.md)"
```
`./gradlew -Ploader=neoforge build` must fail with exactly that message; default and `-Ploader=fabric` must build and pass all tests exactly as before (gametests: `./gradlew runGameTest`, `runClientGameTest` now run from the repo root delegating to `:fabric`, or document the new task path `:fabric:runGameTest`; keep a root alias task so old commands still work).

## What may live in `common`
- Vanilla Minecraft only, plus ONE deliberate exception: the Fabric Transfer API vocabulary (`net.fabricmc.fabric.api.transfer.v1.*`: Storage, ItemVariant, FluidVariant, Transaction, SnapshotParticipant, ResourceAmount, ContainerItemContext...). Reason: our whole slot/transaction model is built on it and NeoForge Transfer is a near clone; a future NeoForge adapter provides a shim. Document this in `common/README.md`.
- Also allowed in common (they are loader independent libs): `team.reborn.energy` (Reborn Energy exists on NeoForge too), `net.neoforged.neoforge.common.ModConfigSpec` provided by ForgeConfigAPIPort on Fabric (config API is the NeoForge one by design).
- NOT allowed in common: any other `net.fabricmc.*` (events, networking, loader, resource, rendering, command, attachment, lookup, menu, loot...), `net.neoforged.*` (except ModConfigSpec/ModConfig), `eu.pb4.*`, `dev.emi.*`, `mezz.jei.*`, `org.spongepowered.*` (mixins), `net.fabricmc.loader`.
- Enforcement: a Gradle task `verifyCommonPurity` (root, wired into `check`/`build`) that scans `common/src/main/java/**` and fails on forbidden imports; AND `:common:compileJava` must compile standalone.

## Facades (package `<root>.platform` in common; implementation in fabric via `ServiceLoader` or a static registry set at init)
Keep them tiny. Only what the code really uses:
- `Platform`: `isModLoaded(String)`, `isDevelopmentEnvironment()`, `isClientSide()` (physical side), `configDir()`.
- `Network`: `sendToPlayer(ServerPlayer, CustomPacketPayload)`, `sendToServer(CustomPacketPayload)`, `sendToPlayersTracking(...)` only if used.
- `PacketContext` (record or interface): `Player player()` (and `MinecraftServer server()` for server side). Payload handler methods in common take `PacketContext` instead of `ServerPlayNetworking.Context`/`ClientPlayNetworking.Context`; the Fabric registration code (stays in fabric: `ModPayloads`, `ClientPayloadReceivers`) adapts the Fabric context to it.
- Registration/event classes that mix registration with logic are SPLIT: logic (static handler methods like `CommonEventHandler.onItemPickup`) goes to common, the `register()` that hooks Fabric events stays in fabric (name it `...Fabric*Registration` or keep the old name in the fabric source set under the same package: a class can live in the same package in different modules).
- Mixins and anything with `@Mixin`, `*Fabric*` entrypoints, `fabric.mod.json`, `*.mixins.json`, `*.classtweaker` stay in fabric (or common/resources for the classtweaker if common compiles need it: if `:common:compileJava` needs the classtweaker, put it in common/src/main/resources and point both Loom configs at it).

## Procedure (do in this order, verify after each step with the full gametest suite)
1. Skeleton: create modules, move ALL code to `fabric/` unchanged (git mv src fabric/src), add stub `neoforge`, add the flag, keep everything green. Commit.
2. Free move: use docs/handoff/tools/split.py (dependency fixpoint) to move files that have no forbidden import and depend only on files already in common; move resources (assets/data/lang/generated resources) to common; keep green. Commit.
3. Facades + splits: repeat: pick the biggest cluster of blocked files (networking first, then loader/events/client hooks), add the facade, convert files, move to common, keep green. Commit after each cluster.
4. `verifyCommonPurity` + `:common:compileJava` green. Document remaining non-moved files in docs/M4_STATUS.md with the reason each one cannot move (e.g. mixin, Fabric rendering API).
Never break the Fabric build. The goal is a maximal, honest `common`, not a perfect one.
