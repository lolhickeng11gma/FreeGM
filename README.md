# FreeGM

Бесплатный 2D-движок в стиле GameMaker для Android. Редактор: Kotlin + Jetpack Compose. Скрипты: Lua (LuaJ).

## Возможности (v0.1)
- Проекты (JSON в `filesDir/projects/<имя>/project.json`)
- Объекты: цвет, размер, события `create`, `step`, `touch` на Lua
- Комнаты: расстановка экземпляров касанием, ластик
- Запуск игры прямо в редакторе

## Lua API
Глобальные: `x`, `y` (позиция экземпляра), `self` (таблица для своих переменных),
`touch_x`, `touch_y`, `room_width`, `room_height`,
`instance_create(имя, x, y)`, `instance_destroy()`. Доступна стандартная библиотека Lua (math, string, table).

## Сборка
Push в `main` → GitHub Actions → APK в Artifacts. Тег `v*` → APK в Releases.

## Экспорт игры в APK (шаблон)
Если в `assets/game.json` внутри APK лежит проект, приложение сразу запускает игру без редактора.
Экспорт = взять APK FreeGM, положить `assets/game.json`, сменить package/название, подписать.
В Termux: `pkg install apktool apksigner` (или zipalign + apksigner из build-tools).

## Дальше
Спрайты-картинки, звук, коллизии, физика, анимации, тайлы, визуальные блоки, автоматический экспорт на устройстве.
