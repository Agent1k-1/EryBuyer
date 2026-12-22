# EryBuyer API

[Русский](#русский) | [English](#english)

---

## Русский

API EryBuyer позволяет другим плагинам читать данные игроков (уровень бустера, очки, множители, автопродажа, топ) и реагировать на события продажи и повышения уровня. Также можно писать аддоны, которые EryBuyer загружает сам из папки `plugins/EryBuyer/addons/`.

[![](https://jitpack.io/v/Agent1k-1/EryBuyer.svg)](https://jitpack.io/#Agent1k-1/EryBuyer)

### 1. Подключение

В `plugin.yml` вашего плагина укажите зависимость, чтобы EryBuyer загрузился раньше:

```yaml
depend: [EryBuyer]
# или, если API необязательно:
softdepend: [EryBuyer]
```

Для API динамических цен нужен EryBuyer v4. Примеры JitPack ниже рассчитаны на публикацию тега `v4`. До публикации используйте локальный `EryBuyer-v4.jar` как зависимость только для компиляции.

Для Maven

```xml
<repository>
    <id>jitpack</id>
    <url>https://jitpack.io</url>
</repository>

<dependency>
<groupId>com.github.Agent1k-1</groupId>
    <artifactId>EryBuyer</artifactId>
    <version>v4</version>
    <scope>provided</scope>
</dependency>
```

для gradle

```groovy
repositories {
    maven { url 'https://jitpack.io' }
}

dependencies {
    compileOnly 'com.github.Agent1k-1:EryBuyer:v4'
}
```

### 2. Получение API

API регистрируется в `onEnable()` EryBuyer и снимается при его выключении.

```java
import com.agent1k.api.BuyerAPI;
import com.agent1k.api.EryBuyerAPI;

BuyerAPI api = EryBuyerAPI.getInstance();
```

- `EryBuyerAPI.getInstance()` — бросает `IllegalStateException`, если API ещё не зарегистрировано.
- `EryBuyerAPI.getInstanceOrNull()` — возвращает `null`, если EryBuyer не загружен. Используйте, когда EryBuyer указан в `softdepend`.

Вызывайте API после включения EryBuyer (в `onEnable()` вашего плагина при `depend`, не в статических полях и не в конструкторе).

### 3. Методы `BuyerAPI`

| Метод | Описание |
|---|---|
| `int getBoosterLevel(UUID)` | Текущий уровень бустера игрока |
| `long getPoints(UUID)` | Всего очков игрока |
| `void addPoints(Player, long)` | Начислить очки; при достижении порога повышает уровень и вызывает `PlayerLevelUpEvent`. Данные сохраняются асинхронно |
| `double getMoneyMultiplier(UUID)` | Множитель денег игрока |
| `double getBoosterMultiplier(UUID)` | Множитель бустера игрока |
| `boolean isAutobuyerEnabled(Player)` | Включена ли автопродажа |
| `void toggleAutobuyer(Player)` | Переключить автопродажу |
| `List<Map.Entry<String, Long>> getTopPoints()` | Топ игроков по очкам (ник → очки) |
| `void registerAddon(Addon)` | Зарегистрировать аддон |
| `void unregisterAddon(String)` | Снять регистрацию аддона по имени |
| `Collection<Addon> getAddons()` | Зарегистрированные аддоны |

Пример:

```java
BuyerAPI api = EryBuyerAPI.getInstance();
UUID uuid = player.getUniqueId();

int level = api.getBoosterLevel(uuid);
long points = api.getPoints(uuid);
double multiplier = api.getMoneyMultiplier(uuid);

api.addPoints(player, 100);

if (!api.isAutobuyerEnabled(player)) {
    api.toggleAutobuyer(player);
}
```

`addPoints` и `toggleAutobuyer` вызывайте из основного потока сервера.

### Настройки автоскупщика

Настройки автоскупщика находятся в обычном `menu/autobuyer.yml`, зарегистрированном в `register-menu`. Отдельная папка и реестр меню `autobuyer` больше не используются. Переход: `[openmenu] autobuyer`. Действия `[autobuyeritems] enable` и `[autobuyeritems] disable` включают или выключают все известные ресурсы для игрока; `[toggleautobuyer]` переключает общий режим. Команда `/autobuyer` сохраняет прежнее поведение.

В обычных разделах скупщика клавиша выброса предмета (по умолчанию Q) переключает автопродажу материала. Предмет не выбрасывается и не продаётся этим нажатием. В повышенном спросе переключение автопродажи на Q отключено; статус предмета доступен для просмотра. Ctrl+Q, смена руки и цифровые клавиши не вызывают продажу. Для изменения фильтра требуется `erybuyer.autobuyer`. Фильтр работает независимо от общего режима автоскупщика, а ручные ЛКМ/ПКМ/Shift-клики сохраняют прежние правила.

Статус и подсказка Q задаются непосредственно в `lore` предметов в `menu/mine.yml`, `menu/farma.yml`, `menu/mob.yml` и в шаблоне предметов `menu/bestmenu.yml`. `%autobuyer_item_status%` заменяется текущим состоянием; тексты состояний задаются в `messages.yml`: `placeholder.enable-item-autobuyer` и `placeholder.disable-item-autobuyer`. Дополнительные строки автоматически не добавляются: их можно менять и удалять в YAML каждого меню. До загрузки фильтра показывается состояние загрузки и автоматическая продажа приостановлена.

Выбор сохраняется отдельно для каждого игрока в SQLite/MySQL и сохраняется после перезапуска. Данные предыдущей версии совместимы. При запуске старый отдельный реестр удаляется из config.yml, новый экран добавляется в обычный register-menu, стандартные старые кнопки перенаправляются в него. Старые файлы на установленном сервере больше не читаются.

| Метод API | Поведение |
|---|---|
| `CompletableFuture<Void> loadAutobuyerSettings(UUID)` | Асинхронно загрузить фильтр; при ошибке future завершается исключением, загрузку можно повторить |
| `boolean isAutobuyerSettingsLoaded(UUID)` | Проверить готовность фильтра |
| `boolean isAutobuyerItemEnabled(UUID, Material)` | Разрешена ли автопродажа материала; до загрузки возвращает `false` |
| `void setAutobuyerItemEnabled(Player, Material, boolean)` | Изменить выбор после успешной загрузки; иначе `IllegalStateException`. Изменение применяется сразу, запись в БД выполняется асинхронно |
| `void openAutobuyerMenu(Player)` | Открыть обычное меню `autobuyer` |

`setAutobuyerItemEnabled` вызывайте в потоке игрока (на Bukkit — в основном потоке, на Folia — в потоке региона игрока). Завершение `loadAutobuyerSettings` может происходить в фоновом потоке; перед изменением настроек переключитесь в поток игрока.

### Динамические цены в v4

`BuyerAPI` расширяет `com.agent1k.api.price.PriceAPI`. Пример для плагина с зависимостью от EryBuyer

```java
import com.agent1k.api.EryBuyerAPI;
import com.agent1k.api.price.PriceProvider;
import org.bukkit.Material;
import org.bukkit.plugin.java.JavaPlugin;

public final class DiamondPrices extends JavaPlugin {
    private final PriceProvider prices = (player, material, price) ->
            material == Material.DIAMOND ? price * 1.2 : price;

    @Override
    public void onEnable() {
        EryBuyerAPI.getInstance().registerPriceProvider(prices);
    }

    @Override
    public void onDisable() {
        if (EryBuyerAPI.getInstanceOrNull() != null) {
            EryBuyerAPI.getInstance().unregisterPriceProvider(prices);
        }
    }
}
```

- `getBasePrice(material)` возвращает цену за штуку из обычного меню. `getSellPrice(player, material)` учитывает провайдеры и множитель категории. Оба метода возвращают 0 для материала вне обычной скупки.
- Провайдеры вызываются по порядку регистрации. Первый получает цену из конфига, остальные получают результат предыдущего. Для повышенного спроса берётся собственная базовая цена из `bestmenu.yml`, затем к результату применяются множители категории и спроса.
- Возвращайте положительную конечную цену за штуку. При некорректном значении или `RuntimeException` сохраняется предыдущая цена. Для отключения передайте тот же экземпляр провайдера.
- Цена запрашивается при отрисовке меню и заново в момент продажи. Провайдер должен быстро читать текущую цену из памяти и поддерживать параллельные вызовы на Folia. Учитывайте объём продаж в `PlayerSellEvent`, чтобы просмотры меню не влияли на рынок.

### 4. События

Оба события не отменяемые и вызываются в основном потоке.

**`PlayerSellEvent`** — игрок продал предметы через меню, автоскупку или повышенный спрос.

| Метод | Описание |
|---|---|
| `getPlayer()` | Игрок |
| `getMaterial()` | Материал предмета |
| `getAmount()` | Количество проданного |
| `getPrice()` | Итоговая цена |
| `getPointsEarned()` | Полученные очки |

**`PlayerLevelUpEvent`** — игрок повысил уровень бустера.

| Метод | Описание |
|---|---|
| `getPlayer()` | Игрок |
| `getOldLevel()` | Прошлый уровень |
| `getNewLevel()` | Новый уровень |

```java
import com.agent1k.api.event.PlayerLevelUpEvent;
import com.agent1k.api.event.PlayerSellEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class BuyerListener implements Listener {

    @EventHandler
    public void onSell(PlayerSellEvent event) {
        event.getPlayer().sendMessage("Продано " + event.getAmount() + " " + event.getMaterial()
                + " за " + event.getPrice() + ", очков: " + event.getPointsEarned());
    }

    @EventHandler
    public void onLevelUp(PlayerLevelUpEvent event) {
        event.getPlayer().sendMessage("Уровень " + event.getOldLevel() + " → " + event.getNewLevel());
    }
}
```

Зарегистрируйте слушатель как обычно: `getServer().getPluginManager().registerEvents(new BuyerListener(), this);`

### 5. Аддоны

Аддон — отдельный jar, который EryBuyer загружает при старте из `plugins/EryBuyer/addons/`. Для сборки нужен полный jar EryBuyer (интерфейс `com.agent1k.core.addon.Addon`).

**1) Главный класс:**

```java
import com.agent1k.core.EryBuyer;
import com.agent1k.core.addon.Addon;
import org.jetbrains.annotations.NotNull;

public class MyAddon implements Addon {

    @Override
    public @NotNull String getName() {
        return "MyAddon";
    }

    @Override
    public @NotNull String getVersion() {
        return "1.0";
    }

    @Override
    public void onEnable(@NotNull EryBuyer plugin) {
        plugin.getLogger().info("MyAddon включён");
    }

    @Override
    public void onDisable() {
    }
}
```

У класса должен быть публичный конструктор без аргументов.

**2) Файл `addon.yml`** в корне jar аддона:

```yaml
name: MyAddon
main: com.example.myaddon.MyAddon
version: 1.0
```

`name` и `main` обязательны.

**3)** Положите jar в `plugins/EryBuyer/addons/` и перезапустите сервер. При успехе в консоли появится `Аддон загружен: MyAddon v1.0`.

Аддон загружается через отдельный загрузчик классов с родителем из EryBuyer, поэтому ему доступны классы EryBuyer, Bukkit и зависимости EryBuyer (например Vault). Слушатели событий аддон регистрирует через `plugin` из `onEnable`.

---

## English

The EryBuyer API lets other plugins read player data (booster level, points, multipliers, autobuyer state, leaderboard) and react to sell and level-up events. You can also write addons that EryBuyer loads itself from the `plugins/EryBuyer/addons/` folder.

### 1. Setup

[![](https://jitpack.io/v/Agent1k-1/EryBuyer.svg)](https://jitpack.io/#Agent1k-1/EryBuyer)

Declare EryBuyer in your plugin's `plugin.yml` so it loads first:

```yaml
depend: [EryBuyer]
# or, if the API is optional:
softdepend: [EryBuyer]
```

Add EryBuyer to your project dependencies with the `provided` scope.

Via JitPack:

```xml
<repository>
    <id>jitpack</id>
    <url>https://jitpack.io</url>
</repository>

<dependency>
    <groupId>com.github.YOUR_ACCOUNT</groupId>
    <artifactId>EryBuyer</artifactId>
    <version>v4</version>
    <scope>provided</scope>
</dependency>
```

### 2. Getting the API

The API is registered in EryBuyer's `onEnable()` and unregistered when it shuts down.

```java
import com.agent1k.api.BuyerAPI;
import com.agent1k.api.EryBuyerAPI;

BuyerAPI api = EryBuyerAPI.getInstance();
```

- `EryBuyerAPI.getInstance()` throws `IllegalStateException` if the API is not registered yet.
- `EryBuyerAPI.getInstanceOrNull()` returns `null` if EryBuyer is not loaded. Use it when EryBuyer is a `softdepend`.

Call the API after EryBuyer has enabled (in your plugin's `onEnable()` when using `depend`; not in static fields or constructors).

### 3. `BuyerAPI` methods

| Method | Description |
|---|---|
| `int getBoosterLevel(UUID)` | Player's current booster level |
| `long getPoints(UUID)` | Player's total points |
| `void addPoints(Player, long)` | Add points; levels the player up when a threshold is reached and fires `PlayerLevelUpEvent`. Data is saved asynchronously |
| `double getMoneyMultiplier(UUID)` | Player's money multiplier |
| `double getBoosterMultiplier(UUID)` | Player's booster multiplier |
| `boolean isAutobuyerEnabled(Player)` | Whether the autobuyer is on |
| `void toggleAutobuyer(Player)` | Toggle the autobuyer |
| `List<Map.Entry<String, Long>> getTopPoints()` | Leaderboard by points (name → points) |
| `void registerAddon(Addon)` | Register an addon |
| `void unregisterAddon(String)` | Unregister an addon by name |
| `Collection<Addon> getAddons()` | Registered addons |

Example:

```java
BuyerAPI api = EryBuyerAPI.getInstance();
UUID uuid = player.getUniqueId();

int level = api.getBoosterLevel(uuid);
long points = api.getPoints(uuid);
double multiplier = api.getMoneyMultiplier(uuid);

api.addPoints(player, 100);

if (!api.isAutobuyerEnabled(player)) {
    api.toggleAutobuyer(player);
}
```

Call `addPoints` and `toggleAutobuyer` from the main server thread.

### Dynamic prices in v4

Use the local v4 jar until the `v4` tag is available on JitPack. `BuyerAPI` extends `com.agent1k.api.price.PriceAPI`. Register a `PriceProvider` with `api.registerPriceProvider(provider)` and pass the same instance to `api.unregisterPriceProvider(provider)` on disable.

```java
PriceProvider provider = (player, material, price) ->
        material == Material.DIAMOND ? price * 1.2 : price;
```

`getBasePrice(material)` reads the regular unit price. `getSellPrice(player, material)` includes providers and the category multiplier. Both return zero for materials outside regular menus. Providers run in registration order before multipliers. High-demand offers start from their own configured base price and retain the demand multiplier. Invalid results and runtime exceptions leave the previous price in place.

Menus and sales query prices independently. Keep providers fast, thread-safe and free of side effects. Track actual sales through `PlayerSellEvent`.

### 4. Events

Both events are not cancellable and are fired on the main thread.

**`PlayerSellEvent`** — a player sold items through the regular menu, the autobuyer or a high-demand offer.

| Method | Description |
|---|---|
| `getPlayer()` | The player |
| `getMaterial()` | Item material |
| `getAmount()` | Amount sold |
| `getPrice()` | Total price |
| `getPointsEarned()` | Points earned |

**`PlayerLevelUpEvent`** — a player's booster level went up.

| Method | Description |
|---|---|
| `getPlayer()` | The player |
| `getOldLevel()` | Previous level |
| `getNewLevel()` | New level |

```java
import com.agent1k.api.event.PlayerLevelUpEvent;
import com.agent1k.api.event.PlayerSellEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class BuyerListener implements Listener {

    @EventHandler
    public void onSell(PlayerSellEvent event) {
        event.getPlayer().sendMessage("Sold " + event.getAmount() + " " + event.getMaterial()
                + " for " + event.getPrice() + ", points: " + event.getPointsEarned());
    }

    @EventHandler
    public void onLevelUp(PlayerLevelUpEvent event) {
        event.getPlayer().sendMessage("Level " + event.getOldLevel() + " → " + event.getNewLevel());
    }
}
```

Register the listener as usual: `getServer().getPluginManager().registerEvents(new BuyerListener(), this);`

### 5. Addons

An addon is a separate jar that EryBuyer loads at startup from `plugins/EryBuyer/addons/`. Building one requires the full EryBuyer jar (the `com.agent1k.core.addon.Addon` interface).

**1) Main class:**

```java
import com.agent1k.core.EryBuyer;
import com.agent1k.core.addon.Addon;
import org.jetbrains.annotations.NotNull;

public class MyAddon implements Addon {

    @Override
    public @NotNull String getName() {
        return "MyAddon";
    }

    @Override
    public @NotNull String getVersion() {
        return "1.0";
    }

    @Override
    public void onEnable(@NotNull EryBuyer plugin) {
        plugin.getLogger().info("MyAddon enabled");
    }

    @Override
    public void onDisable() {
    }
}
```

The class must have a public no-argument constructor.

**2) `addon.yml`** at the root of the addon jar:

```yaml
name: MyAddon
main: com.example.myaddon.MyAddon
version: 1.0
```

`name` and `main` are required.

**3)** Put the jar into `plugins/EryBuyer/addons/` and restart the server. On success the console prints `Аддон загружен: MyAddon v1.0`.

The addon is loaded through its own class loader whose parent is EryBuyer's, so it can use EryBuyer, Bukkit and EryBuyer's dependency classes (for example Vault). Register event listeners from the addon using the `plugin` instance passed to `onEnable`.


### Действия кнопок меню

В `menu-settings` и `item-settings` действия задаются отдельно для каждого клика:

```yaml
left_click_action:
  - '[sell] 1'
right_click_action:
  - '[sell] 64'
shift_left_click_action:
  - '[sell] all'
shift_right_click_action:
  - '[sell] all'
```

`[sell]` принимает положительное целое количество или `all`. Продажа указанного количества требует наличия всех предметов. Цены и награды остаются в параметрах предмета. В меню повышенного спроса действия задаются у шаблона со списком слотов, лимиты продаж сохраняются.

Обычные кнопки используют тот же формат:

```yaml
left_click_action:
  - '[sound] BLOCK_ENDER_CHEST_CLOSE'
  - '[openmenu] menu'
```

Также поддерживается `middle_click_action`. Каждый тип клика выполняет только свой список; без списка действий клик ничего не делает. Старый ключ `action` больше не поддерживается: в существующих меню его нужно заменить на нужные `*_click_action`, а предметам добавить действия продажи. Обновлённые примеры находятся в `src/main/resources/menu`.

Q по-прежнему переключает автоскупку предмета встроенной логикой, без акшиона в конфигурации.
