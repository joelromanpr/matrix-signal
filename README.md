# Matrix Signal

Digital rain for IntelliJ IDEA and Android Studio. Keep your favorite theme and add pixel glyphs to progress bars, or switch on the full dark theme with mint, cyan and amber syntax colors.

![Matrix Signal running in Android Studio with a Kotlin file open](docs/images/editor.png)

## Install

1. Download the plugin ZIP from the [latest release](https://github.com/joelromanpr/matrix-signal/releases/latest). Leave it zipped.
2. Open **Settings → Plugins → ⚙ → Install Plugin from Disk** and select the ZIP.
3. Open a project. Click the little signal meter in the status bar or choose **Tools → Matrix Signal → Matrix Signal Settings**.

The first launch enables the progress bars and meter. Your current theme stays in place.

![A build in progress with pixel glyphs](docs/images/progress.png)

## Choose your effects

Open **Settings → Appearance & Behavior → Matrix Signal** to try combinations in the live preview. Click **Apply** when you're ready.

| Preset | What changes |
| --- | --- |
| **Minimal** | Pixel progress bars and a meter that pulses when the caret moves. |
| **Focus** | Adds the dark theme, mint and cyan syntax, sparse rain in the gutter and a scan beneath the current line. |
| **Downpour** | Adds denser streams of characters across the editor. |

You can turn each effect on or off, choose Mint, Ice or Amber for the effects and adjust rain density. **Tools → Matrix Signal → Reduce Matrix Motion** freezes animations without changing your choices. Presets respect this preference.

![Matrix Signal settings and live preview](docs/images/settings.png)

The theme is also available in the IDE's **Appearance** settings. If the IDE follows your system appearance, select Matrix Signal as the preferred dark theme there. Turning off a theme you enabled through Matrix Signal restores the previous theme when it's still installed.

Rain runs only in visible main editors in the active window. Progress effects apply to standard Swing progress bars. Custom indicators, labeled bars and semantic status colors stay under IDE control. The plugin stores preferences locally and sends no telemetry.

## Compatibility

Matrix Signal targets IntelliJ Platform builds `262` through `263.*` (2026.2 and 2026.3). It only depends on the shared platform, so no Android or Kotlin plugin is required.

## Community

Join [GitHub Discussions](https://github.com/joelromanpr/matrix-signal/discussions) to ask for help, suggest an effect or share your setup. The [welcome post](https://github.com/joelromanpr/matrix-signal/discussions/3) explains where to post. Report reproducible bugs in [Issues](https://github.com/joelromanpr/matrix-signal/issues).

## Build and contribute

Use JDK 25. The Gradle wrapper downloads IntelliJ IDEA 2026.2.7 on the first build.

```sh
./gradlew test buildPlugin verifyPlugin
./gradlew runIde
```

The installable ZIP is in `build/distributions/`. To reuse an installed IDE, add `-PlocalIde="/Applications/Android Studio.app/Contents"` to either command on macOS.

Branch from **`development`** and open pull requests back into it. **`main`** is for releases. See [Contributing](CONTRIBUTING.md) for setup and code organization, or [Releasing](docs/RELEASING.md) for the release process.

## License

[MIT](LICENSE) © Joel Roman
