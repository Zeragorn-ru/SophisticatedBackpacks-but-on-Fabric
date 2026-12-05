# HANDOFF: порт Sophisticated Backpacks (+ Core) на Fabric 26.2

Документ для того, кто продолжает работу (в т.ч. для более слабой модели). Читай целиком, это экономит часы.
Язык общения с владельцем проекта: русский. Владелец: Nikki (GitHub mitsuki-kagamin). Пишет коротко и неформально.

Файлы рядом: `ROADMAP.md` (этапы M0-M8 с чекбоксами), `DECISIONS.md` (принятые решения), `docs/handoff/agent-briefs/*.md` (инструкции, которые я давал субагентам: таблица соответствия NeoForge -> Fabric и факты о Core), `docs/handoff/tools/*` (скрипты: конвертер access transformer -> classtweaker, конвертер условий рецептов, init-скрипт Gradle для поднятия лимита ошибок javac).
Пути `/tmp/claude-0/...` в briefs устарели: контейнер временный, пути во временной папке не существуют.

---------------------------------------------------------------------------------------------------

## 0. Коротко: где мы

- Цель владельца: портировать мод Sophisticated Backpacks (NeoForge, Minecraft 26.2) на Fabric. Позже: огромные рюкзаки (до числа всех предметов в игре), пагинация, апгрейды вместимости, общий код для NeoForge и Fabric (multiloader с флагом сборки).
- Сделано и ПРОВЕРЕНО в запуске: Core и Backpacks компилируются, выделенный сервер и клиент стартуют без ошибок мода, серверные gametests проходят (было 9, добавлены ещё десятки, см. раздел 8), клиентский gametest со скриншотами показывает GUI рюкзака, поставленные блоки и рюкзак на спине. Этапы M0, M1, M2 закрыты. M3 (паритет) почти закрыт: остались хвосты, см. раздел 9.
- НЕ сделано: M4 (общий код + флаг загрузчика), M5 (новое хранилище, динамический лимит слотов), M6 (пагинация, поиск, Capacity-апгрейды), M7 (остальные compat), M8 (релиз).
- Никто из нас не играл в мод руками: проверка шла через gametests, headless-запуски и скриншоты.

Цель сессии была "M0..M6 включительно"; владелец остановил работу на M3 (хвосты) и попросил этот документ. Следующий шаг: добить M3, потом M4, M5, M6 (в таком порядке, см. раздел 10).

---------------------------------------------------------------------------------------------------

## 1. Репозитории и ветки (всё на GitHub, всё запушено)

1. Backpacks: `mitsuki-kagamin/SophisticatedBackpacks-but-on-Fabric`
   - рабочая ветка: `claude/youthful-davinci-r2hq2e`; открыт черновой PR #1 в базу `26.2` (там пока только документы и порт; не мерджить без владельца).
   - ветка `26.2` в этом репо = состояние оригинала (NeoForge) на начало сессии, коммит `feaf6979`. Чтобы посмотреть оригинальный код файла: `git show feaf6979:путь/к/файлу`.
   - `main` заброшена (2020), игнорировать.
2. Core: `mitsuki-kagamin/SophisticatedCore-but-on-Fabric`, ветка `26.2` (работа идёт прямо в ней по решению владельца). Последний коммит NeoForge-версии Core: `f57a153` (`git show f57a153:путь`).
3. `mitsuki-kagamin/SophisticatedStorageCreateIntegration-but-on-Fabric`: даже не клонировался (доступ только на чтение), в порт не входит пока.

Backpacks зависит от Core как от Maven-артефакта `net.p3pp3rf1y:sophisticatedcore:26.2-1.5.42`, который берётся из ЛОКАЛЬНОГО Maven (`~/.m2`). Это скрытая зависимость:
- в новой среде сначала клонируй Core (`git clone https://github.com/mitsuki-kagamin/sophisticatedcore-but-on-fabric`, ветка 26.2) и выполни там `JAVA_HOME=/opt/jdk25 ./gradlew --no-daemon publishToMavenLocal`;
- после ЛЮБОЙ правки Core публикуй заново: `./gradlew --no-daemon publishToMavenLocal --rerun-tasks --no-build-cache -q` (без `--rerun-tasks` Gradle иногда публикует устаревшие классы, это стоило нам часа: симптом "Backpacks не компилируется против только что исправленного Core");
- параллельные публикации Core из разных процессов иногда портят jar: повтори публикацию.
Улучшение на будущее (M4): composite build или публикация в GitHub Packages.

---------------------------------------------------------------------------------------------------

## 2. Среда и команды (проверено)

Контейнер Linux, JDK по умолчанию 21, а Minecraft 26.2 требует JDK 25. Я поставил Temurin 25 вручную в `/opt/jdk25`:
`curl -sL -o jdk.tgz "https://api.adoptium.net/v3/binary/latest/25/ga/linux/x64/jdk/hotspot/normal/eclipse"; tar xzf jdk.tgz --strip-components=1` в `/opt/jdk25`. Контейнер временный: в новой среде это придётся повторить. Всегда запускай: `JAVA_HOME=/opt/jdk25 ./gradlew --no-daemon ...`.
Gradle wrapper 9.9.0 (Loom 1.20.0-alpha.36 требует Gradle >= 9.9). Сеть идёт через прокси; рабочие Maven-хосты: maven.fabricmc.net, maven.blamejared.com, maven.terraformersmc.com, maven.nucleoid.xyz, api.modrinth.com/maven (artifacts `maven.modrinth:<slug>:<version_id>`). Maven Central иногда отвечает 429: репозиторий `mavenCentral()` поставлен ПОСЛЕДНИМ в списке.

Команды (в каталоге Backpacks, если не сказано иное):
- компиляция: `./gradlew --no-daemon compileJava -q`. Лимит ошибок javac 100: чтобы видеть все, добавь `-I docs/handoff/tools/maxerrs.gradle`.
- серверные gametests: `./gradlew --no-daemon runGameTest` (без дисплея, около 30-60 секунд). В выводе ищи `All N required tests passed`.
- клиентский gametest со скриншотами: `xvfb-run -a ./gradlew --no-daemon runClientGameTest` (около 50 секунд). Снимки: `build/run/clientGameTest/screenshots/*.png`. Открывай их инструментом чтения изображений. Каталог очищается при каждом запуске `runGameTest`/`runClientGameTest`.
- выделенный сервер: `timeout 200 ./gradlew --no-daemon runServer > log 2>&1` и ищи `Done (` и `ERROR`. Нужны `run/eula.txt` (`eula=true`; владелец принял EULA лично, в этой сессии) и `run/server.properties` (`online-mode=false`). Ошибка `session.lock already locked` означает, что другой запуск сервера ещё жив.
- клиент headless: `timeout 300 xvfb-run -a ./gradlew --no-daemon runClient > log 2>&1`. Шум окружения, который игнорировать: ALSA/OpenAL (нет звука), Realms, 401 profile key, anisotropic filtering, X11 cursor. Настоящие ошибки: строки `ERROR`/`Exception` с нашими классами, `Missing model`, `Unknown element id`.
- юнит-тесты: `./gradlew --no-daemon test` (в процессе портирования, см. раздел 9).
- `run/` в `.gitignore`.

Важно про права: корень Backpacks игнорируется `.gitignore` строкой `/*`, поэтому новые файлы в корне и новые корневые папки добавляй `git add -f`. Коммиты и пуши: когда у владельца настроен Stop-hook "commit and push", делай `git add -A && git commit && git push` в рабочую ветку каждый раз; пушить в другие ветки нельзя без разрешения владельца. В конце каждого коммита сообщения в этой сессии добавлялись строки `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>` и `Claude-Session: https://claude.ai/code/session_01FGLwF8xZbDG86J6YcGnfJ8` (требование окружения; если у тебя другая конфигурация, следуй ей).

---------------------------------------------------------------------------------------------------

## 3. Стек и зависимости (актуальные версии, оба репозитория)

- Minecraft 26.2, официальные имена Mojang (в 26.x код не обфусцирован, ремаппинга и Parchment нет).
- Fabric Loader 0.20.1; Fabric API 0.161.1+26.2; Fabric Loom 1.20.0-alpha.36 (плагин `net.fabricmc.fabric-loom`, зависимости через `implementation`, не `modImplementation`).
- Java 25 (toolchain), `options.release = 25`.
- Core: `net.p3pp3rf1y:sophisticatedcore:26.2-1.5.42` (локальный Maven).
- Конфиги: `maven.modrinth:forge-config-api-port:rSd3GiG8` (ForgeConfigAPIPort 26.2.1): даёт настоящий NeoForge `ModConfigSpec` на Fabric. Это обязательная зависимость мода (в модпаке игрока уже есть jar).
- Энергия: `teamreborn:energy:5.0.0` (Reborn Energy `EnergyStorage`).
- Слот спины: Trinkets Updated от Patbox, `eu.pb4:trinkets:4.1.1+26.2` (Maven https://maven.nucleoid.xyz/; mod id `trinkets_updated` провайдит `trinkets`; пакеты `eu.pb4.trinkets.*`, а не `dev.emi`). Необязателен в рантайме (compat подгружается только если мод есть).
- JEI: compile `mezz.jei:jei-26.2-{common-api,fabric-api,common}:30.48.0.244` (blamejared, `transitive=false`), runtime для dev `maven.modrinth:jei:j62WSkzi` + `maven.modrinth:mezzconfig:635tQHQK`. На Fabric плагин JEI находится через ключ `jei_mod_plugin` в fabric.mod.json (одной аннотации @JeiPlugin мало).
- EMI: официальный EMI остановился на 1.21.1. Для 26.x есть сообщественный форк "EMI - Port Forward": `maven.modrinth:pf-emi:rQST5TGI` (2.0.0+26.2 fabric), API тот же `dev.emi.emi.api`. REI НЕ нужен (решение владельца).
- Тесты: JUnit 5.13.4, Mockito 5.20, night-config toml (для ForgeConfigAPIPort в юнит-тестах Core).
Список модов владельца лежит у него на Mac (папка mods): среди них Trinkets, ForgeConfigAPIPort, JEI, mezz_config, PF-EMI, Jade, Inventory Essentials, Item Scroller, Mouse Tweaks, Sorted, Travelers Backpack (конфликты слота спины не проверялись).

---------------------------------------------------------------------------------------------------

## 4. Что такое Core и как устроен код

Sophisticated Backpacks не самостоятелен: из 243 java-файлов 136 импортируют Core. В Core лежит: инвентарь (`inventory/`), меню и слоты (`common/gui/`), экраны и виджеты (`client/`), система апгрейдов (`upgrades/`, 189 файлов), настройки (`settings/`), linked storage, сеть (`network/`), рецепты (`crafting/`), рендер-данные (`renderdata/`), compat (`compat/`). Backpacks поверх него: предмет/блок/блок-энтити рюкзака (`backpack/`), свои апгрейды (`upgrades/`: inception, mobcatcher, deposit, restock, refill, toolswapper, everlasting, smithing, anvil), рендер (`client/render/`), сеть, команды, регистрации (`init/`).
Основа слотовой модели (мой дизайн в Core):
- `net.p3pp3rf1y.sophisticatedcore.inventory.IIndexedItemHandler` (extends Fabric `SlottedStorage<ItemVariant>`): индексный API слота (getResource/getAmountAsLong/getCapacityAsLong/isValid/insert/extract/set). Это замена NeoForge `ResourceHandler`+`IndexModifier`.
- `ItemStacksResourceHandler` (реализация) + `SnapshotJournal` (откат транзакций через `SnapshotParticipant`). КРИТИЧНО: без журнала снимков любой abort транзакции даёт дюпы/потери предметов. Есть gametest на откат.
- `common/gui/StackCopySlot` и `SlotSuppliedHandler`: слоты меню над хранилищем (локальный порт NeoForge `StackCopySlot`).
- `StorageContainerMenuBase` (2000+ строк) = меню; `StorageScreenBase` = экран.
- Число слотов рюкзака хранится в компоненте предмета `NUMBER_OF_INVENTORY_SLOTS` и меняется `BackpackWrapper.setSlotNumbers(slots, upgradeSlots)`; тиры меняются рецептом `BackpackUpgradeRecipe`.
- Стек-апгрейд (множитель стека) в Core `upgrades/stack/`.

---------------------------------------------------------------------------------------------------

## 5. Принятые решения (кратко; полностью в DECISIONS.md)

- Java, не Kotlin (автоконвертер JetBrains только в IntelliJ, теряется merge с апстримом, миксины на Kotlin неудобны).
- Fabric Transfer как база слотов; откат транзакций обязателен.
- Официальные маппинги; Class Tweaker вместо Access Transformer (файлы `src/main/resources/sophisticatedcore.classtweaker` и `sophisticatedbackpacks.classtweaker`, формат `classTweaker v1 official`; поля требуют дескрипторов: см. `docs/handoff/tools/at2ct.py`, он берёт дескрипторы через javap из jar Minecraft `~/.gradle/caches/fabric-loom/minecraftMaven/net/minecraft/minecraft-merged-deobf/26.2/minecraft-merged-deobf-26.2.jar`).
- Конфиги: ForgeConfigAPIPort (оригинальный код Config.java вернули почти как есть).
- Энергия: Reborn Energy. Слот спины: Trinkets. Recipe viewers: JEI и EMI (PF-EMI), без REI.
- Multiloader (M4): `common/` + тонкие адаптеры `fabric/` и `neoforge/`, флаг `-Ploader=fabric|neoforge`. Планировать так: платформенный фасад `Platform` через `ServiceLoader`, свои интерфейсы Transfer в common (ItemStorage/FluidStorage/Transaction), NeoForge-версию брать из git-истории оригинала. Пагинацию (M6) писать уже в common.
- Динамический лимит слотов: `maxSlots = min(жёсткий лимит конфига, количество зарегистрированных предметов)`, считать после заморозки реестров (SERVER_STARTING); уже сохранённые рюкзаки не обрезать при уменьшении лимита.
- Баланс: ступенчатые апгрейды вместимости (+27, +108, +432 ...) с растущей стоимостью, а не один дорогой крафт.
- Датагенерация ОТКЛЮЧЕНА: пакеты `data/` в обоих репо исключены из сборки (`sourceSets.main.java.exclude` в build.gradle), а сгенерированные ресурсы лежат в `src/generated/resources/` (подключены как srcDir) и правятся ВРУЧНУЮ. Если оживлять datagen, он обязан выдавать `fabric:type` в блокстейтах, `fabric:load_conditions` в рецептах (не `neoforge:conditions`).

---------------------------------------------------------------------------------------------------

## 6. Что сделано по этапам

M0 Core компилируется: каркас Loom, перенос сети (PayloadTypeRegistry + ServerPlayNetworking/ClientPlayNetworking), регистраций (хелпер `init/ModRegistration`: eager `Registry.register`, поля остаются `Supplier<...>` с `.get()`), событий (Fabric API callbacks), слотовой модели, жидкостей (FluidStack -> `ResourceAmount<FluidVariant>`, капли: 1 ведро = 81000), условий рецептов (NeoForge ICondition -> Fabric `ResourceCondition`), клиентских экранов под API 26.2 (классtweaker для приватных полей), JEI-слоя.
M1 Core запускается: точки входа (`SophisticatedCoreFabric`, `client/SophisticatedCoreFabricClient`), клиентские классы убраны из payload-ов (иначе сервер падает `Cannot load class net.minecraft.client...`: клиентские обработчики в `client/network/ClientPayloadHandlers` и `ClientPayloadReceivers`), модель `ender_linker_bound` зарегистрирована через `ConditionalItemModelProperties.ID_MAPPER` (поле открыто classtweaker-ом).
M2 Backpacks на Fabric: каркас, порт пакетов агентами (entrypoints/init/network/mixin; backpack/; upgrades/; client/common/util/api/settings; registry/command/crafting/compat), блокстейты/модели (ключ загрузчика на Fabric `fabric:type`, не `loader`/`type`), 7 миксинов на хуки без событий Fabric (подбор предметов `ItemEntity#playerTouch`, `Mob#finalizeSpawn`, дропы `dropAllDeathLoot`, `Creeper#explodeCreeper`, `ResultSlot#checkTakeAchievements`, клиентские `LivingEntityRenderer#extractRenderState` и `ClientPacketListener#handleBlockEntityData`), слот спины Trinkets (`compat/trinkets/TrinketsCompat`, тег `data/trinkets/tags/item/chest/back.json` с шестью рюкзаками), лут: `loot/CopyBackpackDataFunction` и `BackpackLootEnabledCondition` перенесены из `data/` в собираемый пакет `loot/` и зарегистрированы (без них блок рюкзака терял содержимое при разрушении: все 6 лут-таблиц блоков не разбирались).
M3 паритет: конфиги на диск (оба репо), XP-жидкость в Core (`fluid/XpFluid`, ведро, рендер, XP-насос), энергия (аккумулятор, Inception, `EnergyStorage.SIDED` на блоке, `EnergyStorage.ITEM` на предметах), JEI в рантайме + EMI (PF-EMI), условия рецептов конвертированы скриптом (154 JSON, `neoforge:conditions` -> `fabric:load_conditions`; `sophisticatedcore:item_enabled` уже регистрируется как ResourceCondition), инжект лута в сундуки через `LootTableEvents.MODIFY` (`loot/ChestLootInjection`, 9 таблиц), реализовано размещение жидкости помпой в мир (`PumpUpgradeWrapper.tryPlaceFluid`), клиентский gametest со скриншотами.

---------------------------------------------------------------------------------------------------

## 7. Главные знания и грабли (экономят время)

1. Fabric: блокстейт-тип и модельный загрузчик читаются по ключу `fabric:type`. С NeoForge-ключом блок молча НЕ рисуется (vanilla `SingleVariant`) и это не ловится ни компиляцией, ни серверными тестами: нашли только по скриншоту.
2. Контекст отображения для надетого рюкзака: NeoForge-расширение enum `SOPHISTICATEDBACKPACKS_WORN` недоступно. Временно использован `ItemDisplayContext.HEAD` (рюкзак рисовался шапкой), потом заменён на `ON_SHELF` в `client/render/BackpackBlockModel.WORN` (у моделей для него нет трансформа). Положение задают смещения в `BackpackLayerRenderer`.
3. Payload-классы НЕ должны ссылаться на клиентские классы (`net.minecraft.client.*`, `ClientPlayNetworking`, `Minecraft`, `LocalPlayer`): `X.TYPE` инициализирует класс на сервере и тот падает. Клиентская логика только в `client/`.
4. В 26.2 нет `Slot.getSlotIndex()` (теперь `getContainerSlot()`), нет `Slot.isSameInventory` (оставлено простым методом), `Slot.x/y` final (в classtweaker `mutable`), `doClick` public.
5. Fabric Transfer: вложенные транзакции. Нельзя открывать `Transaction.openOuter()` внутри колбэка закрытия внешней (ошибка `An outer transaction is already active`). Так была сломана вся вставка/извлечение через Storage предмета рюкзака (`BackpackWrapper.ItemAccessStackExchange`); исправлено: обмен стека идёт внутри транзакции вызывающего.
6. `ModCoreDataComponents.X` и подобные поля это `Supplier<DataComponentType<T>>`: всегда `stack.get(X.get())`.
7. Порты событий: NeoForge `PlayerEvent.ItemCraftedEvent`, `LivingDropsEvent`, `EntityMobGriefingEvent`, `FinalizeSpawnEvent`, `ItemEntityPickupEvent.Pre` не имеют аналогов в Fabric API: сделаны миксины, вызывающие публичные статические обработчики (`CommonEventHandler.onItemPickup/onLivingSpecialSpawn/onLivingDrops/onEntityMobGriefing/onBackpackCrafted`). Обработчик дропов добавляет только дроп самого рюкзака, не может менять ваниль-лут.
8. Fabric не умеет клавиши с модификаторами (ALT+Z/ALT+X): клавиши по умолчанию не назначены.
9. Условия рецептов Fabric читает по ключу `fabric:load_conditions` и формату `{"condition": "<type>", ...}` (не `type`); `fabric:or` с `values`, `fabric:all_mods_loaded` с `values: [modid]`.
10. Меню: типы меню `ExtendedMenuType<_, byte[]>`; открывай меню через `init/MenuOpeningHelper.openMenu(...)`, не `player.openMenu(provider, buf -> ...)`.
11. NeoForge глобальные лут-модификаторы (`loot_modifiers/*.json`) удалены; Fabric-замена `loot/ChestLootInjection`. Условие `loot_enabled` берёт `Config.COMMON.chestLootEnabled`.
12. Тег `c:experience` ссылался на жидкость `sophisticatedcore:xp_still`; теперь жидкость зарегистрирована и запись обязательная.
13. Скрытые подводные камни среды: параллельные Gradle-запуски ждут блокировку друг друга; два запуска сервера блокируют world/session.lock; JEI/EMI/Trinkets/Reborn Energy подтягиваются из Modrinth/Nucleoid Maven только если сеть доступна.
14. Размещение жидкости помпой в мир (`tryPlaceFluid`) раньше было заглушкой `false`: теперь реализовано по образцу `BucketItem.emptyContents`; не покрыты ветки лавы, испарения в Незере, `LiquidBlockContainer`.

---------------------------------------------------------------------------------------------------

## 8. Проверка: что реально проверено и что нет

Проверено автоматически (Backpacks `runGameTest`; на момент документа ожидаемо 9 исходных + 12 жидкостных + тесты апгрейдов/лута, смотри свежий прогон):
- регистрация предмета рюкзака, число слотов; вставка/извлечение через `ItemStorage.ITEM` с коммитом и ОТКАТОМ; блок рюкзака даёт `ItemStorage.SIDED`; кодек предмета (сохранение содержимого); энергия (вставка/откат/извлечение, отсутствие хранилища без батареи); жидкости (ёмкость в каплях, ведро воды и XP в обе стороны, помпа забирает/ставит источник, откат, кодек).
Проверено глазами по скриншотам клиентского gametest: инвентарь с иконками рюкзаков, GUI "Backpack" (27 слотов, предметы со счётчиками, кнопки поиска/сортировки/настроек, панель апгрейдов), GUI железного рюкзака (54 слота), поставленные блоки рюкзаков (ремни, клапаны, текстуры), рюкзак на спине на уровне торса при слоте груди.
Проверено запуском: выделенный сервер и клиент (headless) грузятся без ошибок мода; JEI и EMI плагины Core и Backpacks регистрируются без исключений.
НЕ проверено: игра руками; перенос ингредиентов кнопкой "+" в JEI/EMI (обработчики регистрируются, поведение не тестировалось); экипировка рюкзака в слот Trinkets (тест экипирует в слот груди, не в trinket-слот); батарея (тик передачи) и UI слота батареи; XP-насос; большинство апгрейдов; рендер жидкости в баке и вёдер (только компиляция); совместимость с Travelers Backpack, Jade, Inventory Essentials, Item Scroller, Mouse Tweaks, Sorted; производительность.

---------------------------------------------------------------------------------------------------

## 9. Известные дефекты и недоделки (приоритетный список для M3)

Функциональные пробелы (оригинальное поведение утеряно):
1. Everlasting-апгрейд неполон: нет хуков `IItemExtension#hasCustomEntity/createEntity` (особая сущность предмета), `IBlockExtension#getExplosionResistance`, `canEntityDestroy` (защита от визера/дракона). Нужны миксины.
2. `shouldCauseReequipAnimation`, `onDroppedByPlayer`, `makesPiglinsNeutral` (золото/рюкзак нейтрализует пиглинов), `getEquipmentSlot`: нет хуков.
3. `Item#getMaxStackSize(ItemStack)` и `onItemUseFirst` в Ender Linker: убраны `@Override`, поведение не подключено (нужно управлять размером стека через компонент `MAX_STACK_SIZE`, использование блока через `UseBlockCallback`).
4. `handleBlockPick` (pick block по рюкзаку) не подключён (серверный `PlayerPickItemEvents` Fabric).
5. Рецепты с `HoldingRecipeOutput`: условия `ItemEnabledCondition(result)` больше не навешиваются при генерации (датагенерация выключена; в готовых JSON условия уже есть).
6. Миграция жидкостей мБ -> капли для СТАРЫХ сохранений не сделана (формат NeoForge FluidStack `{id, amount}` отличается от нового; в Fabric-версии старых данных нет).
7. Таблица toolswapper приближена к ваниль-таблицам (ItemAbility/IShearable нет в Fabric).
8. Тег `CAPTURING_NOT_SUPPORTED` у mobcatcher теперь `c:capturing_not_supported`.
9. Компонентные ингредиенты (`DataComponentIngredient`, `CompoundIngredient`): сейчас совпадение по предмету, не по компонентам (Core `ComponentIngredients`).
10. Подсветка блоков (`THICK_HIGHLIGHT_PIPELINE`), PIP-превью в вкладке отображения предмета, оттенок жидкости в баке (используется оттенок блока), fluid ghost targets для фильтров помпы в JEI/EMI: TODO.
11. Предупреждения моделей `Missing texture references ... particle` у блоков рюкзака (нет текстуры частиц): косметика.
12. Исключены из сборки (compat): Core `compat/{accessories,chipped,craftingtweaks,create,curios,ftbchunks,inventorysorter,iris,itemborders,mousetweaks,openpartiesandclaims,reliquary,sawmill,trashslot}` и `mixin/create`; Backpacks `compat/{botania,chipped,curios,sawmill,trashslot}`; REI. Это M7.
13. Датагенерация (`data/`) выключена, код там ещё NeoForge-овый (`GatherDataEvent`, `GlobalLootModifierProvider`, `DynamicFluidContainerModel`, ...).
14. `CompatRegistry.initCompats()` Core выполняется до регистраций Backpacks: когда включишь compat, возможно понадобится поздняя регистрация.
Всего маркеров `TODO(port)`: Backpacks 30, Core 77. `grep -rn 'TODO(port)' src/main/java` даёт полный список с пояснениями (каждый начинается с названия NeoForge-механизма).

Незавершённые на момент передачи задачи агентов (см. раздел 12): тесты апгрейдов (в т.ч. три падающих теста: магнит, фильтр, feeding: возможно реальные баги порта), портирование юнит-тестов и тест лута/дропа блока.

---------------------------------------------------------------------------------------------------

## 10. Что делать дальше (по порядку)

### 10.1 Добить M3
- Разобрать падающие gametests апгрейдов (магнит, фильтр, feeding): решить, баг порта или ошибка теста; чинить код в Core `upgrades/**` / Backpacks `upgrades/**`.
- Юнит-тесты: добиться `./gradlew test` в обоих репо.
- Everlasting, пиглины, dynamic stack size Ender Linker и другое из раздела 9 (миксины).
- Проверить "+" перенос ингредиентов в JEI и EMI (если возможно клиентским gametest-ом).
- Проверить экипировку в Trinkets-слот (gametest: `TrinketsApi` attachment, затем скриншот на спине) и конфликт с Travelers Backpack.
- Перегенерировать датагенерацию НЕ нужно для паритета.

### 10.2 M4: common + модули загрузчиков + флаг -Ploader
План: структура `common/`, `fabric/`, `neoforge/`; флаг `-Ploader=fabric|neoforge` включает нужный подпроект. В `common` НИЧЕГО из `net.fabricmc.*` и `net.neoforged.*`. Платформенные штуки за интерфейсами: Registries, Events, Network, Transfer (ItemStorage/FluidStorage/Transaction: свои тонкие интерфейсы), ClientHooks, Compat, Config. Сначала выпиши список мест, где сейчас импортируется `net.fabricmc` (Fabric-адаптер почти готов, это и есть список), NeoForge-реализации бери из git-истории оригинала (`f57a153`, `feaf6979`). Транзакции NeoForge Transfer 26.x очень похожи на Fabric (оба построены на тех же идеях), так что адаптеры тонкие. Пагинацию (M6) пиши уже в common, поэтому M4 раньше M5/M6.

### 10.3 M5: новое хранилище и динамический лимит
- Разреженное хранение (индекс -> стек, пустые не пишутся), словарь предметов рюкзака, данные вне предмета (по UUID, как сейчас `BackpackStorage`), грязные страницы.
- Сеть: клиенту уходит только текущая страница + сводка (предмет -> количество) для поиска; дальше дельты слотов видимой страницы. Лимиты пакетов Fabric: полную синхронизацию тысяч слотов слать нельзя.
- Индекс "предмет -> слоты" для апгрейдов (магнит, фильтры, restock, refill, deposit): иначе перебор 10 000 слотов за тик; считать только при изменениях (dirty-флаги).
- Динамический лимит слотов, см. раздел 5.

### 10.4 M6: пагинация, поиск, вместимость
- Окно из N слотов (например 9x6) в `StorageContainerMenuBase`: индекс слота окна + страница * размер окна = глобальный индекс в `IIndexedItemHandler`; переключение страницы на сервере шлёт один снимок страницы.
- UI: стрелки и надпись "Стр. 3 / 20", колесо мыши, Shift+колесо = на 10 страниц; поле поиска над сеткой, фильтрует по ВСЕМ страницам и показывает результаты как виртуальную страницу; необязательно: именованные вкладки, мини-карта страниц. Скролл в стиле AE2 лучше отложить (ломает совместимость с JEI/EMI/Inventory Essentials/Item Scroller).
- Capacity-апгрейд: предмет, который увеличивает `NUMBER_OF_INVENTORY_SLOTS` (ступени +27, +108, +432, ...) до `maxSlots`; рецепты ступеней вынести в датапак и конфиг. Stack-апгрейд (Core `upgrades/stack/`): проверить потолок множителя (хранить количество как `int`/`long`, не `byte`; сеть VarInt) и сокращённое отображение чисел (`1.2M`).
- Тесты: gametests на пагинацию, переключение страниц и поиск; клиентский gametest со скриншотами.

### 10.5 M7, M8
См. ROADMAP.md (Create/Create Integration, Jade, Travelers Backpack, Mouse Tweaks, Item Scroller, Sorted, остальные compat; CI, публикация, процесс подтягивания апстрима P3pp3rF1y).

---------------------------------------------------------------------------------------------------

## 11. Как мы работали (метод, подводные камни, рекомендации слабой модели)

- Метод "SDD" (subagent-driven development), по просьбе владельца: механическую работу раздавать субагентам с непересекающимися зонами файлов (папки/пакеты), общую инструкцию писать в файл (см. `docs/handoff/agent-briefs/`), каждому агенту требовать итоговый отчёт на 10-15 строк: изменённые файлы, оставшиеся TODO, изменения общих сигнатур. Задачи вести через инструмент Tasks. После отчёта агента ВСЕГДА проверять самому (компиляция, gametests, сервер): отчёты агентов дважды содержали неточности (например "EMI для 26.x не существует": он существует как PF-EMI; "тесты проходят" при том, что часть не запускалась).
- Агентам на Haiku (low) годится только механика (замена импортов, JSON-конвертация). Слотовая модель, транзакции, рендер: Sonnet и выше, лучше самому.
- Лимит использования: при пяти параллельных агентах Sonnet два раза упёрлись в 5-часовой лимит (все агенты падают с 429; их работа сохраняется). Возобновление: когда владелец пишет "continue"/"продолжим", отправь каждому агенту `SendMessage` (по `agentId`), он продолжит с места остановки. Не запускай больше 3-4 агентов одновременно.
- Агенты не должны править файлы друг друга; `build.gradle` правят только точечными заменами; публикацию Core и запуск Gradle в одном каталоге делают по очереди (Gradle сам ждёт блокировку).
- Скриншоты (`runClientGameTest` + чтение PNG) оказались самым ценным инструментом: нашли невидимые блоки и рюкзак-шапку, которые не видели тесты и компиляция. Для любой визуальной правки делай скриншот и смотри.
- Не доверяй "компилируется = работает": проверяй запуск и поведение.
- Права и этика: EULA Mojang принимает ТОЛЬКО владелец (он написал "eula=true, принимаю"; без этого я не создавал `run/eula.txt`). Доступ к его Mac (`Projects`) запрашивается карточкой подтверждения; Trinkets jar в итоге скачан с Modrinth, на Mac ничего не менялось.
- Хук "commit and push" на Stop: коммить и пушь в `claude/youthful-davinci-r2hq2e` и Core `26.2`.

---------------------------------------------------------------------------------------------------

## 12. Состояние на момент передачи (заполняется при завершении агентов)

Агенты, которые работали в момент остановки:
- gametests апгрейдов (`BackpackUpgradeGameTests.java`): в процессе; последний известный прогон: 35 тестов всего, 3 падали (магнит pulls/filter, feeding).
- юнит-тесты + тест лута (`BackpackLootGameTests.java`, юнит-тесты в `src/test`): в процессе.
Завершены: конфиги, XP-жидкость, энергия, JEI/EMI, клиентский gametest, жидкостные gametests (12 тестов, все проходят; реализована помпа в мир).
(Ниже будет дописан итог после завершения этих двух агентов: смотри последний раздел "Итог финализации".)
