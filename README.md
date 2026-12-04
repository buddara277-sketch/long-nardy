# Длинные нарды (Android)

Классические длинные нарды с ботом пяти уровней сложности. Kotlin + Jetpack Compose, деревянная доска рисуется процедурно на Canvas.

## Возможности

- Полные правила: движение в одну сторону, отсутствие боя, правило полного хода, запрет глухого блока из 6, выбрасывание из дома, оин/марс.
- Игрок всегда белыми и всегда начинает. Голова белых — правый нижний угол, дом — правый верхний.
- Пять уровней бота: Новичок, Любитель, Знаток, Мастер, Гроссмейстер.
- Подсветка ходов, отмена, подсказка, история партии, счёт матча.
- Адаптивная иконка, тёмная «деревянная» тема.

## Сборка APK через GitHub Actions

Workflow `.github/workflows/android.yml` запускается автоматически на каждый пуш:

1. JDK 17 + Android SDK 34
2. генерация Gradle wrapper
3. юнит-тесты движка
4. сборка debug и release APK
5. артефакт `dlinnye-nardy-apk` во вкладке Actions

Забрать APK: **Actions → последний запуск → Artifacts → dlinnye-nardy-apk**.
Вручную: **Actions → Android CI → Run workflow**.
По тегу `v*` создаётся Release с прикреплёнными APK.

Release подписан debug-ключом, чтобы APK сразу устанавливался. Для Google Play замените `signingConfig` на свой keystore.

## Локальная сборка

Требуется JDK 17 и Android SDK 34.

    gradle wrapper --gradle-version 8.7
    ./gradlew testDebugUnitTest
    ./gradlew assembleDebug

APK: `app/build/outputs/apk/debug/app-debug.apk`

## Структура

    app/src/main/java/ru/cosmosconnect/longnardy/
    ├── engine/   Rules.kt, Bot.kt, Game.kt  — логика без Android
    ├── ui/       Theme, BoardCanvas, DiceView, GameScreen
    ├── GameViewModel.kt
    └── MainActivity.kt

## Правило головы

С головы за ход снимается одна шашка. Послабление в две действует только на первом ходу партии и только при дублях 6-6, 4-4, 3-3. Дубли 5-5, 2-2, 1-1 играются одной шашкой.