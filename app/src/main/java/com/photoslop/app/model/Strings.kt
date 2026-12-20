package com.photoslop.app.model

interface Strings {
    val appName: String
    val tagline: String
    val draw: String
    val drawSub: String
    val settings: String
    val settingsSub: String
    val galleryTitle: String
    fun projectCount(n: Int): String
    val create: String
    val emptyTitle: String
    val emptySub: String
    val open: String
    val rename: String
    val duplicate: String
    val delete: String
    val cancel: String
    val save: String
    val done: String
    val close: String
    val yes: String
    val no: String
    val deleted: String
    val untitled: String
    fun pixels(w: Int, h: Int): String

    val newCanvas: String
    val newCanvasSub: String
    val presets: String
    val width: String
    val height: String
    val background: String
    val transparent: String
    val white: String
    val customColor: String
    val nameLabel: String
    val createCanvas: String
    fun defaultProjectName(n: Int): String
    val sizeRange: String
    val presetSquare: String
    val presetStory: String
    val presetScreen: String
    val presetA4: String

    val export: String
    val exportTitle: String
    val format: String
    val quality: String
    val transparentBg: String
    val transparentHint: String
    val scale: String
    val fileName: String
    val preview: String
    val exportFailed: String
    val exported: String

    val undo: String
    val redo: String
    val layers: String
    val stabilizer: String
    val stabilizerHint: String
    val shapes: String
    val shapesHint: String
    val shapeNone: String
    val guideHint: String

    fun shapeName(type: GuideType): String
    val resizeCanvas: String
    val resizeHint: String
    val clearLayer: String
    fun clearLayerConfirm(name: String): String
    val newEffect: String
    val saving: String
    val saved: String
    val menuTitle: String

    val baseLayer: String
    fun layerN(n: Int): String
    val addLayer: String
    val duplicateLayer: String
    val deleteLayer: String
    val layerOpacity: String
    val deleteBaseBlocked: String
    fun deleteLayerConfirm(name: String): String
    fun deleteProjectConfirm(name: String): String
    val firstLayerHint: String
    val renameLayer: String
    val copySuffix: String

    val tabBrush: String
    val tabColor: String
    val tabStickers: String
    val tabLayers: String
    val size: String
    val opacity: String
    val hardness: String
    val spacing: String
    val jitter: String
    val grain: String
    val glow: String
    val myEffects: String
    val quickColors: String
    val pickColor: String
    val recent: String
    val stickerSize: String
    val stickerHint: String
    val stickers: String
    val myStickers: String
    val uploadSticker: String
    val noSticker: String
    val stickerAdded: String
    val deleteSticker: String

    val language: String
    val languageHint: String
    val themeTitle: String
    val themeHint: String
    val wallpapers: String
    val wallpapersHint: String
    val wallpaperMenu: String
    val wallpaperGallery: String
    val wallpaperEditor: String
    val wallpaperPick: String
    val wallpaperClear: String
    val wallpaperDim: String
    val wallpaperBlur: String
    val wallpaperBlurHint: String
    val wallpaperPattern: String
    val patternNone: String
    val patternHearts: String
    val patternStars: String
    val patternGrid: String
    val wallpaperDone: String
    val wallpaperFailed: String
    val createTheme: String
    val editTheme: String
    val drawing: String
    val drawingHint: String
    val smoothing: String
    val autosave: String
    val autosaveHint: String
    val checker: String
    val checkerHint: String
    val tips: String
    val tipsHint: String
    val sounds: String
    val soundsHint: String
    val zoomIn: String
    val zoomOut: String
    val zoomReset: String
    val zoomHint: String
    val themeCustom: String
    val builtin: String
    val mine: String
    val aboutTitle: String
    val aboutText: String
    val shortcuts: String

    val newTheme: String
    val themeName: String
    val colors: String
    val bgColor: String
    val surfaceColor: String
    val textColor: String
    val accentColor: String
    val accent2Color: String
    val saveTheme: String
    val deleteTheme: String
    fun deleteThemeConfirm(name: String): String
    val themeSaved: String

    val brushStudio: String
    val brushName: String
    val baseType: String
    val saveBrush: String
    fun deleteBrushConfirm(name: String): String
    val brushSaved: String
    val effectPresets: String
    val presetNeon: String
    val presetWatercolor: String
    val presetChalk: String
    val presetGlitter: String
    val presetCloud: String

    val canvasTip: String
    val loadFailed: String
    val projectCopied: String
    val imagePickFailed: String

    val toolPen: String
    val toolPencil: String
    val toolMarker: String
    val toolEraser: String
    val toolSpray: String
    val toolGlow: String
    val toolFill: String
    val toolSticker: String
    val toolCustom: String
    val toolEyedropper: String
    val toolLasso: String
    val lassoHint: String
    val blendNormal: String
    val blendMultiply: String
    val blendScreen: String
    val blendAdd: String
    val blendOverlay: String
    val clipToBelow: String
    val alphaLock: String
    val importLayer: String
    val colorPicked: String
    val addText: String
    val textHint: String
    val textSize: String
    val textPlaceholder: String
    val layerTextName: String
    val shareTheme: String
    val importTheme: String
    val themeExported: String
    val themeImported: String
    val themeShareFailed: String
    val themeExportFailed: String
    val themeFileEmpty: String
    val exportToFile: String
    val pasteTheme: String
    val themeApply: String

    fun toolName(tool: ToolType): String = when (tool) {
        ToolType.PEN -> toolPen
        ToolType.PENCIL -> toolPencil
        ToolType.MARKER -> toolMarker
        ToolType.ERASER -> toolEraser
        ToolType.SPRAY -> toolSpray
        ToolType.GLOW -> toolGlow
        ToolType.FILL -> toolFill
        ToolType.STICKER -> toolSticker
        ToolType.EYEDROPPER -> toolEyedropper
        ToolType.LASSO -> toolLasso
        ToolType.CUSTOM -> toolCustom
    }

    fun blendName(blend: LayerBlend): String = when (blend) {
        LayerBlend.NORMAL -> blendNormal
        LayerBlend.MULTIPLY -> blendMultiply
        LayerBlend.SCREEN -> blendScreen
        LayerBlend.ADD -> blendAdd
        LayerBlend.OVERLAY -> blendOverlay
    }
}

object Ru : Strings {
    override val appName = "Photo Slop"
    override val tagline = "Рисуй как хочешь: слои, эффекты, стикеры."
    override val draw = "Рисовать"
    override val drawSub = "Твои рисунки и новый холст"
    override val settings = "Настройки"
    override val settingsSub = "Язык, темы и оформление"
    override val galleryTitle = "Рисунки"
    override fun projectCount(n: Int) = "Работ: $n"
    override val create = "Создать"
    override val emptyTitle = "Пока пусто"
    override val emptySub = "Создай первый холст — и вперёд."
    override val open = "Открыть"
    override val rename = "Переименовать"
    override val duplicate = "Дублировать"
    override val delete = "Удалить"
    override val cancel = "Отмена"
    override val save = "Сохранить"
    override val done = "Готово"
    override val close = "Закрыть"
    override val yes = "Да"
    override val no = "Нет"
    override val deleted = "Удалено"
    override val untitled = "Без названия"
    override fun pixels(w: Int, h: Int) = "$w × $h px"

    override val newCanvas = "Новый холст"
    override val newCanvasSub = "Выбери размер и фон"
    override val presets = "Готовые размеры"
    override val width = "Ширина"
    override val height = "Высота"
    override val background = "Фон"
    override val transparent = "Прозрачный"
    override val white = "Белый"
    override val customColor = "Свой цвет"
    override val nameLabel = "Название"
    override val createCanvas = "Создать холст"
    override fun defaultProjectName(n: Int) = "Рисунок $n"
    override val sizeRange = "От 64 до 3000 px, не больше 6 Мп"
    override val presetSquare = "Квадрат"
    override val presetStory = "Сторис"
    override val presetScreen = "Экран"
    override val presetA4 = "A4"

    override val export = "Экспорт"
    override val exportTitle = "Экспорт рисунка"
    override val format = "Формат"
    override val quality = "Качество"
    override val transparentBg = "Прозрачный фон"
    override val transparentHint = "PNG и WebP сохраняют прозрачность"
    override val scale = "Масштаб"
    override val fileName = "Имя файла"
    override val preview = "Предпросмотр"
    override val exportFailed = "Не получилось сохранить файл"
    override val exported = "Файл сохранён"

    override val undo = "Отменить"
    override val redo = "Повторить"
    override val layers = "Слои"
    override val stabilizer = "Стабилизатор"
    override val stabilizerHint = "Сглаживает дрожание руки: чем выше значение, тем плавнее и медленнее линия."
    override val shapes = "Фигуры"
    override val shapesHint = "Линейка, круг или треугольник ограничивают штрих своим контуром."
    override val shapeNone = "Без фигуры"
    override val guideHint = "Ручки на холсте: одна вращает фигуру, вторая меняет размер, центр — перенос."
    override fun shapeName(type: GuideType): String = when (type) {
        GuideType.RULER -> "Линейка"
        GuideType.CIRCLE -> "Круг"
        GuideType.TRIANGLE -> "Треугольник"
        GuideType.SQUARE -> "Квадрат"
    }
    override val resizeCanvas = "Размер холста"
    override val resizeHint = "Содержимое останется в левом верхнем углу. При уменьшении края обрежутся."
    override val clearLayer = "Очистить слой"
    override fun clearLayerConfirm(name: String) = "Очистить слой «$name»?"
    override val newEffect = "Создать эффект"
    override val saving = "Сохранение…"
    override val saved = "Сохранено"
    override val menuTitle = "Меню"

    override val baseLayer = "Фон"
    override fun layerN(n: Int) = "Слой $n"
    override val addLayer = "Слой"
    override val duplicateLayer = "Дублировать"
    override val deleteLayer = "Удалить"
    override val layerOpacity = "Прозрачность слоя"
    override val deleteBaseBlocked = "Первый слой — база рисунка, его нельзя удалить"
    override fun deleteLayerConfirm(name: String) = "Удалить слой «$name»?"
    override fun deleteProjectConfirm(name: String) = "Удалить рисунок «$name»? Это навсегда."
    override val firstLayerHint = "Первый слой — база: удаляются только слои, которые ты создал."
    override val renameLayer = "Переименовать слой"
    override val copySuffix = "копия"

    override val tabBrush = "Кисть"
    override val tabColor = "Цвет"
    override val tabStickers = "Стикеры"
    override val tabLayers = "Слои"
    override val size = "Размер"
    override val opacity = "Прозрачность"
    override val hardness = "Жёсткость"
    override val spacing = "Шаг"
    override val jitter = "Разброс"
    override val grain = "Зерно"
    override val glow = "Свечение"
    override val myEffects = "Мои эффекты"
    override val quickColors = "Быстрые цвета"
    override val pickColor = "Выбери цвет или введи HEX"
    override val recent = "Недавние"
    override val stickerSize = "Размер стикера"
    override val stickerHint = "Выбери стикер и тапни по холсту."
    override val stickers = "Стикеры"
    override val myStickers = "Мои стикеры"
    override val uploadSticker = "Загрузить стикер"
    override val noSticker = "Сначала выбери стикер"
    override val stickerAdded = "Стикер добавлен"
    override val deleteSticker = "Удалить стикер"

    override val language = "Язык"
    override val languageHint = "Интерфейс переключится сразу"
    override val themeTitle = "Тема"
    override val themeHint = "Встроенные и твои темы"
    override val wallpapers = "Обои экранов"
    override val wallpapersHint = "Своя картинка для меню, галереи и редактора"
    override val wallpaperMenu = "Главное меню"
    override val wallpaperGallery = "Галерея рисунков"
    override val wallpaperEditor = "Подложка редактора"
    override val wallpaperPick = "Выбрать"
    override val wallpaperClear = "Убрать"
    override val wallpaperDim = "Затемнение фона"
    override val wallpaperBlur = "Размытие фона"
    override val wallpaperBlurHint = "Работает на Android 12 и новее"
    override val wallpaperPattern = "Узор"
    override val patternNone = "Нет"
    override val patternHearts = "Сердечки"
    override val patternStars = "Звёздочки"
    override val patternGrid = "Сетка"
    override val wallpaperDone = "Обои обновлены"
    override val wallpaperFailed = "Не получилось загрузить картинку"
    override val createTheme = "Создать тему"
    override val editTheme = "Редактировать тему"
    override val drawing = "Рисование"
    override val drawingHint = "Мелочи, которые меняют ощущение"
    override val smoothing = "Сглаживание штриха"
    override val autosave = "Автосохранение"
    override val autosaveHint = "Сохраняет после каждого штриха"
    override val checker = "Шахматка под прозрачностью"
    override val checkerHint = "Видно, где холст пустой"
    override val tips = "Подсказки в редакторе"
    override val tipsHint = "Короткие плашки при старте"
    override val sounds = "Звуки инструментов"
    override val soundsHint = "Шелест ручки, карандаша и маркера"
    override val zoomIn = "Приблизить"
    override val zoomOut = "Отдалить"
    override val zoomReset = "Сбросить масштаб"
    override val zoomHint = "Два пальца — зум, кнопка с процентами — сброс"
    override val themeCustom = "Своя"
    override val builtin = "Встроенная"
    override val mine = "Моя"
    override val aboutTitle = "О приложении"
    override val aboutText = "Рисуй слоями, накладывай стикеры, создавай свои эффекты и экспортируй в PNG, JPEG или WebP. Всё хранится на телефоне."
    override val shortcuts = "Ctrl+Z / Ctrl+Shift+Z — отмена и повтор"

    override val newTheme = "Новая тема"
    override val themeName = "Название темы"
    override val colors = "Цвета"
    override val bgColor = "Фон"
    override val surfaceColor = "Панели"
    override val textColor = "Текст"
    override val accentColor = "Акцент"
    override val accent2Color = "Второй акцент"
    override val saveTheme = "Сохранить тему"
    override val deleteTheme = "Удалить тему"
    override fun deleteThemeConfirm(name: String) = "Удалить тему «$name»?"
    override val themeSaved = "Тема сохранена"

    override val brushStudio = "Студия эффектов"
    override val brushName = "Название эффекта"
    override val baseType = "Основа"
    override val saveBrush = "Сохранить эффект"
    override fun deleteBrushConfirm(name: String) = "Удалить эффект «$name»?"
    override val brushSaved = "Эффект сохранён"
    override val effectPresets = "Заготовки"
    override val presetNeon = "Неон"
    override val presetWatercolor = "Акварель"
    override val presetChalk = "Мелок"
    override val presetGlitter = "Блёстки"
    override val presetCloud = "Облако"

    override val canvasTip = "Рисуй пальцем или стилусом. Слои — в меню ⋮"
    override val loadFailed = "Не удалось открыть рисунок"
    override val projectCopied = "Копия создана"
    override val imagePickFailed = "Не удалось загрузить картинку"

    override val toolPen = "Ручка"
    override val toolPencil = "Карандаш"
    override val toolMarker = "Маркер"
    override val toolEraser = "Ластик"
    override val toolSpray = "Аэрограф"
    override val toolGlow = "Свечение"
    override val toolFill = "Заливка"
    override val toolSticker = "Стикер"
    override val toolCustom = "Эффект"
    override val toolEyedropper = "Пипетка"
    override val toolLasso = "Лассо"
    override val lassoHint = "Выделение можно перетащить; тап вне него закрепит."
    override val blendNormal = "Обычный"
    override val blendMultiply = "Умножение"
    override val blendScreen = "Экран"
    override val blendAdd = "Добавление"
    override val blendOverlay = "Перекрытие"
    override val clipToBelow = "Обрезка по слою ниже"
    override val alphaLock = "Блокировка альфы"
    override val importLayer = "Импорт картинки"
    override val colorPicked = "Цвет взят с холста"
    override val addText = "Текст"
    override val textHint = "Надпись появится новым слоем по центру холста"
    override val textSize = "Размер текста"
    override val textPlaceholder = "Текст надписи"
    override val layerTextName = "Текст"
    override val shareTheme = "Поделиться темой"
    override val importTheme = "Импорт темы"
    override val themeExported = "Тема сохранена в файл"
    override val themeImported = "Тема загружена"
    override val themeShareFailed = "Не получилось прочитать файл темы"
    override val themeExportFailed = "Не удалось записать файл темы"
    override val themeFileEmpty = "Файл темы пустой — экспорт не сохранился"
    override val exportToFile = "Экспорт в файл"
    override val pasteTheme = "Вставить JSON темы"
    override val themeApply = "Применить"
}

object En : Strings {
    override val appName = "Photo Slop"
    override val tagline = "Draw however you like: layers, effects, stickers."
    override val draw = "Draw"
    override val drawSub = "Your drawings and a new canvas"
    override val settings = "Settings"
    override val settingsSub = "Language, themes and look"
    override val galleryTitle = "Drawings"
    override fun projectCount(n: Int) = "Projects: $n"
    override val create = "Create"
    override val emptyTitle = "Nothing here yet"
    override val emptySub = "Create your first canvas and go."
    override val open = "Open"
    override val rename = "Rename"
    override val duplicate = "Duplicate"
    override val delete = "Delete"
    override val cancel = "Cancel"
    override val save = "Save"
    override val done = "Done"
    override val close = "Close"
    override val yes = "Yes"
    override val no = "No"
    override val deleted = "Deleted"
    override val untitled = "Untitled"
    override fun pixels(w: Int, h: Int) = "$w × $h px"

    override val newCanvas = "New canvas"
    override val newCanvasSub = "Pick a size and background"
    override val presets = "Presets"
    override val width = "Width"
    override val height = "Height"
    override val background = "Background"
    override val transparent = "Transparent"
    override val white = "White"
    override val customColor = "Custom color"
    override val nameLabel = "Name"
    override val createCanvas = "Create canvas"
    override fun defaultProjectName(n: Int) = "Drawing $n"
    override val sizeRange = "64 to 3000 px, up to 6 MP"
    override val presetSquare = "Square"
    override val presetStory = "Story"
    override val presetScreen = "Screen"
    override val presetA4 = "A4"

    override val export = "Export"
    override val exportTitle = "Export artwork"
    override val format = "Format"
    override val quality = "Quality"
    override val transparentBg = "Transparent background"
    override val transparentHint = "PNG and WebP keep transparency"
    override val scale = "Scale"
    override val fileName = "File name"
    override val preview = "Preview"
    override val exportFailed = "Could not save the file"
    override val exported = "File saved"

    override val undo = "Undo"
    override val redo = "Redo"
    override val layers = "Layers"
    override val stabilizer = "Stabilizer"
    override val stabilizerHint = "Smoothes hand shake: the higher the value, the smoother and slower the line."
    override val shapes = "Shapes"
    override val shapesHint = "A ruler, circle or triangle keeps the stroke on its outline."
    override val shapeNone = "No shape"
    override val guideHint = "Handles on the canvas: one rotates the shape, one resizes it, the centre moves it."
    override fun shapeName(type: GuideType): String = when (type) {
        GuideType.RULER -> "Ruler"
        GuideType.CIRCLE -> "Circle"
        GuideType.TRIANGLE -> "Triangle"
        GuideType.SQUARE -> "Square"
    }
    override val resizeCanvas = "Canvas size"
    override val resizeHint = "Content stays in the top-left corner. Shrinking crops the edges."
    override val clearLayer = "Clear layer"
    override fun clearLayerConfirm(name: String) = "Clear layer \"$name\"?"
    override val newEffect = "Create effect"
    override val saving = "Saving…"
    override val saved = "Saved"
    override val menuTitle = "Menu"

    override val baseLayer = "Background"
    override fun layerN(n: Int) = "Layer $n"
    override val addLayer = "Layer"
    override val duplicateLayer = "Duplicate"
    override val deleteLayer = "Delete"
    override val layerOpacity = "Layer opacity"
    override val deleteBaseBlocked = "The first layer is the base — it can't be deleted"
    override fun deleteLayerConfirm(name: String) = "Delete layer \"$name\"?"
    override fun deleteProjectConfirm(name: String) = "Delete \"$name\"? This cannot be undone."
    override val firstLayerHint = "The first layer is the base: only layers you create can be deleted."
    override val renameLayer = "Rename layer"
    override val copySuffix = "copy"

    override val tabBrush = "Brush"
    override val tabColor = "Color"
    override val tabStickers = "Stickers"
    override val tabLayers = "Layers"
    override val size = "Size"
    override val opacity = "Opacity"
    override val hardness = "Hardness"
    override val spacing = "Spacing"
    override val jitter = "Jitter"
    override val grain = "Grain"
    override val glow = "Glow"
    override val myEffects = "My effects"
    override val quickColors = "Quick colors"
    override val pickColor = "Pick a color or type HEX"
    override val recent = "Recent"
    override val stickerSize = "Sticker size"
    override val stickerHint = "Pick a sticker, then tap the canvas."
    override val stickers = "Stickers"
    override val myStickers = "My stickers"
    override val uploadSticker = "Upload sticker"
    override val noSticker = "Pick a sticker first"
    override val stickerAdded = "Sticker added"
    override val deleteSticker = "Delete sticker"

    override val language = "Language"
    override val languageHint = "The interface switches instantly"
    override val themeTitle = "Theme"
    override val themeHint = "Built-in and your own themes"
    override val wallpapers = "Screen wallpapers"
    override val wallpapersHint = "Your own picture for the menu, gallery and editor"
    override val wallpaperMenu = "Main menu"
    override val wallpaperGallery = "Drawing gallery"
    override val wallpaperEditor = "Editor backdrop"
    override val wallpaperPick = "Choose"
    override val wallpaperClear = "Remove"
    override val wallpaperDim = "Background dim"
    override val wallpaperBlur = "Background blur"
    override val wallpaperBlurHint = "Works on Android 12 and newer"
    override val wallpaperPattern = "Pattern"
    override val patternNone = "None"
    override val patternHearts = "Hearts"
    override val patternStars = "Stars"
    override val patternGrid = "Grid"
    override val wallpaperDone = "Wallpaper updated"
    override val wallpaperFailed = "Could not load the picture"
    override val createTheme = "Create theme"
    override val editTheme = "Edit theme"
    override val drawing = "Drawing"
    override val drawingHint = "Small things that change the feel"
    override val smoothing = "Stroke smoothing"
    override val autosave = "Autosave"
    override val autosaveHint = "Saves after every stroke"
    override val checker = "Checkerboard under transparency"
    override val checkerHint = "Shows where the canvas is empty"
    override val tips = "Editor tips"
    override val tipsHint = "Short hints on start"
    override val sounds = "Tool sounds"
    override val soundsHint = "Pen, pencil and marker hiss"
    override val zoomIn = "Zoom in"
    override val zoomOut = "Zoom out"
    override val zoomReset = "Reset zoom"
    override val zoomHint = "Pinch to zoom, tap the percentage to reset"
    override val themeCustom = "Custom"
    override val builtin = "Built-in"
    override val mine = "Mine"
    override val aboutTitle = "About"
    override val aboutText = "Draw with layers, add stickers, build your own effects and export to PNG, JPEG or WebP. Everything stays on your phone."
    override val shortcuts = "Ctrl+Z / Ctrl+Shift+Z — undo and redo"

    override val newTheme = "New theme"
    override val themeName = "Theme name"
    override val colors = "Colors"
    override val bgColor = "Background"
    override val surfaceColor = "Panels"
    override val textColor = "Text"
    override val accentColor = "Accent"
    override val accent2Color = "Second accent"
    override val saveTheme = "Save theme"
    override val deleteTheme = "Delete theme"
    override fun deleteThemeConfirm(name: String) = "Delete theme \"$name\"?"
    override val themeSaved = "Theme saved"

    override val brushStudio = "Effect studio"
    override val brushName = "Effect name"
    override val baseType = "Base"
    override val saveBrush = "Save effect"
    override fun deleteBrushConfirm(name: String) = "Delete effect \"$name\"?"
    override val brushSaved = "Effect saved"
    override val effectPresets = "Presets"
    override val presetNeon = "Neon"
    override val presetWatercolor = "Watercolor"
    override val presetChalk = "Chalk"
    override val presetGlitter = "Glitter"
    override val presetCloud = "Cloud"

    override val canvasTip = "Draw with your finger or stylus. Layers live in the ⋮ menu"
    override val loadFailed = "Could not open the drawing"
    override val projectCopied = "Copy created"
    override val imagePickFailed = "Could not load the image"

    override val toolPen = "Pen"
    override val toolPencil = "Pencil"
    override val toolMarker = "Marker"
    override val toolEraser = "Eraser"
    override val toolSpray = "Airbrush"
    override val toolGlow = "Glow"
    override val toolFill = "Fill"
    override val toolSticker = "Sticker"
    override val toolCustom = "Effect"
    override val toolEyedropper = "Eyedropper"
    override val toolLasso = "Lasso"
    override val lassoHint = "Drag the selection to move it; tap outside to drop it."
    override val blendNormal = "Normal"
    override val blendMultiply = "Multiply"
    override val blendScreen = "Screen"
    override val blendAdd = "Add"
    override val blendOverlay = "Overlay"
    override val clipToBelow = "Clip to layer below"
    override val alphaLock = "Lock alpha"
    override val importLayer = "Import image"
    override val colorPicked = "Colour picked from canvas"
    override val addText = "Text"
    override val textHint = "The caption is added as a new layer in the middle of the canvas"
    override val textSize = "Text size"
    override val textPlaceholder = "Caption text"
    override val layerTextName = "Text"
    override val shareTheme = "Share theme"
    override val importTheme = "Import theme"
    override val themeExported = "Theme saved to a file"
    override val themeImported = "Theme imported"
    override val themeShareFailed = "Could not read the theme file"
    override val themeExportFailed = "Could not write the theme file"
    override val themeFileEmpty = "The theme file is empty — export did not save"
    override val exportToFile = "Export to file"
    override val pasteTheme = "Paste theme JSON"
    override val themeApply = "Apply"
}

fun stringsFor(lang: Lang): Strings = when (lang) {
    Lang.RU -> Ru
    Lang.EN -> En
}
