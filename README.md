<div align="center">

<a href="https://git.io/typing-svg"><img src="https://readme-typing-svg.demolab.com?font=Manrope&weight=700&size=38&pause=1000&color=D97706&background=FFFFFF00&center=true&vCenter=true&width=700&lines=Punish+Addon" alt="Punish Addon Typing SVG"/></a>

<p>Наказания с анимацией для React</p>

<p>
  <a href="https://github.com/react-minecraft/punish-addon/blob/master/LICENSE">
    <img src="https://img.shields.io/github/license/react-minecraft/punish-addon?style=plastic&logo=opensourceinitiative&logoColor=white" alt="License">
  </a>
  <a href="https://github.com/react-minecraft/punish-addon/actions/workflows/build.yml">
    <img src="https://img.shields.io/github/actions/workflow/status/react-minecraft/punish-addon/build.yml?branch=master&style=plastic&logo=github&logoColor=white" alt="Build">
  </a>
</p>

<p>
  <a href="https://react-ac.space"><img src="https://img.shields.io/badge/Website-EB2544?style=plastic&logo=googlechrome&logoColor=white" alt="Website"/></a>
  <a href="https://t.me/react_ac"><img src="https://img.shields.io/badge/Telegram-26A5E4?style=plastic&logo=telegram&logoColor=white" alt="Telegram"/></a>
  <a href="https://t.me/react_ac_support"><img src="https://img.shields.io/badge/Support-555555?style=plastic&logo=telegram&logoColor=white" alt="Support"/></a>
</p>

</div>

---

## Что это?

- Аддон [React](https://github.com/react-minecraft/plugin) проигрывает выбранную сцену и запускает действие в момент удара или в конце.
- Типы наказаний (`kick`, `ban`, `mute`) и их команды задаются в `main-config.yml`.
- Исходная сцена `holyworld` по-прежнему читает `animations/holyworld.yml`. В версии 2.0.0 десять дополнительных сцен вынесены в `animations/scenes.yml`.

## Команды

| Команда | Право |
|---|---|
| `/react punish <тип> [анимация] <игроки> <причина>` | `react.punish.<тип>` |
| `/react punish preview` | `react.punish.preview`, галерея или кнопки в чате |
| `/react punish preview random` | `react.punish.preview`, случайный предпросмотр |
| `/react punish preview <сцена>` | `react.punish.preview`, только из игры |
| `/react punish kick Alex Причина` | `react.punish.kick`, случайная сцена на новом конфиге |
| `/react punish kick anvil Alex Причина` | `react.punish.kick`, ручной выбор |
| `/react punish auto kick Alex Причина` | `react.punish.kick`, принудительный случайный выбор |

Предпросмотр показывает одну из десяти новых сцен на самом отправителе без исполнения действий наказания. Если старый конфиг содержит собственный тип `preview`, он сохраняет приоритет и команда предпросмотра не регистрируется.

| Группа | ID |
|---|---|
| Винт из двух лент, пульс, три орбиты | `spiral`, `pulse`, `orbit` |
| Циферблат, летающие листы с книгой, призма | `clock`, `papers`, `sparks` |
| Камера с замком, взрыв, наковальня, падение метеорита | `cell`, `tnt`, `anvil`, `meteor` |

### Как выбирается сцена

В новых установках `kick`, `ban` и `mute` используют разные подборки. При каждом наказании выбирается одна из доступных сцен с учётом веса. Для кика и бана пропускаются последние две случайные сцены этого типа, для мута — последняя. Если осталась одна сцена, она доступна всегда. Ручной выбор, просмотр и реальные наказания не влияют на очереди друг друга. Для группы игроков выбор выполняется отдельно для каждого. Отключённые сцены исключаются. Даже пустая подборка не блокирует команду наказания.

```yaml
types:
  kick:
    execute-at: impact
    animation:
      need-to-select-in-command: false
      selected: random
      random:
        avoid-last: 2
        weights: {meteor: 30, anvil: 24, tnt: 20, cell: 16, pulse: 6, sparks: 4}
    actions:
      - '[console] kick {player.name} {reason}'
```

Значения `weights` от 0 до 1000 относительные, ноль исключает сцену из подборки. Без карты весов все включённые сцены равновероятны. Значение `avoid-last` от 0 до 10 автоматически ограничивается размером доступной подборки. В действиях можно использовать `{scene}` для имени выбранной сцены. Команда `mute` требует установленного плагина модерации.

С Menu API галерея берёт слоты, материалы и подписи из `animations/gallery.yml`. Время удара и длина эффекта считаются по `scenes.yml`. Без Menu доступны кликабельные названия в чате. Предпросмотр сохраняет инвентарь и не запускает действия санкций.

### Кик по порогу React

В совместимом ядре действие `[kick] Причина` из `plugins/React/punishments.yml` отдаёт показ сцены Punish. Решение о кике и само отключение остаются в ядре. Обычная команда `[console] kick ...` обходит сцену. Во время одного автоматического кика повторное пересечение порога не запускает второй показ. При смене игровой сессии старый автоматический кик не переносится на новый вход.

В `settings.rule-kick` можно выключить показ через `enabled: false`, задать `scene: random` или конкретный ID. По умолчанию `inventory: drop` использует политику выпадения для кика. `visual` показывает копии, `off` отключает выброс при срабатывании правила. Если рядом нет активного обработчика, ядро выполняет обычный кик.

### Когда срабатывает наказание

В десяти сценах `execute-at: impact` передаёт действия исполнителю при достижении `impact`. Команда консоли может выполниться на следующем тике. На обычном Bukkit после отключения цели оставшиеся кадры доигрываются для зрителей в точке старта. Вариант `end` ждёт завершения сцены. Исходный `holyworld` сохраняет прежнюю последовательность.

При отсутствии `execute-at` для `kick` и `ban` используется `impact`, для остальных типов — `end`. Существующие настройки `selected` и `need-to-select-in-command` сохраняются. В старых конфигах можно указать `selected: random` или использовать `/react punish auto <тип> <игроки> <причина>`. Если ник совпадает с ID эффекта, используйте форму с `auto`.

### Выпадение предметов при кике и бане

На Bukkit по умолчанию `kick` и `ban` выбрасывают реальные предметы даже на установках со старым конфигом. Это происходит во время анимации, до выполнения команды наказания. Если команда отклонена или игрок вышел раньше, уже выброшенные вещи остаются в мире. Для отключения укажите `settings.stack-drop.types: []` в `main-config.yml`.

```yaml
settings:
  stack-drop:
    types: [kick, ban]
    preview: true
    interval-ticks: 1
    pickup-delay-ticks: 10
    spread: 0.19
    upward-speed: 0.23
    volume: 0.75
```

Во время подъёма игрок теряет содержимое всего инвентаря (41 слот). Сначала опустошается основной инвентарь, затем хотбар, броня и вторая рука. Каждый стак вылетает целиком в своём направлении с отдельным звуком POP. В `preview` видны временные копии, которые нельзя подобрать.

- `interval-ticks` задаёт максимальную паузу между выбросами от 1 до 40 тиков. В стандартных сценах выброс заканчивается за первые 0,75 секунды. При заполненном инвентаре за тик вылетает несколько отдельных стаков. Последний проход подбирает пропущенные при перекладывании вещи и учитывает запреты других плагинов.
- Подбор открывается через `pickup-delay-ticks` тиков после удара, для `holyworld` — после финала. Допустимое значение от 0 до 1200.
- `spread` задаёт горизонтальную скорость от 0 до 0,6, `upward-speed` — начальную вертикальную скорость от 0 до 0,8. `volume` от 0 до 1 умножается на громкость сцены.
- При отмене появления предмета или события выбрасывания слот сохраняется. Другие плагины могут менять правила подбора, объединения и очистки предметов.

### Подъём и свободная камера

Для каждой сцены в `animations/scenes.yml` можно указать:

```yaml
lift:
  height: 1.15
  pull: 0.20
display-details: true
sound: true
volume: 0.8
```

На обычном Bukkit персонаж плавно поднимается и удерживается около центра без телепортации и поворота камеры. В предпросмотре игрок опускается обратно. Высота задаётся в блоках от 0 до 2,4, сила притяжения — от 0 до 0,45. Нулевая высота отключает движение. Учитывается свободное пространство над головой. Подъём пропускается для полёта, транспорта, воды, игрока в воздухе, неподходящего потока и значений `impact` вне диапазона 12–72. Временные модификаторы применяются при наличии поддержки на сервере. Движение в предпросмотре настоящее, поэтому используйте безопасную площадку и выдавайте право только персоналу.

На Bukkit 1.19.4+ с совместимым клиентом все десять сцен поддерживают Display. В облегчённом режиме `display-details: false` остаются частицы, а для часов и бумаги используются виртуальные стойки. На других платформах доступен вариант с частицами. Параметр `volume` от 0 до 1 определяет громкость на Bukkit.

В `cell` решётка собирается из 16 отдельных секций железных прутьев. Графитовая рама фиксирует створки, затем закрывается медный замок. Для просмотра используйте `/react punish preview cell`. Блоки мира остаются на месте.

Виртуальные объекты показываются выбранным зрителям без установки настоящих блоков. Взрывы только визуальные. Редактируйте `duration` (10–600 тиков), `impact` (от 5 до последнего тика), `radius`, `degrees-per-tick`, `primary`, `secondary` и `dust-size`. В реализации Bukkit также доступны `sound` и `max-viewers` (1–64, включая цель). `enabled: false` отключает сцену. После правки выполните `/react reload`.

- Команда своя, на Cloud API плагина: её имя задаёт `settings.command`, плагин снимает её вместе с аддоном.
- `<игроки>` — ник или селектор (`@a`, `@p`).
- При `need-to-select-in-command: true` обязательно укажите ID или `random`. При фиксированной сцене и значении `false` можно разово переопределить её через `/react punish scene <тип> <сцена> <игроки> <причина>`.
- `/react reload` перечитывает конфиги и пересобирает команду.
- Если игрок вышел во время ручной санкции, действия выполнятся, когда он зайдёт, пока аддон загружен. Демонстрации и автоматические кики после переподключения не возобновляются.

### Метеорит

`/react punish preview meteor` показывает два вращающихся кольца у ног. Красный бетон образует дуги и стрелки, красное стекло чередуется с бетоном во внутреннем кольце. Перед ударом знак стягивается к центру. После падения ядра от точки удара расходятся осколки и волна магмы.

В `animations/scenes.yml` у `meteor` параметр `radius` меняет масштаб знака и волны, `degrees-per-tick` задаёт базовую скорость, отрицательное значение меняет направление. Время удара задаёт `impact`. На старых клиентах используются кольца из частиц.

## Конфиг

```yaml
settings:
  command: punish   # /react punish; старый ключ argument-literal тоже читается

types:
  kick:
    execute-at: impact
    animation:
      need-to-select-in-command: true
      selected: holyworld
    actions:
      - '[console] kick {player.name} {reason}'
```

В действиях доступны `{player.name}`, `{player.uuid}`, `{scene}` и `{reason}` (старое `{context.input-after-type}` тоже работает).

## Установка

1. Соберите аддон или скачайте подходящий JAR из [GitHub Releases](https://github.com/react-minecraft/punish-addon/releases/latest). Нужен React с API 2.
2. Выберите вариант под свою платформу (`ReactPunishAddon-<платформа>-<версия>.jar`: `bukkit`, `fabric`, `minestom`, `sponge`) и положите его в каталог аддонов React (`plugins/React/addons/` для Paper/Spigot/Folia, `config/react/addons/` для Fabric).
3. Перезапустите сервер или выполните `/react reboot addons`. Конфиг появится в каталоге данных аддона (`plugins/React/addons/punish-addon/`).

## Сборка

Для сборки всех платформ нужен JDK 25.

```bash
./gradlew build
```

Собирайте вариант под целевой сервер:

- `:platform:bukkit:shadowJar` — Bukkit/Paper/Folia; Paper API 1.16.5 и bytecode Java 16.
- `:platform:fabric:shadowJar` — Fabric 26.2 и Java 25.
- `:platform:sponge:shadowJar` — SpongeAPI 17 и Java 21.
- `:platform:minestom:shadowJar` — Minestom 26.2 и Java 25.

Платформенные JAR находятся в соответствующих `platform/<name>/build/libs/`. `common/build/libs/` содержит только общую часть аддона.

Для запуска именно на JVM 16 также нужен React API с bytecode Java 16 или ниже. Текущий JitPack API собран для Java 17, поэтому эту комбинацию нельзя считать проверенной на JVM 16.

## Лицензия

См. [LICENSE](LICENSE).
