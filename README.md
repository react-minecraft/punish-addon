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

- Аддон для плагина [React](https://github.com/react-minecraft/plugin): выдаёт наказания командой и перед этим
  проигрывает над игроком анимацию из частиц.
- Типы наказаний (`kick`, `ban`, `mute`) и их команды задаются в `main-config.yml`.
- Исходная сцена `holyworld` по-прежнему читает `animations/holyworld.yml`. В версии 2.0.0 десять дополнительных сцен вынесены в `animations/scenes.yml`.

## Команды

| Команда | Право |
|---|---|
| `/react punish <тип> [анимация] <игроки> <причина>` | `react.punish.<тип>` |
| `/react punish preview <сцена>` | `react.punish.preview`, только из игры |

Предпросмотр показывает одну из десяти новых сцен на самом отправителе без исполнения действий наказания. Если старый конфиг содержит собственный тип `preview`, он сохраняет приоритет и команда предпросмотра не регистрируется.

| Группа | ID |
|---|---|
| Частицы | `spiral`, `pulse`, `orbit`, `clock`, `papers`, `sparks` |
| Display на Bukkit с 1.19.4, иначе частицы | `cell`, `tnt`, `anvil`, `meteor` |

Виртуальные объекты показываются выбранным зрителям без установки настоящих блоков. Взрывы только визуальные. Редактируйте `duration` (10–600 тиков), `impact` (от 5 до последнего тика), `radius`, `degrees-per-tick`, `primary`, `secondary` и `dust-size`. В реализации Bukkit также доступны `sound` и `max-viewers` (1–64, включая цель). `enabled: false` отключает сцену. После правки выполните `/react reload`.

- Команда своя, на Cloud API плагина: её имя задаёт `settings.command`, плагин снимает её вместе с аддоном.
- `<игроки>` — ник или селектор (`@a`, `@p`).
- `[анимация]` спрашивается, только если у типа стоит `need-to-select-in-command: true`.
- `/react reload` перечитывает конфиги и пересобирает команду.
- Если игрок вышел во время анимации, действия выполнятся, когда он зайдёт, пока аддон загружен.

### Метеорит

`/react punish preview meteor` показывает два вращающихся кольца у ног. Красный бетон образует дуги и стрелки, красное стекло чередуется с бетоном во внутреннем кольце. Перед ударом знак стягивается к центру. После падения ядра от точки удара расходятся осколки и волна магмы.

В `animations/scenes.yml` у `meteor` параметр `radius` меняет масштаб знака и волны, `degrees-per-tick` задаёт базовую скорость, отрицательное значение меняет направление. Время удара задаёт `impact`. На старых клиентах используются кольца из частиц.

## Конфиг

```yaml
settings:
  command: punish   # /react punish; старый ключ argument-literal тоже читается

types:
  kick:
    animation:
      need-to-select-in-command: true
      selected: holyworld
    actions:
      - '[console] kick {player.name} {reason}'
```

В действиях доступны `{player.name}`, `{player.uuid}` и `{reason}` (старое `{context.input-after-type}` тоже работает).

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
