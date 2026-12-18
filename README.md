# Brass Diver

Brass Diver — мод для **Minecraft Java 1.19.2 / Forge 43.5.2**, добавляющий глубоководного противника в латном костюме, процедурную анимацию, три атаки, физический гарпун и loot.

## Сборка

Требуется **JDK 17**. Gradle wrapper включён в репозиторий; отдельная установка Gradle не нужна.

```bash
./gradlew build --no-daemon
```

Готовый mod JAR появится в `build/libs/`. Для запуска из разработки:

```bash
./gradlew runClient --no-daemon
./gradlew runServer --no-daemon
./gradlew runGameTestServer --no-daemon
```

Для dedicated server перед первым запуском примите EULA в `run/eula.txt`.

## Готовый JAR из CI

Откройте [workflow Build](https://github.com/malorianXD/malorianXD/actions/workflows/build.yml), выберите последний успешный run для ветки `arena/a9b7d869-malorianxd` и скачайте artifact **`brassdiver-jar`** в разделе **Artifacts**. В workflow также выполняется `jar tf` для проверки классов, метаданных, текстуры и звукового манифеста. Артефакты Actions хранятся ограниченное время; для постоянной копии соберите JAR локально командой выше.

Поместите JAR в каталог `mods` установки Minecraft с Forge **1.19.2**, версия Forge — **43.5.2 или совместимая из диапазона `[43.5.2,44)`**.

## Игровое содержание

- Противник естественно добавляется в biome **Deep Dark** с weight `2`, по одному существу за спавн; действуют обычные правила тёмного места и не-Peaceful difficulty.
- В creative-инвентаре есть **Brass Diver Spawn Egg** (вкладка Miscellaneous).
- Команды для проверки:

  ```text
  /summon brassdiver:brass_diver ~ ~ ~
  /give @p brassdiver:brass_diver_spawn_egg
  ```

- **CRUSH** — ближний захват с уроном, замедлением и подтягиванием цели.
- **HARPOON** — отдельная сущность-снаряд с уроном и эффектами при попадании.
- **PRESSURE_BURST** — радиальный выброс давления с уроном, отталкиванием и эффектами.
- При убийстве игроком выпадают **2–5 copper ingot** и **1–3 prismarine crystals**.

## Проверки

CI выполняет реальную ForgeGradle-сборку, проверку содержимого JAR, запуск dedicated server, headless-инициализацию клиента (LWJGL/OpenGL и sound engine) и шесть серверных GameTests:

1. атрибуты и размеры сущности;
2. урон и slowness от CRUSH;
3. создание физического HARPOON и попадание по цели;
4. урон и weakness от PRESSURE_BURST;
5. запуск CRUSH через настоящий combat goal;
6. загрузка loot table, диапазоны дропа и условие `killed_by_player`.

GameTests используют настоящий `ServerLevel`, сущности и projectile tick loop. Headless client smoke **не заменяет ручной визуальный осмотр**: модель/UV, анимации, звуки в реальном клиенте, естественный спавн в Deep Dark и игровой баланс всё ещё стоит проверить в обычном Forge client.
