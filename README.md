# Tsvla Log
Tsvla Log (ცვლა = смена) — журнал личных почасовых смен в GEL.

В комплекте браузерный пилот и Android-проект. Откройте `prototype/demo.html` (русский) или `prototype/demo-ka.html` (грузинский) в обычном браузере. Данные пилота остаются в локальном хранилище браузера; не вводите чужие персональные данные. Копия использует новый ключ: старый прототип и его записи не изменяются.

- [Архитектура Android и правила расчёта](docs/ARCHITECTURE.md)
- [Решение по продукту, проверка спроса и реклама](docs/DECISION.md)
- `src/shift-math.cjs` — расчёт в тетри и сравнение выплаты.
- `node --test` — тесты ядра, Node 18+ без зависимостей.
- [Как провести семидневный пилот](docs/PILOT.md)
- `prototype/demo.html` — браузерный пилот: ввод смены, итоги месяца и CSV; с фиксированной валютой GEL и общим ядром расчёта. Также есть ручная сверка ожидаемой и полученной выплаты за месяц.

Порядок работ: дать пилот 8–10 людям → проверить, возвращаются ли они после первой смены → решить про Android. Первое Android-задание: «Месяц → добавить смену → итог виден после перезапуска», без рекламы.

## Android
Откройте каталог `android/` в Android Studio. Нужны JDK 17 или 21 и установленный Android SDK 36. Из каталога `android/`: `./gradlew :app:assembleDebug :app:testDebugUnitTest` (в Windows: `gradlew.bat`). Релиз не подписан отдельным ключом и не опубликован. Данные остаются на устройстве; в манифесте нет разрешения на интернет.

Ручная проверка перед выдачей тестировщикам: [чеклист устройства](docs/DEVICE-QA.md). Не используйте рабочие зарплатные данные для баг-репортов.

## Android 0.3 visual preview

The Android UI has a redesigned calendar and clearer monthly totals. The app follows the device language in Georgian, Russian, and English, with English as the fallback. Build the separate preview with `./gradlew :app:assemblePreview` from `android`. It installs as `ge.tsvla.log.preview` with an empty database, without replacing the existing app. The normal Android variant retains `ge.tsvla.log` and the original Room schema and database name.
