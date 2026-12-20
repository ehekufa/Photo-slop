# Звуки инструментов

В приложении звучат четыре коротких зацикленных текстуры штриха. Они собраны из
записей, опубликованных на Freesound под лицензией **CC0-1.0** (public domain).
Файлы-источники лежат в публичных GitHub-зеркалах, чтобы их можно было скачать
без регистрации и без обращения к самому Freesound.

| Инструмент | Файл в приложении | Запись | Автор | Лицензия | Источник |
|---|---|---|---|---|---|
| Ручка | `res/raw/sound_pen.wav` | Pen writing on paper (close up) | khenshom | CC0-1.0 | [Freesound 565206](https://freesound.org/s/565206/) · [зеркало](https://github.com/LudicDynamics/WorldLines/blob/main/worldlines/audio/sfx/pen-scratch.mp3) |
| Карандаш | `res/raw/sound_pencil.wav` | writing - pencil - wide 01 | Anthousai | CC0-1.0 | [Freesound 337085](https://freesound.org/s/337085/) · [зеркало](https://github.com/ErwanR123/animart-studio/blob/main/public/sfx/accents/pencil-1.wav) |
| Маркер | `res/raw/sound_marker.wav` | marker-whiteboard-squeak02 | newagesoup | CC0-1.0 | [Freesound 335955](https://freesound.org/s/335955/) · [зеркало](https://github.com/jessenaiman/moppets/blob/main/videos/one-note/public/audio/sfx/fs-335955.mp3) |
| Ластик | `res/raw/sound_eraser.wav` | SFX_Eraser_Slow | Al3x-K | CC0-1.0 | [Freesound 848692](https://freesound.org/s/848692/) · [зеркало](https://github.com/nhxzjt/chess-in-the-margins/blob/main/assets/sfx/erase.mp3) |

## Как из исходников получаются файлы приложения

```bash
python3 tools/fetch_sounds.sh   # скачивает исходники в /tmp/sfx
pip install soundfile numpy
python3 tools/prepare_sounds.py # кладёт WAV в app/src/main/res/raw
```

`prepare_sounds.py` переводит запись в моно 22.05 кГц, выбирает самый ровный по
громкости участок, срезает инфраниз, сшивает петлю кроссфейдом 30 мс и
нормализует по RMS. Поэтому `SoundPool` может играть файл с `loop = -1` без
щелчков на стыке.

CC0 не требует указания авторства, но авторы указаны выше — так честнее. Сами
файлы в `res/raw` можно использовать в любых целях без ограничений.
