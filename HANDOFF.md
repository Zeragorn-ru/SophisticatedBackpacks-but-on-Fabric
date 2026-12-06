# Handoff (short) — Sophisticated Backpacks + Core for Fabric 26.2

Repos: Backpacks `/home/user/SophisticatedBackpacks-but-on-Fabric` (branch `claude/youthful-davinci-r2hq2e`, draft PR #1 -> base `26.2`), Core `/home/user/sophisticatedcore-but-on-fabric` (branch `26.2`). Plans: `ROADMAP.md`, `DECISIONS.md`. Owner talks Russian, wants short answers, cheap models for mechanical work, no M4/M7/M10 for now (deferred), infinity upgrades must NOT be touched.

## State
- Done: M0-M3, M5, M5b (sparse storage + windowed sync), M6 features, M9 (omni upgrade). M6 is `[~]` (owner has not signed off; JEI "+" and recipe price balance not verifiable headless). M0807 checks done headless (see `docs/m0807/`), then fixes: omni missing from upgrade tag (fixed), Trinkets `chest/back` slot assignment (data/trinkets/entities), capacity upgrades now applied at the smithing table (`CapacityUpgradeSmithingRecipe`), Core jar bundles forgeconfigapiport + Reborn Energy (jar-in-jar).
- Release artifacts: `prerelease/pre.5/` (normal + `-debug` jars, sources). GitHub Releases cannot be created from sessions; jars are committed to the repo and linked in PR #1 comments.
- Tests: `./gradlew runGameTest` (87 green), `xvfb-run -a ./gradlew runClientGameTest` (client tests with real clicks and screenshots).

## OPEN BUG (owner reports, in her real game): items/upgrades "lie in the backpack but can't be taken out, don't stack, get duplicated"
Findings:
1. Server logic is fine: all server gametests pass (stacking/taking with no upgrade, tier1, omega; shift-click + close + reopen).
2. **Inventory Essentials (mod) reproduces a failure in the client click test** (clicking a carried stack upgrade into an upgrade slot leaves the slot empty); Mouse Tweaks and Item Scroller do NOT. Run: `xvfb-run -a ./gradlew runClientGameTest -PclickMods=ie` (`mt`, `is`, or `mt,ie,is`). Her pack includes Inventory Essentials. Investigate how it intercepts clicks (Slot interaction mixins) vs `StorageContainerMenuBase.clicked`/upgrade slots; likely culprit. Do not run Gradle commands in parallel (a concurrent build deletes files from the running test: ZipException).
3. Debug mode: use the `-debug` jars (or `-Dsophisticated.debug=true`); log goes to `logs/sophisticated-debug.log` (`DebugLog` in Core: click, snapshot, slot, sync, remote, menu lines on CLIENT and SERVER). Her log showed identical client/server click handling; the odd part: server storage slot count changed without a click (1->2 sand) in window 2. She says she placed that sand herself, so the "creative-mode packet" idea was dropped; unresolved. Also noticed: the CLIENT creates its own backpack contents UUID (`backpack: created contents uuid` on the render thread) and the number of upgrade slots in the menu jumps between 7 and 61 (omni adds 54 hosted slots) and can differ between client and server menus. Next step: compare client/server upgrade slot counts when omni is installed and fix the mismatch; add a mixin to log creative slot packets if still unexplained.
4. Dev runtime includes Mouse Tweaks, Item Scroller(+malilib), Inventory Essentials(+Balm), EMI, JEI (Gradle `localRuntime`).

## Update (end of session)
- The standing goal "inclusive M6" was cleared by the owner; there is no active goal hook now. M6 stays `[~]` in ROADMAP.md until the owner signs off.
- Owner confirmed pre.5 testing still shows the bug (items sit in the backpack but cannot be taken out/stacked, duplicates). She clarified that the "extra sand" in her debug log was placed by her (so the creative-packet theory is dropped). Her pack: Create (zurrtum), EMI, JEI, Inventory Essentials, Mouse Tweaks/Item Scroller likely, Trinkets.
- Latest test state: 87 server gametests green; client click test (`BackpackUpgradeSlotClickClientGameTest`) passes without mods, with Mouse Tweaks, with Item Scroller; FAILS with Inventory Essentials. First thing to do: read Inventory Essentials' click handling and compare with `StorageContainerMenuBase.clicked` / `StorageUpgradeSlot`.
- Items still unverified (need owner): JEI "+" transfer/recipe views, capacity recipe price balance, multiplayer. Infinity upgrades are intentionally untouched.
- `prerelease/pre.5/` jars were built before the last test-only commits; production code is unchanged since, rebuild only after real fixes (clean build, check jar-in-jar).

## Build notes
- Run Gradle only as `JAVA_HOME=/opt/jdk25 ./gradlew --no-daemon ...`.
- Backpacks resolves Core from mavenLocal: after Core changes run `./gradlew publishToMavenLocal` in the Core repo first.
- Debug jars: `-PdebugBuild=true` (file name `*-debug.jar`, mod version `+debug`, marker `<modid>.debug`). Always `clean build` between normal and debug builds, and check `unzip -l` for `META-INF/jars/` in the Core jar (jar-in-jar) before publishing.
- Do not commit screenshots/binaries except `prerelease/` jars; `.gitignore` is `/*`, use `git add -f`.

## Next (agreed order)
Fix the click bug above -> owner verifies a new prerelease -> M8 (CI/docs/publishing) -> M11 (tool slots panel + auto tool select upgrade). Roadmap M12 (Rust rewrite via rustc_codegen_jvm) is a joke item, lowest priority.
