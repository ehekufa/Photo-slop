# Звуки инструментов

В редакторе звучат четыре коротких зацикленных текстуры штриха. Ручка и карандаш —
**собственные записи автора приложения**; маркер и ластик — записи с Freesound под
лицензией **CC0-1.0** (public domain), взятые из публичных GitHub-зеркал, чтобы
скачивание не зависело от доступа к самому Freesound.

| Инструмент | Файл в приложении | Запись | Автор | Лицензия |
|---|---|---|---|---|
| Ручка | `res/raw/sound_pen.wav` | `sounds/source/pen.m4a` (исходник «20 дек., 20.16.m4a») | автор приложения | отдан в public domain (CC0) |
| Карандаш | `res/raw/sound_pencil.wav` | `sounds/source/pencil.m4a` (исходник «20 дек., 20.17.m4a») | автор приложения | отдан в public domain (CC0) |
| Маркер | `res/raw/sound_marker.wav` | marker-whiteboard-squeak02 | newagesoup | CC0-1.0 · [Freesound 335955](https://freesound.org/s/335955/) · [зеркало](https://github.com/jessenaiman/moppets/blob/main/videos/one-note/public/audio/sfx/fs-335955.mp3) |
| Ластик | `res/raw/sound_eraser.wav` | SFX_Eraser_Slow | Al3x-K | CC0-1.0 · [Freesound 848692](https://freesound.org/s/848692/) · [зеркало](https://github.com/nhxzjt/chess-in-the-margins/blob/main/assets/sfx/erase.mp3) |

## Как из исходников получаются файлы приложения

```bash
python3 tools/fetch_sounds.sh    # скачивает CC0-записи маркера и ластика в /tmp/sfx
pip install soundfile numpy av   # av нужен для декодирования m4a
python3 tools/prepare_sounds.py  # кладёт WAV в app/src/main/res/raw
```

Исходные записи ручки и карандаша уже лежат в `sounds/source/` (m4a с телефона,
переименованы из файлов с датой съёмки). `prepare_sounds.py` переводит запись в
моно 22.05 кГц, выбирает самый ровный по громкости участок (для ручки — 1.1 с,
для карандаша — 0.95 с), срезает инфраниз, сшивает петлю кроссфейдом 30 мс и
нормализует по RMS. Поэтому `SoundPool` может играть файл с `loop = -1` без
щелчков на стыке.

Всё, что лежит в `res/raw`, можно использовать в любых целях без ограничений.
