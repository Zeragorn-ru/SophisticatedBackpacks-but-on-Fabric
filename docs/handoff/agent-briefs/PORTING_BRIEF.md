# Port brief: SophisticatedCore NeoForge 26.2 -> Fabric 26.2

Repo: /home/user/sophisticatedcore-but-on-fabric (branch 26.2). Java sources: src/main/java/net/p3pp3rf1y/sophisticatedcore/
MC 26.2 is UNOBFUSCATED, official Mojang names, no remapping. Build: Fabric Loom is already set up (build.gradle, fabric.mod.json).
Build/check: `cd /home/user/sophisticatedcore-but-on-fabric && JAVA_HOME=/opt/jdk25 ./gradlew --no-daemon compileJava -q 2>&1 | grep -v '^WARNING\|^Picked'`
(Other agents work in parallel in the SAME tree on other packages; gradle may wait on a lock; errors in files you do not own are expected - ignore them.
javac prints max 100 errors; filter output with grep for your own package path.)

## Hard rules
- ONLY edit files inside the package(s) you were assigned. Never touch others' files, never git commit/push/checkout/stash. Never run formatters on the whole tree.
- Keep class names, package names and public method signatures as stable as possible so other agents' code keeps compiling. If you MUST change a shared signature, write it down in your final report.
- Remove every `import net.neoforged...`. Final goal: zero neoforged references in your files.
- Do not invent APIs. If unsure what a Fabric/vanilla class is called, search the real jars:
  Fabric API sources/jars are in ~/.gradle/caches (find ~/.gradle -name 'fabric-transfer-api*'), unzip -l / javap them. Vanilla MC jar is in ~/.gradle/caches/fabric-loom.
- If something cannot be ported mechanically, leave a `// TODO(port): <what and why>` and make it compile with a minimal stub. Do not delete features silently.
- No behaviour redesign. This is a mechanical port. Features (pagination etc.) come later.

## Mapping cheat sheet (NeoForge 26.x -> Fabric)
Transfer API (NeoForge transfer is modelled after Fabric's; concepts map 1:1):
- net.neoforged.neoforge.transfer.ResourceHandler<ItemResource>  -> net.fabricmc.fabric.api.transfer.v1.storage.Storage<ItemVariant>
- ResourceHandler<FluidResource> -> Storage<FluidVariant>
- ItemResource -> net.fabricmc.fabric.api.transfer.v1.item.ItemVariant ; FluidResource -> ...v1.fluid.FluidVariant
- TransactionContext / Transaction -> net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext / Transaction (Transaction.openOuter(), nested via openNested(ctx); commit() / close() aborts)
- insert/extract(resource, amount, tx) keep same shape; amounts are `long` in Fabric.
- Item slot handlers -> InventoryStorage / SlottedStorage<ItemVariant> / SingleSlotStorage; ItemStackHandler -> write own simple class or use SimpleInventory/InventoryStorage.of(...)
- Energy -> team.reborn.energy is NOT available: leave `// TODO(port): energy` stub.
- Fluid unit: Fabric droplets (FluidConstants.BUCKET = 81000), NeoForge mB (1000). Convert at the boundary; add TODO(port) if unclear.
- Capabilities (Capabilities.ItemHandler.ITEM etc, RegisterCapabilitiesEvent) -> net.fabricmc.fabric.api.lookup.v1.item.ItemApiLookup / block.BlockApiLookup / ItemStorage.SIDED / FluidStorage.SIDED.
Events / bus:
- NeoForge.EVENT_BUS / @SubscribeEvent / IEventBus -> Fabric API callbacks (net.fabricmc.fabric.api.event.*, e.g. ServerTickEvents, ServerLifecycleEvents, UseBlockCallback, ServerPlayerEvents, ClientTickEvents, ScreenEvents). Put registration in a static `register()` method in the same class and call from the entrypoint.
- Where Fabric has no event: add a Mixin (package ...sophisticatedcore.mixin, register in sophisticatedcore.mixins.json; client-only ones go in "client").
Networking:
- CustomPacketPayload stays (vanilla). PayloadRegistrar / IPayloadContext -> PayloadTypeRegistry.playC2S()/playS2C() + ServerPlayNetworking.registerGlobalReceiver / ClientPlayNetworking.registerGlobalReceiver; send via ServerPlayNetworking.send(player,payload) / ClientPlayNetworking.send(payload).
- context.player() -> the player argument of the Fabric context; context.enqueueWork(...) -> not needed (handlers already run on main thread).
Registries:
- DeferredRegister/DeferredHolder -> Registry.register(BuiltInRegistries.X, Identifier/ResourceLocation, obj) done eagerly in static init or in onInitialize.
- Data component registration likewise via Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, ...).
Misc:
- FMLEnvironment/FMLLoader -> net.fabricmc.loader.api.FabricLoader (isModLoaded, getEnvironmentType == EnvType.CLIENT).
- ModConfigSpec/ModContainer config -> keep a plain-Java Config for now; if ForgeConfigAPIPort is needed leave TODO(port).
- Access transformers: not ported yet; if you need a private member, use a Mixin accessor or reflection and TODO(port: classtweaker).
- IClientItemExtensions / client extension events -> Fabric rendering API (net.fabricmc.fabric.api.client.*) or TODO(port).
- Mod entrypoints: main = net.p3pp3rf1y.sophisticatedcore.SophisticatedCoreFabric (implements ModInitializer), client = ...client.SophisticatedCoreFabricClient (implements ClientModInitializer). The init/network owner creates these two classes.

## Final report (max 15 lines)
List: files changed, TODO(port) items left, any shared signature you changed, and remaining compile errors in YOUR package.
