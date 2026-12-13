# Snowpaws

A coloring app for kids (Android tablet, landscape).

- Pick a picture, then color with a brush, crayon, paint bucket, spray can, eraser or stamps.
- 52 colors plus 8 continuous "magic" patterns (rainbow stars, snowflake frost, golden glitter...).
- **One touch colors one area:** the first touch picks an area, and the stroke stays inside it
  until the finger lifts, however far it slides. Two fingers zoom and pan; an accidental
  second touch keeps what was already painted.
- **Save a photo:** the camera button (also offered when a picture is Done) saves the colored
  picture to the tablet's Photos, in a "Snowpaws" album.
- Soft painting sounds (swish, scratch, hiss, bloop, pop), with an on/off button.
- **My pictures:** add your own coloring pages (black lines on white) from the tablet's photos.
  Long-press one to remove it.
- Work is saved on the device automatically. No ads, no purchases, no internet.

## Install on a tablet

1. On the tablet, open this repository's **Releases** page and download `Snowpaws-<version>.apk`.
2. Open the downloaded file. Android asks to allow installs from the browser the first time: allow it,
   then tap **Install**.
3. To update later, install the newer APK the same way; saved pictures are kept.

The APK is signed with a development key. Before publishing to Google Play, set up a release key.

## Build

Open the folder in Android Studio (it sets up the Gradle wrapper and SDK), then Run.

From the command line, with the Android SDK installed and `ANDROID_HOME` set:

```
gradle wrapper --gradle-version 8.7   # once, creates gradlew
./gradlew assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
```

## How painting works

- `paint/LineArt.kt` draws the picture (SVG or PNG line art) at 1600 x 1600, splits off the
  outlines, and flood-fills every light area to give each pixel an area id.
- `paint/PaintEngine.kt` locks the area under the first touch and clips every tool to that
  area's mask (grown 2px under the outline so no white halo shows).
- `paint/MagicTextures.kt` draws each magic pattern as one picture-sized texture; strokes uncover it.

## Adding pictures

On the tablet: save a coloring page to Photos, open **My pictures**, tap **Add a picture**.
Several can be picked at once. They stay on the device only.

Built in: Drop black-outline-on-white art (SVG or PNG) into `app/src/main/assets/pictures/` and add it to
`catalog.json`. Areas are detected automatically. To make new pages with Google Imagen, see
`tools/generate_lineart.py`. Sounds are synthesized by `tools/generate_sounds.py`.
