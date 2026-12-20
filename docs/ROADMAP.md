# Дальше по плану: ТЗ и промпт для нейросети

Этот файл — рабочий бэклог и одновременно готовое ТЗ: его можно целиком отдать
ассистенту/нейросети, чтобы она продолжила проект в тех же соглашениях.

## Что уже сделано

- Раздельные обои для меню, галереи и редактора: фото из галереи телефона,
  копируется в приватное хранилище (`WallpaperStore`, `bg-<screen>.jpg`).
- Ползунки затемнения (0–85 %) и размытия (0–24 dp, Android 12+), встроенные узоры
  «сердечки / звёздочки / сетка» (`BackgroundPattern`).
- Стабилизатор штриха в меню «⋮», фигуры-направляющие (линейка, круг, треугольник,
  квадрат) с ручками переноса/поворота/размера.
- Звуки штриха, зум 1×–12×, слои, экспорт PNG/JPEG/WebP, свои темы, RU/EN.

## Дальше

### 1. Режимы наложения слоёв

- `enum class LayerBlend { NORMAL, MULTIPLY, SCREEN, ADD, OVERLAY }` в `model/Models.kt`.
- Поле `blend` в `Layer` и `LayerMeta`; сериализация в `meta.json`
  (`ProjectStore.writeMeta/readMeta`), обратная совместимость: отсутствующее поле = `NORMAL`.
- Маппинг в Android-графику (`Paint.xfermode` для `Canvas` в `BitmapTools.compose`
  и в превью `EditorScreen.drawArtboard`): `MULTIPLY → PorterDuff.MULTIPLY`,
  `SCREEN → SCREEN`, `ADD → ADD`, `OVERLAY → OVERLAY`.
- Для превью в Compose удобно собрать слой в `SaveLayer`/`Paint` или рисовать
  `drawImage` с `blendMode = BlendMode.Multiply/Screen/Plus/Overlay`.
- В панели слоёв — чипы режима под активным слоем; экспорт и миниатюры должны
  использовать те же режимы.

### 2. Обтравочная маска и блокировка альфы

- Флаг `clipToBelow: Boolean` у слоя (в `LayerMeta` тоже).
- Рендер: если флаг включён, слой рисуется только там, где непрозрачен слой ниже —
  `saveLayer` + `PorterDuff.Mode.SRC_IN` маской из нижележащего слоя.
- Блокировка альфы = рисовать в слой, но перед коммитом умножать штрих на альфу
  базового слоя: проще всего рисовать в буфер и применять маску через
  `PorterDuff.DST_IN` при `endStroke`, не меняя движок кисти.
- В экспорте (`BitmapTools.compose`) — та же логика, иначе превью и файл разойдутся.

### 3. Импорт фото/PNG отдельным слоем

- `ProjectStore.importLayer(uri, resolver, width, height): Layer?` — декод,
  масштабирование под холст, центрирование, прозрачные поля.
- Кнопка в панели слоёв «Импорт» и пункт меню «⋮».
- Сразу `pushUndo`/автосейв, как у `addLayer()`.

### 4. Пипетка

- Долгое нажатие (long press) на холсте при активном инструменте — режим пипетки:
  взять цвет из композитного превью (собрать слои в маленький битмап 1×1 через
  `BitmapTools.compose`, либо читать пиксель из уже собранного `previewBitmap`).
- После взятия — `editor.changeColor(color)`, `addRecentColor`, тост «Цвет взят».
- Не запускать штрих: в `awaitEachGesture` ждать `awaitLongPressOrCancellation`.

### 5. Лассо и текст

- Лассо: путь по точкам, оверлей «муравьиная дорожка», операции «перенести /
  повернуть / вырезать». Внутри — маска выделения и `Canvas.drawBitmap` с матрицей.
- Текст: отдельный тип слоя (`LayerKind.TEXT`), свойства текст/размер/цвет/шрифт,
  рендер через `android.graphics.Paint` в битмап на каждый коммит.

### 6. Обмен темами

- Экспорт: JSON со `ThemeSpec` + `wallpapers` (base64 JPEG) → файл `.photoslop`;
  импорт — чтение, сохранение обоев через `WallpaperStore`, добавление темы.
- Обязательно проверять размер и валидность base64, не писать в чужие пути.

### 7. Скриншоты и GIF в README

- В CI нет эмулятора, поэтому скриншоты кладутся вручную в `docs/screenshots/`:
  меню с обоями, галерея, редактор с фигурой и стабилизатором, настройки с узором.
- В README — таблица 2×2 с `![Меню](docs/screenshots/menu.png)` и коротким GIF
  (`docs/screenshots/demo.gif`, 6–8 с, 480 px по ширине, < 4 МБ).

## Промпт для нейросети

```text
Ты продолжаешь Android-проект Photo Slop (Kotlin 2.0.21, Jetpack Compose Material3,
AGP 8.7.3, Gradle 8.9, minSdk 26, compileSdk 35, JVM 17, без сторонних библиотек).
Репозиторий: ehekufa/Photo-slop, рабочая ветка arena/f7f29db1-photo-slop, сборка APK
через GitHub Actions (.github/workflows/build-apk.yml), релиз — workflow_dispatch
с release=true.

Структура: model/ (Models.kt, Strings.kt), data/ (Store, ProjectStore, WallpaperStore,
BitmapTools), paint/ (BrushStroke, EditorState, Guide), ui/ (MenuScreen, GalleryScreen,
EditorScreen, EditorPanels, EditorDialogs, SettingsScreen, Background, Theme, Common).

Соглашения:
- Весь UI и строки — на русском и английском (Strings.kt: интерфейс + Ru + En).
- Нельзя объявлять в классе метод setXxx при свойстве xxx (clash на JVM) — используй
  changeXxx/applyXxx/updateXxx.
- Любая запись в Bitmap — только в mutable ARGB_8888 (см. decodeMutable).
- Сохранение проекта — через ProjectStore (meta.json + layer-N.png + thumb.png),
  автосейв после штриха.
- Новые поля моделей должны иметь значения по умолчанию и читаться из старых файлов.
- Собирать APK локально нельзя: проверка через push в ветку и gh run watch; при
  падении лог приходит комментарием к коммиту.

Задача: реализуй по порядку режимы наложения слоёв, обтравочную маску, импорт
фото как слоя и пипетку по ТЗ из docs/ROADMAP.md. Для каждой фичи: модель →
хранение → движок/экспорт → UI → строки RU/EN → README. Коммить по одной фиче,
после каждой проверяй зелёный CI и публикуй релиз (release=true).
```
