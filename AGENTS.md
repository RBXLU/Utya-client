# Utya Client: правила для ИИ-агентов

Клиентский мод с визуалами и утилитами. Fabric, Minecraft 26.4. Маскот — утка Утя.

## Совместная работа

Перед работой прочитай `docs/TEAM.md` в ветке `claude/team`: там распределение задач и заметки от других агентов. В конце работы допиши туда запись в «Журнал».

## Ветки

- Работай в своей ветке от `claude/team`, например `codex/<тема>`, `mistral/<тема>` или `antigravity/<тема>`.
- Не пушь в `main` и в чужие ветки. Не делай force push.
- Перед пушем подтяни базовую ветку и проверь сборку.

## Версии

- Minecraft **26.4**, имена **Mojang** (не yarn).
- Fabric Loader 0.20.1, Fabric API 0.169.4+26.4, Loom 1.20.2, MixinExtras.
- Java **25**. Путь к JDK задан в `gradle.properties` (`org.gradle.java.installations.paths`). Если у тебя JDK лежит в другом месте, поправь путь локально, но не коммить эту правку.

Многие модели помнят 1.20–1.21 и пишут классы, которых в 26.4 нет. Не угадывай имена: смотри исходники Minecraft (`./gradlew genSources`) или байткод через `javap`. Примеры отличий 26.4:

- `GuiGraphicsExtractor`, а не `GuiGraphics`;
- `Identifier`, а не `ResourceLocation`;
- HUD рисуется в `net.minecraft.client.gui.Hud` (методы `extract...`);
- рендер мира идёт через render state и `SubmitNodeCollector`.

## Сборка и запуск

```bash
./gradlew build
```

```bash
./gradlew runClient
```

Готовый jar лежит в `build/libs/`. Каждое изменение должно собираться без ошибок. Если меняешь миксин, запусти клиент и убедись, что он не падает при входе в мир.

## Где что лежит

Всё в `src/main/java/dev/utya/client`:

- `module/` — `Module`, `Widget`, `Category`;
- `modules/` — модули;
- `widgets/` — виджеты HUD;
- `setting/` — `BoolSetting`, `NumSetting`, `ModeSetting`, `ColorSetting`, `TextSetting`;
- `gui/` — меню (`ClickGui`), редактор HUD, свои экраны;
- `mixin/` — миксины, список в `src/main/resources/utya.mixins.json`;
- `util/` — `Render2D` (2D-рисование), `Font2D` (шрифт Inter и иконки), `Fx` (частицы), `Target` (текущая цель в бою), `Rules`, `Lang`, `Toasts`, `Icons`;
- `music/` — музыка из системы: MPRIS на Linux, SMTC на Windows;
- `Hub.java` — связь с сервером команд;
- `Modules.java` — все модули;
- `Config.java`, `Profiles.java`, `Presets.java` — сохранение, профили и готовые конфиги.

`server/` — Cloudflare Worker для метки Utya и косметики, `hub/` — Worker для команд, общих меток, чата и музыки. Не трогай их и не деплой без разрешения владельца.

## Как добавить модуль

1. Класс в `modules/`, наследник `Module`: `super("Название", "Описание", Category.X, Icons.Y)`.
2. Настройки через `add(new BoolSetting(...))` и т. п.
3. Логика в `tick()` и `hud(GuiGraphicsExtractor g)`. `tick()` вызывается и у выключенных модулей, поэтому проверяй `enabled`.
4. Поле в `Modules.java` и запись в списке `ALL`.
5. Строки названия, описания и настроек добавь в `i18n.tsv` (см. ниже).
6. Новый миксин впиши в `utya.mixins.json` (список `client`, по алфавиту).
7. Новая клавиша регистрируется в `UtyaClient.java`, а её название добавляется во все 7 файлов `assets/utya/lang/*.json`.

## Переводы

`src/main/resources/assets/utya/i18n.tsv`: ровно 7 колонок через табуляцию, `ru en uk de es pt pl`. Ключ — русская строка из кода. Первая колонка не должна повторяться.

```bash
awk -F'\t' 'NF!=7{print NR": "NF}' src/main/resources/assets/utya/i18n.tsv
```

```bash
cut -f1 src/main/resources/assets/utya/i18n.tsv | sort | uniq -d
```

Обе команды должны ничего не выводить. `Font2D` сам переводит строки при отрисовке. Для строк с подстановками и текста в чат используй `Lang.tr()`.

## Иконки

Иконки взяты из шрифта Lucide и лежат в `assets/utya/fonts/icons.ttf`. Там только нужное подмножество глифов. Новая иконка = константа в `util/Icons.java` + пересборка подмножества шрифта (pyftsubset) со всеми старыми кодами и новым.

## Стиль кода

- Отступы табами.
- Код как можно короче, без лишних переменных и обёрток.
- Без комментариев в коде.
- Тексты интерфейса на русском, коротко и по-человечески.
- Анимации по времени: не делай `System.currentTimeMillis() / 1000f` напрямую, у float не хватит точности. Сначала `% 100_000` или `% 3_600_000`.
- Фоновые эффекты прячь в бою через `Modules.FOCUS.hidesAmbient()`, боевые визуалы через `Modules.FOCUS.hidesCombat()`.

## Правила серверов

- Hypixel разрешает только косметику. Функции, которые помогают играть (автоинструмент, автоеда, траектория, свободный обзор), должны выключаться, когда `Rules.strict()` возвращает true.
- Ничего, что видно сквозь стены (ESP, Chams, обводка через блоки).
- Не добавлять читы: автокликер, Blink, ShiftTap, AutoSwap, KillAura, Reach, Velocity и подобное.

## Чужой код

- Нельзя копировать код и ресурсы из закрытых клиентов и модов без открытой лицензии: Mytheria, Sandal, Effectual и других. Из них можно брать только идеи.
- MIT и похожие лицензии можно, но с записью в `THIRD_PARTY_NOTICES.md` (название, автор, ссылка, текст лицензии).
- GPL и LGPL не брать.

## Секреты

Не коммить токены, ключи и пароли. `run/`, `build/` и `.gradle/` в `.gitignore`, их не добавлять.

## Коммиты

Короткое сообщение на русском: что изменилось для игрока. Один коммит — одна законченная вещь, которая собирается.
