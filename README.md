# EryBuyer API

[![Версия на JitPack](https://jitpack.io/v/Agent1k-1/EryBuyer.svg)](https://jitpack.io/#Agent1k-1/EryBuyer)

Начиная с версии **v4**, API EryBuyer поддерживает **динамические цены**. Теперь плагины и аддоны могут менять цену предмета в зависимости от объёма продаж, времени или условий для конкретного игрока. Скупщик учитывает эту цену в меню, при ручной продаже, в автоскупке и в разделе повышенного спроса.

В v4 также можно начислять очки отдельным категориям, управлять автопродажей каждого материала и отслеживать продажи предметов повышенного спроса через `PlayerSellEvent`.

[Подключение](#подключение) · [Динамические цены](#динамические-цены) · [Категории](#категории) · [Автоскупка](#автоскупка) · [События](#события) · [Аддоны](#аддоны) · [Меню](#меню)

## Подключение

Для разработки подключите EryBuyer как зависимость только для компиляции. На сервере установите EryBuyer v4, Vault и совместимый с Vault плагин экономики. Для плейсхолдеров `%buyer_…%` дополнительно понадобится PlaceholderAPI.

### Maven

Добавьте репозиторий и зависимость в соответствующие разделы `pom.xml`.

```xml
<repositories>
    <repository>
        <id>jitpack</id>
        <url>https://jitpack.io</url>
    </repository>
</repositories>

<dependencies>
    <dependency>
        <groupId>com.github.Agent1k-1</groupId>
        <artifactId>EryBuyer</artifactId>
        <version>v4</version>
        <scope>provided</scope>
    </dependency>
</dependencies>
```

### Gradle

```groovy
repositories {
    maven { url 'https://jitpack.io' }
}

dependencies {
    compileOnly 'com.github.Agent1k-1:EryBuyer:v4'
}
```

### Доступ к API

В `plugin.yml` вашего плагина выберите один из двух вариантов.

**Обязательная зависимость** — если без EryBuyer ваш плагин не сможет работать.

```yaml
depend: [EryBuyer]
```

**Необязательная зависимость** — если ваш плагин может работать и без EryBuyer.

```yaml
softdepend: [EryBuyer]
```

Для обоих вариантов импортируйте классы API.

```java
import com.agent1k.api.BuyerAPI;
import com.agent1k.api.EryBuyerAPI;
```

При `softdepend` сначала проверьте, включён ли EryBuyer. Если API ещё не зарегистрирован, `getInstanceOrNull()` вернёт `null`.

```java
if (getServer().getPluginManager().isPluginEnabled("EryBuyer")) {
    BuyerAPI api = EryBuyerAPI.getInstanceOrNull();
    if (api != null) {
        getLogger().info("Интеграция с EryBuyer доступна");
    }
}
```

При `depend` получите экземпляр `BuyerAPI` в методе `onEnable()` или позже.

```java
BuyerAPI api = EryBuyerAPI.getInstance();
```

До регистрации API вызов `getInstance()` выбрасывает `IllegalStateException`.

## Динамические цены

`BuyerAPI` наследует методы `PriceAPI`. Свою формулу цены можно подключить через `PriceProvider`.

| Метод | Назначение |
|---|---|
| `double getBasePrice(Material)` | Получить базовую цену одной штуки в обычном меню |
| `double getSellPrice(Player, Material)` | Узнать цену одной штуки для игрока с учётом провайдеров и множителя категории |
| `void registerPriceProvider(PriceProvider)` | Подключить свой расчёт цены |
| `void unregisterPriceProvider(PriceProvider)` | Отключить его, передав тот же экземпляр провайдера |

Оба метода чтения цены возвращают `0`, если материал отсутствует в обычной скупке. Для повышенного спроса EryBuyer берёт отдельную базовую цену из [bestmenu.yml](src/main/resources/menu/bestmenu.yml) и дополнительно применяет множитель спроса.

### Как рассчитывается выплата

1. Первый провайдер получает игрока, материал и базовую цену за штуку. Следующие провайдеры получают результат предыдущего в порядке регистрации.
2. Скупщик применяет множитель категории. Для предметов повышенного спроса он также учитывает действующий множитель спроса.
3. При продаже скупщик умножает итоговую цену за штуку на количество проданных предметов.

Например, при базовой цене 100 монет провайдер снижает цену на 10% до 90 монет. С множителем категории ×1,2 игрок получит 108 монет за штуку или 6 912 монет за 64 штуки. Для обычной продажи `getSellPrice` уже вернёт 108.

### Пример плагина с динамической ценой

Когда игроки суммарно продадут 1 000 алмазов, цена следующих продаж алмазов снизится на 10%. Для остальных материалов цена останется прежней. В этом примере счётчик хранится в памяти и обнуляется при перезапуске.

```java
package example.market;

import com.agent1k.api.BuyerAPI;
import com.agent1k.api.EryBuyerAPI;
import com.agent1k.api.event.PlayerSellEvent;
import com.agent1k.api.price.PriceProvider;
import java.util.concurrent.atomic.AtomicLong;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

public final class DiamondMarket extends JavaPlugin implements Listener {
    private final AtomicLong sold = new AtomicLong();
    private final PriceProvider prices = (player, material, price) ->
            material == Material.DIAMOND && sold.get() >= 1_000 ? price * 0.9 : price;
    private BuyerAPI api;

    @Override
    public void onEnable() {
        api = EryBuyerAPI.getInstance();
        api.registerPriceProvider(prices);
        getServer().getPluginManager().registerEvents(this, this);
    }

    @EventHandler
    public void onSell(PlayerSellEvent event) {
        if (event.getMaterial() == Material.DIAMOND) {
            sold.addAndGet(event.getAmount());
        }
    }

    @Override
    public void onDisable() {
        if (api != null) api.unregisterPriceProvider(prices);
    }
}
```

Файл `plugin.yml` для этого примера

```yaml
name: DiamondMarket
version: '1.0'
main: example.market.DiamondMarket
api-version: '1.16'
depend: [EryBuyer]
```

> EryBuyer запрашивает цену при обновлении меню и повторно при продаже. Меняйте счётчики продаж только в обработчике `PlayerSellEvent`, иначе просмотр меню повлияет на цену.

Храните данные для расчёта в памяти. На Folia провайдер может вызываться одновременно для нескольких игроков. Возвращайте положительное конечное число. Если провайдер вернёт ноль, отрицательное значение, `NaN`, бесконечность или выбросит `RuntimeException`, скупщик сохранит предыдущую цену.

## Категории

Каждая категория имеет собственные очки, уровни и множители. Идентификаторы задаются в [categories.yml](src/main/resources/categories.yml). В стандартной конфигурации доступны `mine`, `farma`, `mob` и `food`.

| Метод | Назначение |
|---|---|
| `long getPoints(UUID)` | Получить сумму очков по всем категориям |
| `void addPoints(Player, String, long)` | Начислить очки по ID категории, даже если меню закрыто |
| `void addPoints(Player, long)` | Начислить очки категории открытого меню. Если категория не определена, начисления не будет |
| `int getBoosterLevel(UUID)` | Получить наивысший уровень игрока среди всех категорий |
| `double getMoneyMultiplier(UUID)` | Получить наибольший множитель среди категорий игрока |
| `double getBoosterMultiplier(UUID)` | Получить то же значение, что и у `getMoneyMultiplier` |
| `List<Map.Entry<String, Long>> getTopPoints()` | Получить до 100 игроков по сумме очков. Ключ содержит UUID в виде строки, значение — количество очков |

Например, за выполнение задания шахтёра можно начислить 100 очков в категорию `mine`.

```java
api.addPoints(player, "mine", 100);
long total = api.getPoints(player.getUniqueId());
```

Для расчёта стоимости конкретного предмета используйте `getSellPrice`. Наибольший множитель игрока может относиться к другой категории.

### Цены в меню

После повышения уровня категории цены в открытом меню игрока обновляются на следующем тике. Переоткрывать меню или устанавливать аддон для этого не нужно. Продажа, за которую игрок получил новый уровень, оплачивается по прежней цене. Новый множитель действует со следующей продажи.

| Плейсхолдеры | Что видит игрок |
|---|---|
| `%prince-x1%` и `%prince-x64%` | Цену за 1 и 64 предмета с учётом множителя категории и подключённых провайдеров цен |
| `%custom-item-price-x1%` и `%custom-item-price-x64%` | Цену за 1 и 64 предмета с дополнительным множителем повышенного спроса |

Цена за 64 предмета рассчитывается из итоговой цены за штуку. Например, при базовой цене алмаза 325 монет и множителе категории ×1,1 меню покажет 357,50 за один алмаз и 22 880 за 64.

## Автоскупка

Общий переключатель управляет автоскупкой целиком. Фильтр определяет, какие материалы игрок разрешил продавать. Настройки каждого игрока сохраняются в SQLite или MySQL.

| Метод | Назначение |
|---|---|
| `boolean isAutobuyerEnabled(Player)` | Проверить, включена ли автоскупка |
| `void toggleAutobuyer(Player)` | Переключить общий режим |
| `CompletableFuture<Void> loadAutobuyerSettings(UUID)` | Асинхронно загрузить фильтр игрока |
| `boolean isAutobuyerSettingsLoaded(UUID)` | Проверить готовность фильтра |
| `boolean isAutobuyerItemEnabled(UUID, Material)` | Проверить разрешение на продажу материала. До загрузки возвращает `false` |
| `void setAutobuyerItemEnabled(Player, Material, boolean)` | Изменить фильтр после загрузки. До загрузки выбрасывает `IllegalStateException` |
| `void openAutobuyerMenu(Player)` | Открыть [меню автоскупки](src/main/resources/menu/autobuyer.yml) |

Чтобы запретить автопродажу алмазов при уже загруженном фильтре, вызовите следующий код в потоке игрока.

```java
if (api.isAutobuyerSettingsLoaded(player.getUniqueId())) {
    api.setAutobuyerItemEnabled(player, Material.DIAMOND, false);
}
```

Если фильтр ещё не готов, дождитесь успешного завершения `loadAutobuyerSettings`. Загрузка может завершиться в фоновом потоке. Перед изменением настроек вернитесь в поток игрока. На Bukkit это основной поток сервера, на Folia — поток региона игрока. Это же правило действует для `addPoints` и `toggleAutobuyer`.

## События

Оба события вызываются после изменения данных. Отменить их нельзя.

| Событие | Когда вызывается | Доступные данные |
|---|---|---|
| `PlayerSellEvent` | После ручной продажи, автоскупки или продажи по повышенному спросу | `getPlayer()`, `getMaterial()`, `getAmount()`, `getPrice()`, `getPointsEarned()` |
| `PlayerLevelUpEvent` | При повышении уровня категории | `getPlayer()`, `getOldLevel()`, `getNewLevel()` |

`PlayerSellEvent.getPrice()` возвращает сумму за всю продажу. Чтобы узнать цену одной штуки в этой сделке, разделите сумму на `getAmount()`. Событие `PlayerLevelUpEvent` передаёт уровни без идентификатора категории.

В [примере плагина](#пример-плагина-с-динамической-ценой) показана регистрация слушателя продаж. Для уведомления о повышении уровня добавьте в тот же класс ещё один обработчик и импортируйте `com.agent1k.api.event.PlayerLevelUpEvent`.

```java
@EventHandler
public void onLevelUp(PlayerLevelUpEvent event) {
    event.getPlayer().sendMessage("Уровень категории повышен до " + event.getNewLevel());
}
```

## Аддоны

EryBuyer загружает аддоны из папки `plugins/EryBuyer/addons/`. Для такого расширения нужен класс, который реализует `com.agent1k.core.addon.Addon` и имеет публичный конструктор без аргументов.

Пример аддона, который повышает цену пшеницы на 15%

```java
package example.farm;

import com.agent1k.api.EryBuyerAPI;
import com.agent1k.api.price.PriceProvider;
import com.agent1k.core.EryBuyer;
import com.agent1k.core.addon.Addon;
import org.bukkit.Material;

public final class FarmBonus implements Addon {
    private final PriceProvider prices = (player, material, price) ->
            material == Material.WHEAT ? price * 1.15 : price;

    @Override
    public String getName() {
        return "FarmBonus";
    }

    @Override
    public String getVersion() {
        return "1.0";
    }

    @Override
    public void onEnable(EryBuyer plugin) {
        EryBuyerAPI.getInstance().registerPriceProvider(prices);
    }

    @Override
    public void onDisable() {
        EryBuyerAPI.getInstance().unregisterPriceProvider(prices);
    }
}
```

Поместите `addon.yml` в корень JAR аддона. Поле `main` должно содержать полное имя класса.

```yaml
name: FarmBonus
main: example.farm.FarmBonus
version: '1.0'
```

Скопируйте JAR в `plugins/EryBuyer/addons/` и перезапустите сервер. EryBuyer сам вызовет `onEnable` и зарегистрирует аддон. При выключении он вызовет `onDisable` и удалит запись из реестра.

### Реестр аддонов

Для работы с реестром используется интерфейс `com.agent1k.api.addon.Addon`. Он предоставляет имя и версию аддона.

| Метод | Назначение |
|---|---|
| `void registerAddon(Addon)` | Добавить запись об аддоне |
| `void unregisterAddon(String)` | Удалить запись по имени |
| `Collection<Addon> getAddons()` | Получить зарегистрированные аддоны |

## Меню

В разделах `menu-settings` и `item-settings` каждому типу клика можно назначить свой список действий. Примеры конфигураций находятся в [папке menu](src/main/resources/menu).

```yaml
left_click_action:
  - '[sell] 1'
right_click_action:
  - '[sell] 64'
shift_left_click_action:
  - '[sell] all'
shift_right_click_action:
  - '[sell] all'
middle_click_action:
  - '[openmenu] autobuyer'
```

Для продажи фиксированного количества у игрока должно быть достаточно предметов. В [меню повышенного спроса](src/main/resources/menu/bestmenu.yml) действует общий лимит для всех игроков. Действие `[sell] all` продаст не больше оставшегося лимита.

| Действие | Результат |
|---|---|
| `[openmenu] menu` | Открыть главное меню |
| `[toggleautobuyer]` | Переключить автоскупку |
| `[autobuyeritems] enable` / `[autobuyeritems] disable` | Разрешить или запретить автопродажу всех известных материалов |
| `[buy] temp-money-x2` | Купить товар по ID из [shop.yml](src/main/resources/shop/shop.yml) |
| `[sound] BLOCK_ENDER_CHEST_CLOSE` | Воспроизвести звук |
| `[message] &aГотово` | Отправить сообщение игроку |
| `[command] spawn` | Выполнить команду от имени игрока |
| `[close]` | Закрыть меню |

В обычных категориях игрок с правом `erybuyer.autobuyer` может навести курсор на предмет и нажать **Q**, чтобы переключить его автопродажу. В меню повышенного спроса эта клавиша отключена. Для показа состояния добавьте `%autobuyer_item_status%` в `lore`. Тексты статусов задаются в [messages.yml](src/main/resources/messages.yml) ключами `placeholder.enable-item-autobuyer` и `placeholder.disable-item-autobuyer`.
