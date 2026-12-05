# HANDOFF.md — ПРОЧИТАЙ ЦЕЛИКОМ И ВЫПОЛНЯЙ

Этот файл — самодостаточное задание. Тебе дали только команду "read HANDOFF.md and do it". Всё нужное здесь: кто ты, что делать, в каком порядке, какими командами, как проверять, чего не делать. Внизу приложения со справочниками. Не пропускай разделы 1-4: они защищают от самых дорогих ошибок.

Владелец проекта: Nikki (GitHub: mitsuki-kagamin). Общайся по-русски, кратко и по делу. Пишет неформально; длинные отчёты не любит, любит факты ("что сделано, что проверено, что осталось").

---------------------------------------------------------------------------------------------------

## 0. ЗАДАНИЕ

Ты продолжаешь портирование мода Sophisticated Backpacks (и его библиотеки Sophisticated Core) с NeoForge на Fabric для Minecraft 26.2, а затем добавляешь новые фичи. Предыдущая модель (Claude Sonnet 5.5) довела проект до рабочего состояния; ты завершаешь работу.

Итоговая цель владельца (по порядку этапов из ROADMAP.md):
- M3: паритет с оригиналом (почти готов, остались хвосты, раздел 5.A).
- M4: общий код для NeoForge и Fabric, переключение загрузчика флагом сборки (раздел 5.B).
- M5: новое экономичное хранилище и динамический лимит слотов рюкзака (до числа всех зарегистрированных предметов в игре) (раздел 5.C).
- M6: пагинация внутри огромных рюкзаков, поиск по всем страницам, апгрейды "вместимость" (больше слотов) и стек-апгрейды (миллионы предметов в слоте) (раздел 5.D).
- M7, M8: остальные compat-моды, релиз (раздел 5.E).
Работай строго по порядку: A, потом B, C, D, E. Не перепрыгивай: каждый этап опирается на предыдущий.

Что считается "готово" для каждого пункта: код собирается, ВСЕ тесты проходят (раздел 3), и для всего визуального есть скриншот, на который ты посмотрел глазами. Компиляции недостаточно: прошлая сессия дважды находила ошибки, которых не видели ни компилятор, ни серверные тесты (невидимые блоки, рюкзак шапкой на голове).

---------------------------------------------------------------------------------------------------

## 1. ПРАВИЛА (нарушать нельзя)

1. EULA Mojang принимает только владелец. Не создавай `eula.txt` с `eula=true` сам: сначала спроси владельца ("принимаешь EULA?"). Прошлая сессия сделала это только после его явного "eula=true, принимаю". Если владелец уже разрешил в этой сессии, делай. Для gametests EULA включена конфигом Loom (`eula = true` в `fabricApi.configureTests`), для `runServer` нужен `run/eula.txt`.
2. Пушь только в рабочие ветки: Backpacks: `claude/youthful-davinci-r2hq2e`; Core: `26.2`. В другие ветки без прямого разрешения владельца не пушь. Не делай force-push, не переписывай историю.
3. Не коммить секреты, файлы `run/`, `build/`, `.gradle/`, `libs/` с большими бинарниками.
4. Не принимай слова субагентов (если у тебя они есть) на веру: после каждого отчёта сам запускай сборку и тесты. Отчёты прошлых агентов содержали неточности.
5. Не удаляй и не "чини" тест, чтобы он позеленел. Падающий тест = либо баг в коде (чини код), либо ошибка теста (объясни почему и поправь осмысленно).
6. Не нарушай поведение оригинала: цель порта "то же самое, что на NeoForge". Оригинальный код смотри в git-истории (раздел 2.2). Любое отклонение запиши в комментарий `// TODO(port): ...` или в этот документ.
7. Что требует решения владельца, не решай сам: платные/внешние сервисы, публикация на CurseForge/Modrinth, принятие лицензий, слияние PR (никогда не мерджи и не одобряй PR сам), изменение игровой механики сверх описанного в разделе 5.
8. Доступ к компьютеру владельца (Mac) запрашивается карточкой подтверждения; без нужды не запрашивай. Ничего на его машине не меняй.
9. Каждый раз, когда хук/окружение просит "commit and push" — делай `git add -A && git commit && git push` в рабочую ветку (раздел 6).
10. Работай маленькими шагами и проверяй каждый. Лучше 10 маленьких коммитов с зелёными тестами, чем один огромный.

---------------------------------------------------------------------------------------------------

## 2. ШАГ 1: ВОССТАНОВИ СРЕДУ (контейнер временный; всё, что ниже, надо проделать заново)

### 2.1 Проверь, что уже есть
```bash
ls /opt/jdk25/bin/java /home/user/SophisticatedBackpacks-but-on-Fabric /home/user/sophisticatedcore-but-on-fabric 2>&1
ls ~/.m2/repository/net/p3pp3rf1y/sophisticatedcore/ 2>&1
```
Если что-то из этого отсутствует — делай 2.2-2.4.

### 2.2 Клонируй репозитории (оба с GitHub владельца)
```bash
cd /home/user
git clone https://github.com/mitsuki-kagamin/SophisticatedBackpacks-but-on-Fabric
git clone https://github.com/mitsuki-kagamin/sophisticatedcore-but-on-fabric
cd /home/user/SophisticatedBackpacks-but-on-Fabric && git checkout claude/youthful-davinci-r2hq2e && git pull
cd /home/user/sophisticatedcore-but-on-fabric && git checkout 26.2 && git pull
```
Если клон шалит (большие репозитории, прокси), делай `git clone --depth 1 -b <ветка> <url>` и подтягивай историю по нужде: `git fetch --depth=1000 origin <ветка>`.
Оригинальный (NeoForge) код для сравнения:
- Backpacks: коммит `feaf6979` (последний NeoForge-коммит ветки 26.2): `git show feaf6979:путь/к/файлу`. Нужна глубина истории: `git fetch --depth=2000 origin 26.2`.
- Core: коммит `f57a153`: `git show f57a153:путь/к/файлу` (в клоне Core).
Для M4 (NeoForge-реализации) этот код и нужен.

### 2.3 Поставь JDK 25 (в системе только 21; Minecraft 26.2 требует 25)
```bash
mkdir -p /opt/jdk25 && cd /opt/jdk25 && \
curl -sL --max-time 400 -o jdk.tgz "https://api.adoptium.net/v3/binary/latest/25/ga/linux/x64/jdk/hotspot/normal/eclipse" && \
tar xzf jdk.tgz --strip-components=1 && rm jdk.tgz && ./bin/java -version
```
ВСЕГДА запускай Gradle так: `JAVA_HOME=/opt/jdk25 ./gradlew --no-daemon <задача>`.
Gradle wrapper уже 9.9.0 (Loom 1.20.0-alpha.36 требует >= 9.9). Если сеть блокирует что-то, прочитай `/root/.ccr/README.md` (инструкции по прокси); TLS-проверку НЕ отключай.

### 2.4 Опубликуй Core в локальный Maven (Backpacks берёт его оттуда)
```bash
cd /home/user/sophisticatedcore-but-on-fabric
JAVA_HOME=/opt/jdk25 ./gradlew --no-daemon publishToMavenLocal --rerun-tasks --no-build-cache -q
ls ~/.m2/repository/net/p3pp3rf1y/sophisticatedcore/26.2-1.5.42/
```
Правило: после ЛЮБОЙ правки в Core повторяй эту публикацию (с `--rerun-tasks --no-build-cache`!), иначе Backpacks соберётся против устаревшего jar. Симптом застарелого jar: "cannot find symbol"/"incompatible types" на классах Core, которые ты только что исправил.

### 2.5 Дисплей и EULA для запусков
- Клиент запускается headless: `xvfb-run -a ./gradlew ...` (xvfb установлен в контейнере: `/usr/bin/xvfb-run`).
- Для `runServer` создай (после разрешения владельца, правило 1) `run/eula.txt` с `eula=true` и `run/server.properties` с `online-mode=false`, `spawn-protection=0`, `max-tick-time=-1`. Не добавляй `level-type=flat` (в 26.2 нужен generator-settings, даст ошибку "No key layers").

---------------------------------------------------------------------------------------------------

## 3. ШАГ 2: ПРОВЕРЬ БАЗОВОЕ СОСТОЯНИЕ (до того как менять что-либо)

Выполни по очереди (каждая команда в каталоге Backpacks; ожидаемый результат указан):
```bash
cd /home/user/SophisticatedBackpacks-but-on-Fabric
JAVA_HOME=/opt/jdk25 ./gradlew --no-daemon compileJava -q          # ничего не печатает при успехе
JAVA_HOME=/opt/jdk25 ./gradlew --no-daemon runGameTest 2>&1 | grep -E "required tests|BUILD|FAILED"   # "All N required tests passed", BUILD SUCCESSFUL
JAVA_HOME=/opt/jdk25 timeout 200 ./gradlew --no-daemon runServer > /tmp/srv.log 2>&1; grep -nE "Done \(|ERROR" /tmp/srv.log   # "Done (", ни одной ERROR про наши моды
JAVA_HOME=/opt/jdk25 timeout 400 xvfb-run -a ./gradlew --no-daemon runClientGameTest > /tmp/cgt.log 2>&1; ls build/run/clientGameTest/screenshots/   # 7 PNG
```
Открой скриншоты инструментом чтения изображений (Read) и убедись глазами: (1) GUI "Backpack" с предметами, (2) поставленные блоки рюкзака видны, (3) на игроке со спины рюкзак на торсе, голова свободна.
Если базовое состояние красное — сначала почини его (раздел 8 "Диагностика"), и только потом берись за задачи.
Состояние на момент передачи — в конце файла (раздел 11 "ИТОГ ФИНАЛИЗАЦИИ").

Полный набор команд (шпаргалка):
| Что | Команда | Что искать |
|---|---|---|
| Компиляция | `JAVA_HOME=/opt/jdk25 ./gradlew --no-daemon compileJava -q` | пусто = успех |
| Компиляция, все ошибки | добавь `-I docs/handoff/tools/maxerrs.gradle` | лимит javac снят |
| Серверные gametests | `./gradlew --no-daemon runGameTest` | `All N required tests passed` |
| Клиентский gametest + скриншоты | `xvfb-run -a ./gradlew --no-daemon runClientGameTest` | `build/run/clientGameTest/screenshots/*.png` |
| Сервер | `timeout 200 ./gradlew --no-daemon runServer` | `Done (` |
| Клиент headless | `timeout 300 xvfb-run -a ./gradlew --no-daemon runClient` | нет `ERROR` наших классов |
| Юнит-тесты | `./gradlew --no-daemon test` | `BUILD SUCCESSFUL` |
| Публикация Core | `./gradlew --no-daemon publishToMavenLocal --rerun-tasks --no-build-cache -q` | пусто = успех |
| Все TODO порта | `grep -rn 'TODO(port)' src/main/java` | список недоделок |
| Оригинал файла | `git show feaf6979:путь` (Backpacks), `git show f57a153:путь` (Core) | NeoForge-код |
Шум окружения при клиентских запусках (ИГНОРИРУЙ): ALSA/OpenAL (нет аудио), Realms, "profile key 401", "anisotropic", X11 cursor, "Missing texture references ... particle".

---------------------------------------------------------------------------------------------------

## 4. ЦИКЛ РАБОТЫ НА КАЖДУЮ ЗАДАЧУ

1. Выбери следующую невыполненную задачу из раздела 5. Заведи ей пункт в своём списке дел (если есть инструмент Tasks, используй его; иначе веди список в ответах).
2. Прочитай оригинал: `git show feaf6979:...` / `f57a153:...` для соответствующего файла, и текущий Fabric-код. Прочитай приложение A (таблица NeoForge -> Fabric) и B (особенности нашего Core).
3. Сначала напиши тест, который падает (gametest, шаблон в приложении E) либо сформулируй визуальную проверку (клиентский gametest, приложение F).
4. Реши задачу минимальным изменением. Не рефактори чужое.
5. Скомпилируй -> тесты -> сервер -> (если визуально) скриншот и посмотри его.
6. Если менял Core: опубликуй Core (2.4) и перепроверь Backpacks.
7. Закоммить и запушь (раздел 6). Обнови чекбокс в `ROADMAP.md` и короткую заметку в разделе 11 этого файла.
8. Если застрял >30 минут на одной проблеме: запиши подробное описание (что пробовал, логи) в раздел 11 и переходи к следующей задаче, а владельцу сообщи кратко.

Если у тебя есть возможность запускать субагентов: раздавай им механическую работу с непересекающимися зонами файлов, давай им инструкции из приложений A-C, не запускай больше 3-4 одновременно (были лимиты использования), и проверяй их результаты сам. Если субагентов нет, делай всё сам по циклу выше.

---------------------------------------------------------------------------------------------------

## 5. ОЧЕРЕДЬ ЗАДАЧ

### 5.A Добить M3 (паритет)

A1. Тесты апгрейдов (`src/gametest/java/.../gametest/BackpackUpgradeGameTests.java`): СДЕЛАНО, 18 тестов зелёные (pickup, magnet, filter, deposit, restock, refill, void, feeding, compacting). Они нашли реальный баг Core: feeding-апгрейд никого не кормил, потому что `ItemStack.use(...)` на 26.2 возвращает объект `Success`, а код сравнивал `== InteractionResult.CONSUME` (исправлено на `.consumesAction()` в `FeedingUpgradeWrapper`). НЕ покрыты (нельзя headless, работают только через меню или клиентские события): crafting, stonecutter, smelting (cooking), jukebox, toolswapper, anvil, smithing. Их проверяй клиентским gametest-ом со скриншотами, если хватит сил, либо опиши владельцу, что проверить руками. Особенности тестов (запомни, чтобы не наступать): `makeMockServerPlayerInLevel` создаёт игрока в (0,0,0) в незагруженном чанке, поэтому сначала телепортируй игрока в структуру теста; мок-игрок в креативе, а креатив не тратит еду (для feeding ставь выживание); магнит имеет общий статический кулдаун (сбрасывай `MagnetUpgradeWrapper.onWorldUnload()`); базовый компактор сжимает только обратимые рецепты (`setCompactNonUncraftable(true)`); `InventoryStorage` в Fabric Transfer 26.2 отсутствует: для контейнеров используй поставленный сундук и `ItemStorage.SIDED`.
A2. Юнит-тесты оригинала (`src/test/java`): сделать `./gradlew test` зелёным в обоих репозиториях. Старые тесты используют NeoForge-типы (ResourceHandler, EnergyHandler, ModConfigSpec). Портируй на Fabric-типы; тесты, требующие запущенной игры, перенеси в gametest или удали с пояснением. Для тестов, обращающихся к реестрам Minecraft: `SharedConstants.tryDetectVersion(); Bootstrap.bootStrap();` в `@BeforeAll`.
A3. Лут: gametest `BackpackLootGameTests` — (а) при `Config.COMMON.chestLootEnabled=true` из `minecraft:chests/simple_dungeon` и `nether_bridge` при многократной генерации выпадают рюкзаки, при false нет; (б) блок рюкзака при разрушении выпадает вместе с содержимым (функция `loot/CopyBackpackDataFunction`).
A4. Хуки оригинала, которых нет в Fabric (миксины или события; см. список `TODO(port)` в Backpacks):
 - Everlasting-апгрейд: `hasCustomEntity/createEntity` (особая сущность предмета, в Fabric через миксин `ItemEntity`/`ItemStack`), `getExplosionResistance`, `canEntityDestroy` (защита блока от визера и дракона), иммунитет предмета к урону/лаве.
 - `makesPiglinsNeutral` (миксин на `PiglinAi.isWearingSafeArmor`), `onDroppedByPlayer`, `shouldCauseReequipAnimation` (клиент), `getMaxStackSize(ItemStack)` у Ender Linker (задавать компонентом `MAX_STACK_SIZE` по состоянию) и `onItemUseFirst` (через `UseBlockCallback`), pick-block по рюкзаку.
 Делай по одному, после каждого gametest или проверка на сервере.
A5. Слот Trinkets: gametest, который экипирует рюкзак в слот `chest/back` через `TrinketsApi` и проверяет `PlayerInventoryProvider` + скриншот на спине (клиентский gametest). Класс `compat/trinkets/TrinketsCompat`.
A6. Recipe viewers: клиентская проверка JEI и EMI (PF-EMI): плагины регистрируются (уже проверено), проверь перенос ингредиентов "+" на рецепте рюкзака (если возможно автоматизировать; иначе опиши владельцу, что проверить руками).
A7. Мелочи: частичная текстура `particle` у блоков (`src/generated/resources/assets/sophisticatedbackpacks/models/block/*.json` добавь `"particle": "<текстура>"` в `textures`), клавиши ALT+Z/X не поддерживаются (оставить), PIP-превью вкладки отображения предмета, оттенок жидкости в баке (см. `TODO(port)` Core).
A8. Когда A1-A7 зелёные: поставь `[x]` у M3 в ROADMAP.md, запушь.

### 5.B M4: общий код + флаг загрузчика (-Ploader=fabric|neoforge)
Идея владельца ("думать как в Расте"): в `common` лежит почти ВСЁ, в модулях загрузчиков минимум адаптеров; интерфейсы-"трейты" (Platform) подставляются на загрузчике. В Java: интерфейсы + `ServiceLoader` + статический фасад `Platform.get()`; не протаскивай дженерики `L: Loader` по всему коду.
Структура:
```
common/      вся логика, компилируется против ванильного Minecraft (без net.fabricmc и net.neoforged)
fabric/      Fabric-адаптер (то, что уже написано)
neoforge/    NeoForge-адаптер (код из git-истории оригинала feaf6979/f57a153)
```
Флаг: в `settings.gradle` читать `-Ploader=fabric|neoforge` и подключать подпроект `:fabric` или `:neoforge` (+ `:common` всегда). По умолчанию `fabric`.
Шаги:
1. Составь список платформенных зависимостей: `grep -rln "net.fabricmc" src/main/java` (это и есть поверхность адаптера) в обоих репо.
2. Введи интерфейсы в `common`: `Platform` (isModLoaded, isClient, configDir), `Registries` (register item/block/menu/data component/recipe serializer/loot type), `Events` (server tick, player join/leave, use block, ...), `Network` (регистрация payload, отправка на сервер/клиент), `Transfer` (свои тонкие интерфейсы `ItemStorage`/`FluidStorage`/`Transaction`, адаптеры оборачивают Fabric Transfer или NeoForge Transfer), `ClientHooks` (экраны, тултипы, клавиши, рендереры), `Config`, `Compat`.
3. Переноси код из Core и Backpacks в `common`, каждый раз заменяя прямые вызовы Fabric на интерфейс; транзакции Fabric Transfer и NeoForge Transfer 26.x очень похожи, адаптеры тонкие.
4. Fabric-модуль = текущий код адаптеров; NeoForge-модуль = оригинал из git, подогнанный под интерфейсы `common`.
5. Тесты: все gametests живут в Fabric-модуле; юнит-тесты логики — в `common`.
Критерий готовности: `./gradlew build -Ploader=fabric` и `-Ploader=neoforge` оба собираются; в `common` нет импортов `net.fabricmc`/`net.neoforged`; gametests Fabric зелёные. Обязательно покажи владельцу структуру до массового переноса файлов (это крупное архитектурное решение).

### 5.C M5: новое хранилище и динамический лимит слотов
Проблема: рюкзак на тысячи слотов нельзя синхронизировать целиком и нельзя хранить плотным списком.
1. Динамический лимит: `maxSlots = min(жёсткий_лимит_из_конфига, количество_зарегистрированных_предметов)`. Считать после заморозки реестров: событие `ServerLifecycleEvents.SERVER_STARTING` (число предметов: `BuiltInRegistries.ITEM.size()`); клиенту лимит отправлять при открытии рюкзака (клиентский реестр может отличаться). Режим в конфиге: `AUTO` или число. Жёсткий потолок для безумных сборок (предлагаю 10240, владелец называл это значение). Уже сохранённые рюкзаки НЕ обрезать, если лимит упал (не терять предметы), но расширять дальше нельзя.
2. Разреженное хранение: сохранять только `индекс -> стек` непустых слотов (в `InventoryHandler`/`ItemStacksResourceHandler`, Core `inventory/`), общий размер отдельно. Словарь предметов рюкзака (id предмета один раз). Содержимое уже хранится вне предмета (`BackpackStorage` по UUID): оставь так. Страницы-"грязные": сохранять только изменённые.
3. Сеть: при открытии слать клиенту только метаданные (число слотов, страниц, лимит) + текущую страницу + сводку для поиска (предмет -> количество); дальше дельты слотов видимой страницы. У пакетов Fabric есть лимиты размера.
4. Индекс "предмет -> слоты" (в `InventoryHandler` уже есть `getTrackedStacks`/`ItemStackKey`, это основа) для апгрейдов (магнит, фильтры, restock, refill, deposit): иначе перебор тысяч слотов каждый тик. Пересчитывать при изменениях (dirty-флаги).
5. Тесты: gametest на рюкзак с 5000 слотами (создание, вставка, сохранение через `ItemStack.CODEC`, откат транзакции, время операций), тест лимита.
Критерий: рюкзак на 10 000 слотов сохраняется/синхронизируется без лагов, откат транзакций по-прежнему работает, лимит считается сам.

### 5.D M6: пагинация, поиск, вместимость
Где что: меню `Core common/gui/StorageContainerMenuBase.java` (слоты хранилища: `addStorageInventorySlots`, `getInventorySlotsSize`, `getNumberOfStorageInventorySlots`, колонки апгрейдов `getColumnsTaken`), экран `Core client/gui/StorageScreenBase.java` (в оригинале уже есть `InventoryScrollPanel` для больших рюкзаков и `StorageBackgroundProperties`/`InventoryLayout`; `getSlotsOnLine()`), рюкзак `Backpacks common/gui/BackpackContainer.java` и `client/gui/BackpackScreen.java`.
1. Пагинация: меню держит окно из N слотов (например 9x6) над глобальным `IIndexedItemHandler`: индекс слота окна + страница * N = глобальный индекс. Переключение страницы выполняется на сервере (пакет `SetPage`), сервер шлёт один снимок страницы. UI: стрелки и подпись "Стр. 3 / 20" под сеткой, колесо мыши (Shift+колесо = 10 страниц). Не ломай совместимость с JEI/EMI (область слотов).
2. Поиск по ВСЕМ страницам: поле над сеткой, запрос идёт на сервер (или по сводке из M5), результат — виртуальная страница. Необязательно: именованные вкладки, мини-карта страниц.
3. Capacity-апгрейд: предмет-апгрейд, увеличивающий число слотов (`NUMBER_OF_INVENTORY_SLOTS` через `BackpackWrapper.setSlotNumbers`, см. `BackpackUpgradeRecipe` как образец рецепта тира). Ступени: +27, +108, +432, ... до `maxSlots` (рецепты в датапаке и конфиге, цена растёт). Сужение запретить или возвращать лишнее игроку.
4. Стек-апгрейд до миллионов в слоте: Core `upgrades/stack/StackUpgradeItem.java` (множитель стека, защита от переполнения `Integer.MAX_VALUE / multiplier`). Проверь: количества хранятся как `int` (потолок 2 147 483 647), сеть шлёт VarInt (не byte), отображение числа в слоте сокращает (`1.2M`, `45K`), совместимость транзакций Fabric (long-количества).
5. Тесты: gametest на переключение страниц, на поиск, на capacity-апгрейд (число слотов растёт, содержимое сохраняется), на стек-апгрейд (1 000 000 в слоте через Storage); клиентский gametest со скриншотами экрана с несколькими страницами. Покажи владельцу скриншоты.
Критерий: фичи работают в игре (серверные и клиентские тесты зелёные, скриншоты проверены).

### 5.E M7, M8
M7 compat: Create и SophisticatedStorageCreateIntegration (репо `mitsuki-kagamin/SophisticatedStorageCreateIntegration-but-on-Fabric`, доступ на чтение, потребует подключения с записью), Jade (тултипы), Travelers Backpack (конфликт слота спины), Mouse Tweaks, Item Scroller, Inventory Essentials, Sorted, остальные из исключённых в `build.gradle` (`sourceSets.main.java.exclude`). По одному: включил -> портировал -> проверил.
M8 релиз: CI (сборка + gametests), версионирование, публикация (Modrinth/CurseForge: ТОЛЬКО с разрешения владельца, правило 7), README, changelog, процедура подтягивания обновлений апстрима (`P3pp3rF1y/SophisticatedBackpacks`, `.../SophisticatedCore`).

---------------------------------------------------------------------------------------------------

## 6. GIT: КАК КОММИТИТЬ И ПУШИТЬ

```bash
cd /home/user/SophisticatedBackpacks-but-on-Fabric
git add -A            # корневые новые файлы игнорируются .gitignore (строка "/*"): их добавляй "git add -f путь"
git commit -m "краткое описание" -m "Co-Authored-By: <модель> <noreply@anthropic.com>"
git push origin claude/youthful-davinci-r2hq2e
cd /home/user/sophisticatedcore-but-on-fabric
git add -A && git commit -m "..." && git -c push.negotiate=true push origin 26.2
```
Если push отклонён: `git fetch origin <ветка> && git merge --no-edit FETCH_HEAD`, затем снова push (не force). Для Backpacks открыт черновой PR #1 (из рабочей ветки в `26.2`); дополнительные PR создавай как черновые. Слияние PR не твоё решение.
Репозитории: Backpacks `mitsuki-kagamin/SophisticatedBackpacks-but-on-Fabric` (рабочая ветка `claude/youthful-davinci-r2hq2e`; ветка `26.2` = оригинал NeoForge на начало работы, коммит feaf6979), Core `mitsuki-kagamin/SophisticatedCore-but-on-Fabric` ветка `26.2` (последний NeoForge-коммит f57a153). `main` в Backpacks заброшена с 2020 года.

---------------------------------------------------------------------------------------------------

## 7. СПРАВОЧНИК: ЧТО ГДЕ ЛЕЖИТ И КАК УСТРОЕНО

### 7.1 Core и Backpacks
Sophisticated Backpacks зависит от Core: из 243 java-файлов Backpacks 136 импортируют Core. Core содержит: инвентарь (`inventory/`), меню и слоты (`common/gui/`), экраны и виджеты (`client/`), апгрейды (`upgrades/`, 189 файлов), настройки, linked storage, сеть, рецепты, рендер-данные, compat. Backpacks содержит: предмет/блок/блок-энтити (`backpack/`), свои апгрейды (inception, mobcatcher, deposit, restock, refill, toolswapper, everlasting, smithing, anvil), рендер (`client/render/`), сеть, команды, регистрации (`init/`).
Корневой пакет Backpacks: `net.p3pp3rf1y.sophisticatedbackpacks`; Core: `net.p3pp3rf1y.sophisticatedcore`. Исходники: `src/main/java/...`; сгенерированные ресурсы (блокстейты, модели, рецепты, лут) лежат в `src/generated/resources/` (подключены как srcDir) и правятся ВРУЧНУЮ (датагенерация выключена); обычные ресурсы в `src/main/resources/`; gametests в `src/gametest/` (отдельный source set Loom); юнит-тесты в `src/test/java`.

### 7.2 Ключевые файлы (пути относительно корня пакета; строки на момент передачи)
Backpacks: `SophisticatedBackpacksFabric.java` (главная точка входа, порядок регистраций), `client/SophisticatedBackpacksFabricClient.java`, `Config.java`, `init/ModItems.java` (530 строк; предметы, апгрейды, компоненты, рецепты, регистрация Storage/Energy), `init/ModBlocks.java`, `init/MenuOpeningHelper.java`, `backpack/BackpackItem.java` (509; `getNumberOfSlots`, `getNumberOfUpgradeSlots` по конфигу тира), `backpack/BackpackBlock.java`, `backpack/BackpackBlockEntity.java`, `backpack/wrapper/BackpackWrapper.java` (1169; обёртка хранилища, компонент `NUMBER_OF_INVENTORY_SLOTS`, `setSlotNumbers`), `common/gui/BackpackContainer.java`, `client/gui/BackpackScreen.java`, `client/render/BackpackBlockModel.java` и `BackpackLayerRenderer.java` (рендер), `crafting/BackpackUpgradeRecipe.java` (рецепт тира), `loot/ChestLootInjection.java`, `loot/CopyBackpackDataFunction.java`, `mixin/*` (хуки), `compat/trinkets/TrinketsCompat.java`, `compat/recipeviewers/{jei,emi}/`.
Core: `SophisticatedCoreFabric.java`, `Config.java`, `init/ModRegistration.java`, `init/ModPayloads.java`, `inventory/IIndexedItemHandler.java` (индексный API слота), `inventory/ItemStacksResourceHandler.java` + `SnapshotJournal.java` (откат транзакций), `inventory/InventoryHandler.java` (853; логика хранилища рюкзака, `getTrackedStacks`), `common/gui/StorageContainerMenuBase.java` (2068; меню), `client/gui/StorageScreenBase.java` (1588; экран), `common/gui/SlotSuppliedHandler.java`, `common/gui/StackCopySlot.java`, `upgrades/UpgradeHandler.java`, `upgrades/stack/StackUpgradeItem.java`, `api/IStorageWrapper.java`, `fluid/XpFluid.java`.

### 7.3 Стек и версии
Minecraft 26.2 (официальные имена Mojang, не обфусцирован, ремаппинга нет); Fabric Loader 0.20.1; Fabric API 0.161.1+26.2; Loom `net.fabricmc.fabric-loom` 1.20.0-alpha.36 (зависимости через `implementation`, не `modImplementation`); Java 25.
Зависимости (Maven-хосты рабочие: maven.fabricmc.net, maven.blamejared.com, maven.terraformersmc.com, maven.nucleoid.xyz, api.modrinth.com/maven; Maven Central иногда даёт 429, поэтому `mavenCentral()` последним в списке репозиториев):
- Core: `net.p3pp3rf1y:sophisticatedcore:26.2-1.5.42` (локальный Maven, см. 2.4).
- Конфиги: `maven.modrinth:forge-config-api-port:rSd3GiG8` (ForgeConfigAPIPort 26.2.1: даёт NeoForge `ModConfigSpec` на Fabric; обязательная зависимость мода).
- Энергия: `teamreborn:energy:5.0.0`. Слот спины: `eu.pb4:trinkets:4.1.1+26.2` (Trinkets Updated от Patbox, Maven https://maven.nucleoid.xyz/, mod id `trinkets_updated`, провайдит `trinkets`; опционален).
- JEI compile: `mezz.jei:jei-26.2-{common-api,fabric-api,common}:30.48.0.244` (`transitive=false`); runtime dev: `maven.modrinth:jei:j62WSkzi`, `maven.modrinth:mezzconfig:635tQHQK`; плагин JEI находится по ключу `jei_mod_plugin` в fabric.mod.json.
- EMI: официальный EMI остановился на 1.21.1; для 26.x есть сообщественный форк "EMI - Port Forward": `maven.modrinth:pf-emi:rQST5TGI` (API `dev.emi.emi.api`, ключ `emi`). REI не нужен (решение владельца).
- Тесты: JUnit 5.13.4, Mockito 5.20, night-config toml (Core).
У владельца в папке mods стоят: Trinkets, ForgeConfigAPIPort, JEI, mezz_config, PF-EMI, Jade, Inventory Essentials, Item Scroller, Mouse Tweaks, Sorted, Travelers Backpack и др.

### 7.4 Принятые решения (кратко; полностью в DECISIONS.md)
Java (не Kotlin); официальные маппинги; Fabric Transfer как база слотов, откат транзакций обязателен; Class Tweaker (файлы `src/main/resources/sophisticatedcore.classtweaker` и `sophisticatedbackpacks.classtweaker`, формат `classTweaker v1 official`; для полей нужны дескрипторы, скрипт `docs/handoff/tools/at2ct.py` берёт их через javap); конфиги через ForgeConfigAPIPort; энергия Reborn Energy; слот спины Trinkets; JEI и EMI без REI; multiloader с флагом (M4); динамический лимит слотов (M5); ступенчатые апгрейды вместимости (M6); датагенерация отключена, ресурсы правятся вручную: если оживляешь datagen, он обязан выдавать `fabric:type` в блокстейтах и `fabric:load_conditions` в рецептах.
Исключено из сборки (`sourceSets.main.java.exclude` в build.gradle): пакеты `data/` (оба репо: код ещё NeoForge-овый), compat-пакеты Core (accessories, chipped, craftingtweaks, create, curios, ftbchunks, inventorysorter, iris, itemborders, mousetweaks, openpartiesandclaims, reliquary, sawmill, trashslot, `mixin/create`) и Backpacks (botania, chipped, curios, sawmill, trashslot), REI.

### 7.5 Что сделано (по этапам)
M0 (Core компилируется): каркас Loom; сеть на `PayloadTypeRegistry`/`ServerPlayNetworking`/`ClientPlayNetworking`; регистрации через `init/ModRegistration` (eager `Registry.register`, поля остались `Supplier<...>` с `.get()`); события на колбэках Fabric API; слотовая модель `IIndexedItemHandler`+`ItemStacksResourceHandler`+`SnapshotJournal`; жидкости `ResourceAmount<FluidVariant>` в каплях (1 ведро = 81000); условия рецептов `ResourceCondition`; экраны под API 26.2.
M1 (Core запускается): точки входа; клиентские классы убраны из payload-ов (иначе сервер падает `Cannot load class net.minecraft.client...`; клиентская логика в `client/network/ClientPayloadHandlers` и `ClientPayloadReceivers`); модель `ender_linker_bound` зарегистрирована через `ConditionalItemModelProperties.ID_MAPPER`.
M2 (Backpacks на Fabric): каркас; порт пакетов; блокстейты/модели (ключ `fabric:type`); 7 миксинов (подбор `ItemEntity#playerTouch`, `Mob#finalizeSpawn`, дропы `dropAllDeathLoot`, `Creeper#explodeCreeper`, `ResultSlot#checkTakeAchievements`, клиентские `LivingEntityRenderer#extractRenderState` и `ClientPacketListener#handleBlockEntityData`); слот спины Trinkets (тег `data/trinkets/tags/item/chest/back.json`); лут-функция и условие в пакете `loot/`.
M3 (паритет): конфиги на диск; XP-жидкость (`fluid/XpFluid`, ведро, рендер, насос); энергия (аккумулятор, Inception, `EnergyStorage.SIDED` на блоке, `.ITEM` на предметах); JEI в рантайме + EMI; условия рецептов (154 JSON: `neoforge:conditions` -> `fabric:load_conditions`, скрипт `docs/handoff/tools/conv_cond.py`); инжект лута в сундуки (`loot/ChestLootInjection`: 9 таблиц); помпа ставит жидкость в мир; клиентский gametest со скриншотами; gametests (энергия, жидкости, апгрейды).

### 7.6 Важные грабли (уже стоили времени)
1. Fabric выбирает загрузчик блокстейта/модели по ключу `fabric:type`. NeoForge-ключ (`loader`, `type`) молча даёт невидимый блок. Ни компиляция, ни серверные тесты этого не ловят: только скриншот.
2. Контекст отображения для надетого рюкзака: NeoForge-расширение enum недоступно; используется `ItemDisplayContext.ON_SHELF` (`client/render/BackpackBlockModel.WORN`); `HEAD` рисовал рюкзак шапкой. Положение задают смещения в `BackpackLayerRenderer`.
3. Payload-классы не должны ссылаться на клиентские классы (сервер падает при инициализации `X.TYPE`).
4. 26.2: нет `Slot.getSlotIndex()` (теперь `getContainerSlot()`), нет `Slot.isSameInventory`, `Slot.x/y` final (в classtweaker `mutable`), `doClick` public.
5. Fabric Transfer: нельзя открывать `Transaction.openOuter()` внутри колбэка закрытия внешней транзакции (`An outer transaction is already active`). Так была сломана вся вставка/извлечение через Storage предмета рюкзака (`BackpackWrapper`); исправлено.
6. Компоненты данных: `ModCoreDataComponents.X` это `Supplier<DataComponentType<T>>`: всегда `stack.get(X.get())`.
7. Меню: типы `ExtendedMenuType<_, byte[]>`; открывай через `init/MenuOpeningHelper.openMenu(...)`, не `player.openMenu(provider, buf -> ...)`.
8. Условия рецептов Fabric: ключ `fabric:load_conditions`, формат `{"condition": "<type>", ...}`; `fabric:or` с `values`; `fabric:all_mods_loaded` с `values:[modid]`.
9. NeoForge-события без аналога в Fabric API (подбор, дропы, mob griefing, FinalizeSpawn, ItemCrafted) реализованы миксинами, вызывающими публичные статические обработчики `CommonEventHandler.*`.
10. Fabric не умеет клавиши с модификаторами: ALT+Z/ALT+X по умолчанию не назначены.
11. Глобальные лут-модификаторы NeoForge (`loot_modifiers/*.json`) удалены; замена `loot/ChestLootInjection` (`LootTableEvents.MODIFY`).
12. Параллельные Gradle-запуски ждут блокировку друг друга; два сервера дают `session.lock already locked`.
13. Публикация Core в `~/.m2` иногда портится при параллельных запусках: повтори.

### 7.7 Известные дефекты и недоделки
Функциональные пробелы (оригинальное поведение утеряно, см. 5.A4): everlasting-апгрейд неполон (особая сущность предмета, сопротивление взрывам, `canEntityDestroy`); пиглины не нейтрализуются; `onDroppedByPlayer`, `shouldCauseReequipAnimation`; динамический размер стека Ender Linker и `onItemUseFirst`; pick-block по рюкзаку.
Прочее: условия `ItemEnabledCondition(result)` не навешиваются при генерации (datagen выключен); миграция жидкостей мБ -> капли для СТАРЫХ сохранений не сделана (формат NeoForge FluidStack `{id, amount}` отличается; сохранений нового формата в Fabric-версии ещё нет); таблица toolswapper приближена к ваниль-таблицам (ItemAbility/IShearable в Fabric нет); тег `CAPTURING_NOT_SUPPORTED` стал `c:capturing_not_supported`; компонентные ингредиенты (`DataComponentIngredient`, `CompoundIngredient`) сопоставляют только по предмету (`Core ComponentIngredients`); `THICK_HIGHLIGHT_PIPELINE`, PIP-превью вкладки отображения предмета, оттенок жидкости в баке, fluid ghost targets для фильтров помпы в JEI/EMI: TODO; предупреждения моделей `Missing texture references ... particle`; `CompatRegistry.initCompats()` Core выполняется до регистраций Backpacks (при включении compat может понадобиться поздняя регистрация).
Полный список: `grep -rn 'TODO(port)' src/main/java` (на момент передачи: Backpacks 30, Core ~77 маркеров; каждый начинается с названия NeoForge-механизма).

### 7.7a Что НЕ проверено вживую
Игра руками; перенос "+" в JEI/EMI; экипировка в Trinkets-слот; тик батареи и UI слота батареи; XP-насос; рендер жидкости в баке и вёдер (только компиляция); совместимость с Travelers Backpack, Jade, Inventory Essentials, Item Scroller, Mouse Tweaks, Sorted; производительность.

---------------------------------------------------------------------------------------------------

## 8. ДИАГНОСТИКА (симптом -> причина -> что делать)

| Симптом | Причина | Решение |
|---|---|---|
| `Could not resolve net.p3pp3rf1y:sophisticatedcore` | Core не опубликован | шаг 2.4 |
| Ошибки "cannot find symbol" на классах Core, которые ты правил | устаревший jar в `~/.m2` | публикация с `--rerun-tasks --no-build-cache` |
| Плагин Loom требует более новый Gradle | старый wrapper | wrapper уже 9.9.0; не понижай |
| `Unsupported class file major version` / не находит Java 25 | не тот JAVA_HOME | `JAVA_HOME=/opt/jdk25` |
| 429 от repo.maven.apache.org | лимит Central | повтори; `mavenCentral()` держи последним |
| `session.lock already locked` | параллельный сервер жив | дождись/останови другой запуск |
| Сервер: `Cannot load class net.minecraft.client...` | клиентский класс в общем коде | вынести в `client/` (см. 7.6 п.3) |
| Блок рюкзака не виден, предмет виден | NeoForge-ключ в блокстейте | `fabric:type` |
| Рюкзак на игроке "шапкой" | неверный контекст отображения | `ON_SHELF` (см. 7.6 п.2) |
| Лут-таблицы блока не разбираются `Unknown registry key` | не зарегистрирована функция/условие | `loot/` + регистрация в `ModItems` |
| `An outer transaction is already active` | вложенная `Transaction.openOuter()` | выполнять внутри транзакции вызывающего |
| Тег `c:experience` ошибка | жидкость XP не зарегистрирована | `ModFluids` в Core |
| `Ingredients can't be empty` в плагине JEI/EMI | пустой `Ingredient` | `ComponentIngredients.empty()` (уже исправлено) |
| Клиент "Unknown element id: neoforge:..." | NeoForge-тип в JSON ресурса | заменить на ванильный/Fabric тип |
| Gametest ничего не печатает | ждёшь неверную строку | ищи `required tests passed` / `FAILED` |

---------------------------------------------------------------------------------------------------

## 9. КОГДА ПИСАТЬ ВЛАДЕЛЬЦУ

Пиши коротко (по-русски), когда: (а) нужна его личная санкция (EULA, публикация, слияние PR, доступ к его компьютеру); (б) нужен файл/артефакт, которого нет в сети (раньше так было с jar Trinkets: нашли на Modrinth по хэшу; сначала ищи сам); (в) предстоит крупное архитектурное решение (структура M4, форматы M5/M6); (г) завершил этап (что сделано, что проверено, что осталось, ссылка на скриншоты).
Не спрашивай разрешения на: коммиты и пуши в рабочие ветки, правки в пределах задачи, запуск тестов и сборок, скачивание зависимостей с публичных Maven.

---------------------------------------------------------------------------------------------------

## 10. РАБОТА С СУБАГЕНТАМИ (если инструмент доступен)

Шаблон промпта агенту (подставь свои значения):
```
Прочитай <путь к HANDOFF.md> разделы 2, 7 и приложения A-B (таблица NeoForge->Fabric, особенности Core).
ЗАДАЧА: <что именно, с путями файлов>.
ТВОЯ ЗОНА (редактируй только это): <пакеты/файлы>. Не коммить и не пушь. build.gradle правь только точечными заменами.
ПРОВЕРКА: <команды из раздела 3 + ожидаемый результат>.
ОТЧЁТ (макс. 12 строк): изменённые файлы, как проверил, оставшиеся TODO, изменения общих сигнатур, баги в чужих зонах.
```
Правила: зоны не пересекаются; не больше 3-4 агентов сразу; на механику (замена импортов, конвертация JSON) годится слабая быстрая модель, на слоты/транзакции/рендер нужна сильная; после отчёта проверяй сам. Если агентов остановил лимит использования (ошибка 429, в журнале "usage limit"), их работа сохранена: после сброса лимита продолжи их сообщением (возобновление по agentId).

---------------------------------------------------------------------------------------------------

## 11. ИТОГ ФИНАЛИЗАЦИИ (состояние на момент передачи)

<!--FINAL-->
(заполняется перед передачей)

---------------------------------------------------------------------------------------------------

# ПРИЛОЖЕНИЯ (справочники, встроены, чтобы не искать файлы)

## ПРИЛОЖЕНИЕ A. Таблица соответствия NeoForge -> Fabric и правила для исполнителей (бриф, которым пользовались агенты)
Примечание: пути вида `/tmp/claude-0/...` в приложениях A-C устарели (временные); игнорируй их. Оригинал Backpacks = коммит `feaf6979`, оригинал Core = `f57a153`. Сборка Core: `./gradlew --no-daemon compileJava` из каталога репозитория (с `JAVA_HOME=/opt/jdk25`).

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


## ПРИЛОЖЕНИЕ B. Факты об API нашего Core и правила для Backpacks (бриф агентов M2)

# Port brief: SophisticatedBackpacks NeoForge 26.2 -> Fabric 26.2

First read /tmp/claude-0/s/022068166867/scratchpad/PORTING_BRIEF.md (generic NeoForge->Fabric mapping + rules). THIS file adds what we learned porting Core.

Repo (yours): /home/user/SophisticatedBackpacks-but-on-Fabric (branch claude/youthful-davinci-r2hq2e), Java in src/main/java/net/p3pp3rf1y/sophisticatedbackpacks/.
Core (already ported, compiles, runs): /home/user/sophisticatedcore-but-on-fabric, consumed as jar net.p3pp3rf1y:sophisticatedcore:26.2-1.5.42 from ~/.m2. READ ITS SOURCE as the reference for how every pattern was ported (grep there before inventing). DO NOT EDIT the Core repo: if Backpacks needs a Core change, say so in your final report ("CORE-REQUEST: ..."), and work around it meanwhile.
Compile (error cap raised): `cd /home/user/SophisticatedBackpacks-but-on-Fabric && JAVA_HOME=/opt/jdk25 ./gradlew --no-daemon -I /tmp/claude-0/s/022068166867/scratchpad/maxerrs.gradle compileJava -q 2>&1 | grep -v '^WARNING\|^Picked' > /tmp/claude-0/s/022068166867/scratchpad/bp_<yourname>.txt; grep -c 'error:' ...` Other agents edit other packages in parallel; ignore errors in files you do not own; gradle may wait on a lock. Never git commit/push/checkout. Only edit files in your assigned scope.
Compat packages (compat/botania|chipped|curios|sawmill|trashslot|recipeviewers/rei) and data/ are EXCLUDED from the build (see build.gradle). compat/recipeviewers/common + jei are in the build.

## Core API facts you must follow (changed vs NeoForge/original Core)
- Registries: Core's init/ModRegistration.register(registry, name, factory) -> Supplier (eager Registry.register); registerItem(name, props->item). Keep `Supplier<...>` fields and `.get()` at use sites. Use the same helper approach for Backpacks (create init/ModRegistration-like helper in Backpacks or reuse Core's public one: net.p3pp3rf1y.sophisticatedcore.init.ModRegistration).
- ModCoreDataComponents.X are Supplier<DataComponentType<T>>: always pass `X.get()` to stack.get/set/has/remove/getOrDefault.
- Items: ItemResource->ItemVariant, ResourceHandler<ItemResource> -> Core's IIndexedItemHandler (net.p3pp3rf1y.sophisticatedcore.inventory) / SlottedStorage<ItemVariant>; amounts long; Transaction.openOuter(); fluids = ResourceAmount<FluidVariant> in droplets (FluidConstants.BUCKET=81000).
- Slots: Slot.getSlotIndex() no longer exists in MC 26.2 -> getContainerSlot(); Slot.x/y are final (Core classtweaker makes them mutable; Backpacks has its own sophisticatedbackpacks.classtweaker, append lines if needed using javap descriptors from /root/.gradle/caches/fabric-loom/minecraftMaven/net/minecraft/minecraft-merged-deobf/26.2/minecraft-merged-deobf-26.2.jar). isSameInventory is gone. Core has common.gui.StackCopySlot and SlotSuppliedHandler (accepts Supplier<? extends SlottedStorage<ItemVariant>>).
- Networking: PayloadTypeRegistry.serverboundPlay()/clientboundPlay() (NOT playC2S/playS2C). Payload classes (record + TYPE + STREAM_CODEC + server handler) must NOT reference client classes (net.minecraft.client.*, ClientPlayNetworking, Minecraft, LocalPlayer): the dedicated server loads them and crashes. Put client handling into client/network/ClientPayloadHandlers + ClientPayloadReceivers like Core did (see Core client/network/). Common ModInitializer registers payload TYPES on both sides; client ModInitializer registers receivers.
- Never reference client-only classes from classes that load on a dedicated server (registries, items, blocks, block entities, menus). Client-only code lives under client/.
- NeoForge Item hooks that no longer exist in vanilla 26.2 (Item#getMaxStackSize(ItemStack), onItemUseFirst, onEntitySwing, etc.): remove @Override, keep method, add `// TODO(port): <hook>` and wire through Fabric API events if the scope allows (UseBlockCallback, UseEntityCallback, ...) else leave TODO.
- Config: Core has Config.ModConfigSpec (in-memory). Backpacks Config may use it; persistence is a later task.
- Entrypoints (assigned to agent A only): net.p3pp3rf1y.sophisticatedbackpacks.SophisticatedBackpacksFabric (ModInitializer) and client.SophisticatedBackpacksFabricClient (ClientModInitializer). Other agents expose static `register()` methods in their packages and list them in the final report.
- Curios (accessory slot) is NOT on Fabric: leave TODO(port: trinkets) for the back-slot work; excluded compat stays excluded.
- Enum extension (ItemDisplayContext SOPHISTICATEDBACKPACKS_WORN): NeoForge enumextensions.json is deleted; leave a TODO(port) and use ItemDisplayContext.FIXED or similar in the meantime.
Final report (max 14 lines): files changed, TODO(port) left, CORE-REQUEST items, static register() methods the entrypoints must call, shared signature changes.


## ПРИЛОЖЕНИЕ C. Общий контекст работ M3 (бриф агентов M3)
(команды запуска и проверки актуальны; пути к `/tmp/...` игнорируй)

# M3 brief (parity work) - shared context

Two repos, both Fabric ports of Sophisticated mods for MC 26.2 (official Mojang names, no remapping, Fabric API 0.161.1+26.2, Loom 1.20.0-alpha.36, JDK 25 at /opt/jdk25, Gradle via ./gradlew --no-daemon):
- Core:      /home/user/sophisticatedcore-but-on-fabric  (branch 26.2)  -> consumed by Backpacks as net.p3pp3rf1y:sophisticatedcore:26.2-1.5.42 from ~/.m2.
- Backpacks: /home/user/SophisticatedBackpacks-but-on-Fabric (branch claude/youthful-davinci-r2hq2e).
After changing Core, republish it: `cd /home/user/sophisticatedcore-but-on-fabric && JAVA_HOME=/opt/jdk25 ./gradlew --no-daemon publishToMavenLocal -q`, then rebuild/test Backpacks. Other agents work in parallel in both repos on other files: stay in your scope, edit build.gradle / gradle.properties ONLY with small exact replacements (never rewrite them), never git commit/push/checkout/stash. Gradle may wait on a lock held by another agent's run; that is normal. Dedicated server and client both start cleanly today; Backpacks has 7 gametests (`./gradlew --no-daemon runGameTest`, headless, ~20 s, must keep passing).
Verification commands: server `JAVA_HOME=/opt/jdk25 timeout 200 ./gradlew --no-daemon runServer > <log> 2>&1` (expect `Done (` and no ERROR lines about our mods; world lock errors mean another agent's server is running: retry later); client `JAVA_HOME=/opt/jdk25 timeout 300 xvfb-run -a ./gradlew --no-daemon runClient > <log> 2>&1` (sound/OpenAL/Realms errors are environment noise).
Reference notes: /tmp/claude-0/s/022068166867/scratchpad/PORTING_BRIEF.md (NeoForge->Fabric mapping), BACKPACKS_BRIEF.md (Core API facts). Minecraft jar for javap: /root/.gradle/caches/fabric-loom/minecraftMaven/net/minecraft/minecraft-merged-deobf/26.2/minecraft-merged-deobf-26.2.jar. The NeoForge originals are in git history: Core `git show 7fca7228:<path>`-style (commit f57a153 is the last NeoForge state of Core 26.2; Backpacks last NeoForge state is 97c2c34a~ ... use `git log --oneline` and the commit before 'build: Fabric Loom scaffold'). Keep behaviour identical to the original; use `// TODO(port)` only for things you cannot finish and list them.
Final report max 12 lines: files changed, how you verified, TODO left.


## ПРИЛОЖЕНИЕ D. Скрипты (лежат также в `docs/handoff/tools/`)

### D1. maxerrs.gradle (init-скрипт: снимает лимит 100 ошибок javac). Использование: `./gradlew -I docs/handoff/tools/maxerrs.gradle compileJava`
```groovy
allprojects {
    tasks.withType(JavaCompile).configureEach {
        options.compilerArgs += ['-Xmaxerrs', '5000', '-Xmaxwarns', '0']
    }
}
```

### D2. at2ct.py (access transformer NeoForge -> classtweaker Fabric; дескрипторы полей берёт через javap из jar Minecraft). Использование: `python3 at2ct.py путь/accesstransformer.cfg > файл.classtweaker`
```python
import re,subprocess,sys,collections
jar='/root/.gradle/caches/fabric-loom/minecraftMaven/net/minecraft/minecraft-merged-deobf/26.2/minecraft-merged-deobf-26.2.jar'
src=sys.argv[1]
cache={}
def jp(cls):
    if cls not in cache:
        cache[cls]=subprocess.run(['javap','-p','-s','-cp',jar,cls],capture_output=True,text=True).stdout
    return cache[cls]
out=['classTweaker v1 official']
for line in open(src):
    line=line.strip()
    if not line or line.startswith('#'): continue
    p=line.split()
    mod,cls=p[0],p[1].replace('/','.')
    if 'neoforged' in cls: out.append('# SKIPPED (neoforge): '+line); continue
    base=mod.split('-')[0]; final_removed=mod.endswith('-f')
    kind='accessible' if base in('public','protected') else 'accessible'
    ext= base=='protected'
    icls=cls.replace('.','/')
    if len(p)==2:
        out.append(f'accessible class {icls}')
        continue
    name=p[2]
    if '(' in name or len(p)>3:
        # method: name+desc maybe joined
        m=re.match(r'([^\(]+)(\(.*)',name) if '(' in name else None
        if m: mn,desc=m.group(1),m.group(2)
        else: mn,desc=name,p[3]
        out.append(f'accessible method {icls} {mn} {desc}')
        if ext: out.append(f'extendable method {icls} {mn} {desc}')
    else:
        txt=jp(cls)
        mm=re.search(r'\b'+re.escape(name)+r';\n\s+descriptor: (\S+)',txt)
        if not mm: out.append(f'# FIELD NOT FOUND: {line}'); continue
        d=mm.group(1)
        out.append(f'accessible field {icls} {name} {d}')
        if final_removed or mod.endswith('-f'): out.append(f'mutable field {icls} {name} {d}')
print('\n'.join(out))
```
(в скрипте жёстко прописан путь к jar Minecraft: `/root/.gradle/caches/fabric-loom/minecraftMaven/net/minecraft/minecraft-merged-deobf/26.2/minecraft-merged-deobf-26.2.jar`; он появляется после первой сборки проекта).

### D3. conv_cond.py (neoforge:conditions -> fabric:load_conditions в JSON). Использование: `python3 conv_cond.py <корень репозитория>...` (меняет файлы в `src/generated/resources`)
```python
import json,glob,sys
def conv(c):
    t=c.get('type')
    if t=='neoforge:or':
        return {'condition':'fabric:or','values':[conv(v) for v in c['values']]}
    if t=='neoforge:mod_loaded':
        return {'condition':'fabric:all_mods_loaded','values':[c['modid']]}
    n={'condition':t}; n.update({k:v for k,v in c.items() if k!='type'}); return n
def walk(o):
    ch=False
    if isinstance(o,dict):
        if 'neoforge:conditions' in o:
            o['fabric:load_conditions']=[conv(c) for c in o.pop('neoforge:conditions')]; ch=True
        for v in list(o.values()): ch|=walk(v)
    elif isinstance(o,list):
        for v in o: ch|=walk(v)
    return ch
n=0
for repo in sys.argv[1:]:
    for f in glob.glob(repo+'/src/generated/resources/**/*.json',recursive=True):
        try: d=json.load(open(f))
        except Exception: continue
        if walk(d):
            json.dump(d,open(f,'w'),indent=2); open(f,'a').write('\n'); n+=1
print('files converted',n)
```


## ПРИЛОЖЕНИЕ E. Шаблон серверного gametest (реальный код из проекта)

Файл: `src/gametest/java/net/p3pp3rf1y/sophisticatedbackpacks/gametest/BackpackGameTests.java` (начало). Новые классы тестов нужно ДОБАВИТЬ в список `fabric-gametest` в `src/gametest/resources/fabric.mod.json`. Методы помечаются `@GameTest` (из `net.fabricmc.fabric.api.gametest.v1.GameTest`), принимают `GameTestHelper`, завершаются `helper.succeed()`; исключение/`AssertionError` = провал.
```java
package net.p3pp3rf1y.sophisticatedbackpacks.gametest;

import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.fabricmc.fabric.api.transfer.v1.item.base.SingleStackStorage;
import team.reborn.energy.api.EnergyStorage;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.IBackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModBlocks;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;

/**
 * Server-side runtime checks of the Fabric port. Run with: ./gradlew runGameTest
 */
public class BackpackGameTests {
	private static final ItemVariant COBBLE = ItemVariant.of(Items.COBBLESTONE);

	private static Storage<ItemVariant> storageOf(ItemStack stack) {
		Storage<ItemVariant> storage = ItemStorage.ITEM.find(stack, ContainerItemContext.withConstant(stack));
		if (storage == null) {
			throw new AssertionError("no ItemStorage.ITEM for backpack stack");
		}
		return storage;
	}

	private static ItemStack newBackpack() {
		ItemStack stack = new ItemStack(ModItems.BACKPACK.get());
		// force contents uuid / wrapper creation so the item storage lookup is non-empty
		BackpackWrapper.fromStack(stack).getInventoryHandler();
		return stack;
	}

	private static long count(Storage<ItemVariant> storage) {
		long total = 0;
		for (var view : storage) {
			if (view.getResource().equals(COBBLE)) {
				total += view.getAmount();
			}
		}
		return total;
	}

	private static void check(boolean cond, String msg) {
		if (!cond) {
			throw new AssertionError(msg);
		}
	}

	@GameTest
	public void itemRegistersAndSlotCounts(GameTestHelper helper) {
		ItemStack stack = new ItemStack(ModItems.BACKPACK.get());
		check(!stack.isEmpty() && stack.getItem() instanceof BackpackItem, "backpack item missing");
		BackpackItem item = (BackpackItem) stack.getItem();
		IBackpackWrapper wrapper = BackpackWrapper.fromStack(stack);
		check(item.getNumberOfSlots() > 0, "no slots on item");
		check(wrapper.getInventoryHandler().getSlotCount() == item.getNumberOfSlots(),
				"inventory slots " + wrapper.getInventoryHandler().getSlotCount() + " != " + item.getNumberOfSlots());
		check(wrapper.getUpgradeHandler().getSlotCount() == item.getNumberOfUpgradeSlots(),
				"upgrade slots " + wrapper.getUpgradeHandler().getSlotCount() + " != " + item.getNumberOfUpgradeSlots());
		helper.succeed();
	}

	@GameTest
	public void insertCommit(GameTestHelper helper) {
		ItemStack stack = newBackpack();
		Storage<ItemVariant> storage = storageOf(stack);
		try (Transaction tx = Transaction.openOuter()) {
			check(storage.insert(COBBLE, 64, tx) == 64, "insert did not accept 64");
			tx.commit();
		}
		check(count(storageOf(stack)) == 64, "contents not present after commit: " + count(storageOf(stack)));
		helper.succeed();
	}

```

Регистрация в `src/gametest/resources/fabric.mod.json`:
```json
{
  "schemaVersion": 1,
  "id": "sophisticatedbackpacks_gametest",
  "version": "1.0.0",
  "name": "Sophisticated Backpacks GameTests",
  "environment": "*",
  "entrypoints": {
    "fabric-gametest": ["net.p3pp3rf1y.sophisticatedbackpacks.gametest.BackpackGameTests", "net.p3pp3rf1y.sophisticatedbackpacks.gametest.BackpackUpgradeGameTests", "net.p3pp3rf1y.sophisticatedbackpacks.gametest.BackpackFluidGameTests"],
    "fabric-client-gametest": ["net.p3pp3rf1y.sophisticatedbackpacks.gametest.BackpackClientGameTest"]
  },
  "depends": { "sophisticatedbackpacks": "*" }
}

```
Конфиг Loom в `build.gradle` (создаёт source set `gametest` и задачи `runGameTest`, `runClientGameTest`):
```groovy
fabricApi {
    configureTests {
        createSourceSet = true
        modId = 'sophisticatedbackpacks_gametest'
        enableGameTests = true
        enableClientGameTests = true
        eula = true
        clearRunDirectory = true
    }
}
```


## ПРИЛОЖЕНИЕ F. Шаблон клиентского gametest со скриншотами (весь реальный файл)
Запуск: `xvfb-run -a ./gradlew --no-daemon runClientGameTest`; скриншоты: `build/run/clientGameTest/screenshots/NNNN_<имя>.png`; ОБЯЗАТЕЛЬНО открой их инструментом чтения изображений и опиши, что видишь. Каталог очищается при каждом запуске.
```java
package net.p3pp3rf1y.sophisticatedbackpacks.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;

/**
 * Client gametest taking screenshots of the backpack GUI / block / worn rendering.
 */
public class BackpackClientGameTest implements FabricClientGameTest {
	private static ItemStack filled(net.minecraft.world.item.Item item) {
		ItemStack stack = new ItemStack(item);
		BackpackWrapper.fromStack(stack).getInventoryHandler();
		Storage<ItemVariant> storage = ItemStorage.ITEM.find(stack, ContainerItemContext.withConstant(stack));
		try (Transaction tx = Transaction.openOuter()) {
			storage.insert(ItemVariant.of(Items.COBBLESTONE), 200, tx);
			storage.insert(ItemVariant.of(Items.DIAMOND), 7, tx);
			storage.insert(ItemVariant.of(Items.OAK_LOG), 64, tx);
			storage.insert(ItemVariant.of(Items.APPLE), 5, tx);
			tx.commit();
		}
		return stack;
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getServer().runCommand("gamemode creative @s");
			sp.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().get(0);
				player.getInventory().setItem(0, filled(ModItems.BACKPACK.get()));
				player.getInventory().setItem(1, filled(ModItems.IRON_BACKPACK.get()));
				player.getInventory().setItem(2, new ItemStack(ModItems.BACKPACK.get()));
			});
			context.waitTicks(5);

			// inventory screen with backpacks in hotbar
			context.setScreen(() -> new InventoryScreen(context.computeOnClient(mc -> mc.player)));
			context.waitTicks(5);
			context.takeScreenshot("backpack-1-inventory");
			context.setScreen(() -> null);
			context.waitTicks(3);

			// open backpack GUI via right-click use
			context.getInput().pressMouse(1);
			context.waitTicks(20);
			context.takeScreenshot("backpack-2-gui-basic");
			context.getInput().pressKey(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE);
			context.waitTicks(10);

			// iron backpack GUI
			sp.getServer().runOnServer(server -> server.getPlayerList().getPlayers().get(0).getInventory().setSelectedSlot(1));
			context.waitTicks(3);
			context.getInput().pressMouse(1);
			context.waitTicks(20);
			context.takeScreenshot("backpack-3-gui-iron");
			context.getInput().pressKey(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE);
			context.waitTicks(10);

			// place block in front of the player
			sp.getServer().runOnServer(server -> server.getPlayerList().getPlayers().get(0).getInventory().setSelectedSlot(0));
			sp.getServer().runCommand("tp @s 0 -60 0 0 20");
			context.waitTicks(10);
			context.takeScreenshot("backpack-4-held");
			sp.getServer().runCommand("setblock 0 -60 2 sophisticatedbackpacks:iron_backpack"); sp.getServer().runCommand("setblock -1 -60 2 minecraft:stone");
			sp.getServer().runCommand("setblock 1 -60 2 sophisticatedbackpacks:backpack");
			sp.getServer().runCommand("tp @s 0.5 -60 -3 0 10");
			context.waitTicks(10);
			context.takeScreenshot("backpack-5-block");

			// worn on chest, third person
			sp.getServer().runOnServer(server -> server.getPlayerList().getPlayers().get(0)
					.setItemSlot(EquipmentSlot.CHEST, filled(ModItems.BACKPACK.get())));
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			context.waitTicks(10);
			context.takeScreenshot("backpack-6-worn-front");
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			context.waitTicks(10);
			context.takeScreenshot("backpack-7-worn-back");
		}
	}
}

```


## ПРИЛОЖЕНИЕ G. ROADMAP.md (этапы)

# Roadmap: Sophisticated Backpacks на Fabric 26.2

Репозитории:
- Backpacks: `SophisticatedBackpacks-but-on-Fabric` (этот репо)
- Core: `SophisticatedCore-but-on-Fabric`, ветка `26.2` (локальный клон `/home/user/sophisticatedcore-but-on-fabric`)
- Create Integration: `SophisticatedStorageCreateIntegration-but-on-Fabric` (пока только чтение)

Стек: Minecraft 26.2 (без обфускации, официальные имена), Fabric Loader 0.20.1, Fabric API 0.161.1+26.2, Loom 1.20.0-alpha.36, Gradle 9.9.0, JDK 25.
Язык: Java (Kotlin не берём, см. DECISIONS.md).

Статусы: `[ ]` не начато, `[~]` в работе, `[x]` готово.

---

## M0. Core компилируется на Fabric  `[x]`
Цель: `./gradlew compileJava` в Core проходит без ошибок.

- [x] Каркас сборки: Loom, JDK 25, Gradle 9.9.0, `fabric.mod.json`
- [x] Class Tweaker вместо Access Transformer
- [x] Сеть, регистрации, события, JEI-слой, апгрейды: первый проход (агенты)
- [x] Базовый слотовый хендлер `ItemStacksResourceHandler` с откатом через `SnapshotJournal`
- [x] Слоты и меню: `StorageContainerMenuBase`, `SlotSuppliedHandler`, `SettingsContainerMenu`, `FilterSlotItemHandler` поверх `SlottedStorage`
- [x] `RenderData` и жидкости: `FluidStack` -> `ResourceAmount<FluidVariant>`; вернуть `FLUID_FILTERS`, `FLUID_CONTENTS`
- [x] Условия рецептов: `ItemEnabledCondition`, `HoldingRecipeOutput`, `CustomShapelessRecipe` -> Fabric `ResourceCondition`
- [x] Экраны: `StorageScreenBase`, `SettingsScreen` под API 26.2
- [x] Остаток мелких ошибок

Готово (BUILD SUCCESSFUL, 823 класса). Исключённое из сборки (compat, datagen) перечислено в `build.gradle`.

## M1. Core запускается  `[x]`
Цель: Core грузится в клиенте и на выделенном сервере без крашей.

- [x] Подключить в точки входа все `register()`
- [x] Миксины загружаются (клиент и сервер)
- [x] Клиентские классы убраны из payload-ов, сервер стартует (`Done`)
- [x] Модель `ender_linker_bound` зарегистрирована
- [x] Запуск клиента (xvfb) и выделенного сервера без ошибок мода
- [ ] Перенесено в M3: конфиги на диск, миграция жидкостей мБ -> капли (x81), проверка JEI-плагина в рантайме

Готово: клиент грузит ресурсы, сервер стартует.

## M2. Backpacks компилируется и запускается  `[x]`
Цель: рюкзак можно скрафтить, положить предмет, открыть, закрыть.

- [x] Сборка Backpacks на Fabric Loom, зависимость от Core как локальный проект
- [x] Порт регистраций, предметов, блока рюкзака, меню, экрана
- [x] Порт сети и событий (подбор, открытие по клавише, надевание)
- [x] Слот спины: Trinkets вместо Curios (Trinkets Updated от Patbox, eu.pb4:trinkets:4.1.1+26.2; экипировка и рендер на спине не проверялись в игре)
- [x] Рендер рюкзака на игроке и в мире

Готово: сервер и клиент стартуют без ошибок, 7 gametests проходят (регистрация, вставка, откат транзакции, извлечение, блок, кодек).
Не проверено визуально: рендер рюкзака, экраны, экипировка в слот спины.

## M3. Паритет с оригиналом  `[ ]`
Цель: функционально то же самое, что NeoForge-версия.

- [ ] Все апгрейды (магнит, фильтры, крафт, плавка, бак, жукбокс, инцепшн, ...)
- [ ] Рецепты и теги, датагенерация (`data/`), локализации
- [ ] Жидкости и труба/хоппер-интеграция через Fabric Transfer
- [ ] Энергия: аккумулятор через `team.reborn.energy` (решено, заменяет заглушку `EnergyStub`)
- [ ] Рецепты в JEI и перенос ингредиентов (`+`)
- [ ] Автоперемещение предметов (restock, deposit, quick transfer)
- [ ] Тесты Core/Backpacks, перенесённые из оригинала

Готово, когда: чек-лист паритета пройден вручную в игре.

## M4. Выделение `common` и модулей загрузчиков  `[ ]`
Цель: код пишется один раз, NeoForge и Fabric подключаются адаптерами.

- [ ] Структура `common/`, `fabric/`, `neoforge/`; флаг `-Ploader=fabric|neoforge`
- [ ] Свои интерфейсы `Transfer` (ItemStorage, FluidStorage, Transaction) в `common`
- [ ] Фасад `Platform` (+ `ServiceLoader`): реестры, события, сеть, клиент-хуки, compat
- [ ] Fabric-адаптер из кода M0-M3, NeoForge-адаптер из git-истории оригинала
- [ ] Сборка и запуск обоих вариантов

Готово, когда: `-Ploader=fabric` и `-Ploader=neoforge` оба собираются, в `common` нет импортов `net.fabricmc` и `net.neoforged`.

## M5. Новое хранилище  `[ ]`
Цель: огромные рюкзаки не раздувают сохранение и сеть.

- [ ] Разреженное хранение (`индекс -> стек`, пустые слоты не пишутся)
- [ ] Словарь предметов рюкзака (id предмета один раз)
- [ ] Данные вне предмета (UUID-хранилище), грязные страницы
- [ ] Сеть: только текущая страница, дельты, сводка для поиска
- [ ] Индекс `предмет -> слоты` для апгрейдов (магнит, фильтры, пополнение)
- [ ] Динамический лимит слотов: `min(конфиг, число зарегистрированных предметов)`, считается после заморозки реестров

Готово, когда: рюкзак на 10 000 слотов сохраняется и синхронизируется без лагов, лимит считается сам.

## M6. Пагинация, поиск, вместимость  `[ ]`
Цель: пользовательские фичи.

- [ ] Окно из N слотов + глобальный индекс; стрелки, колесо, номер страницы
- [ ] Поиск по всем страницам, виртуальная страница результатов
- [ ] Именованные вкладки (необязательно)
- [ ] Capacity Upgrade: ступени (+27, +108, +432, ...) до лимита
- [ ] Stack Upgrade: проверка и расширение до нужных значений, сокращённое отображение чисел (`1.2M`)
- [ ] Рецепты ступеней вместимости в датапаке и конфиге

Готово, когда: пагинация и новые апгрейды работают в игре, совместимость с JEI и Inventory Essentials/Item Scroller проверена.

## M7. Compat  `[ ]`
- [ ] Create и Create Integration
- [ ] Jade (тултипы), Travelers Backpack (конфликты слота спины)
- [ ] EMI (нужен, REI не делаем), Mouse Tweaks, Item Scroller, Sorted
- [ ] Iris, Chipped, Sawmill, FTB Chunks, Open Parties и прочее из исходного Core

## M8. Релиз  `[ ]`
- [ ] CI (сборка, тесты), версионирование
- [ ] Публикация (Modrinth/CurseForge), README, changelog
- [ ] Процесс подтягивания обновлений из апстрима (`P3pp3rF1y/*`)

---

## Рекомендуемый порядок
M0 -> M1 -> M2 -> M3 даёт рабочий Fabric-порт. M4 лучше делать до M5/M6, чтобы новые фичи писались сразу в `common`.
Минимальная цель, чтобы "поиграть": M0-M2. Полноценный порт: до M3. Всё, что просили: до M6.


## ПРИЛОЖЕНИЕ H. DECISIONS.md (решения)

# Принятые решения

| Решение | Почему |
|---|---|
| Ветка `26.2` форка Core как основа, `main` в этом репо не используем | `main` заброшен (2020), `26.2` актуальна (ноябрь 2026) |
| Работаем в ветке `26.2` Core | по указанию |
| Официальные маппинги Mojang | MC 26.x без обфускации, Parchment не нужен |
| Язык Java, без Kotlin | автоконвертер JetBrains только в IntelliJ, теряем merge с апстримом, миксины на Kotlin неудобны |
| Fabric Transfer как база слотов | `SlottedStorage<ItemVariant>` почти 1:1 с NeoForge Transfer |
| Откат транзакций через `SnapshotJournal` | без него дюпы и потери предметов при трубах/хопперах |
| Multiloader: `common` + тонкие адаптеры + флаг `-Ploader` | один код, меньше поддержки (план M4) |
| Своё слотовое хранилище и динамический лимит слотов (по числу предметов в реестре) | идея владельца проекта, план M5 |
| Лимит слотов не режет уже сохранённые рюкзаки | чтобы не терять предметы при смене сборки |
| Ступенчатая стоимость апгрейдов вместимости | баланс, вместо дорогого крафта одним предметом |
| Пагинацию делаем после выделения `common` | чтобы не переписывать дважды |
| Энергия через `team.reborn.energy` | решено владельцем проекта |
| Частичный порт пушим в ветку `26.2` Core | решено владельцем проекта |
| Recipe viewers: JEI и EMI, REI не делаем | решено владельцем проекта |

## Открытые вопросы
- (пока нет)
