# Contributing to Matrix Signal

Small fixes can go straight to a pull request. For larger changes, search [GitHub Discussions](https://github.com/joelromanpr/matrix-signal/discussions) for an existing conversation or start one.

- **Bugs** — Search [Issues](https://github.com/joelromanpr/matrix-signal/issues) first. Include your IDE build, plugin version, steps to reproduce and the expected and actual results.
- **New features** — Share the use case in [Feature ideas](https://github.com/joelromanpr/matrix-signal/discussions/categories/feature-ideas).
- **Implementation** — Use [Development](https://github.com/joelromanpr/matrix-signal/discussions/categories/development) to discuss the approach and any impact on editing, performance or accessibility.

For setup questions, screenshots and other topics, see [where to post](https://github.com/joelromanpr/matrix-signal/discussions/3).

## From a branch to a pull request

1. Fork the repository if you need write access. Branch from the latest `development`.
2. Name the branch `<handle>/<type>/<short-description>`. Use `feat`, `fix`, `docs` or `chore`.
3. Keep each commit focused. Use a short subject such as `fix: stop rain when the editor loses focus`.
4. Open a pull request **into `development`**. Link any related issue or discussion. Describe the user-visible change, the checks you ran and any limitations. Use sample code in screenshots. Leave the version and release notes to the maintainer.

```sh
git switch development
git pull --ff-only
git switch -c your-handle/fix/gutter-spacing
```

## Run locally

Use JDK 25. The checked-in Gradle wrapper downloads the IDE SDK on the first build.

```sh
./gradlew test buildPlugin verifyPlugin
./gradlew runIde
```

To use an installed IDE, supply its installation directory. On macOS this is the app's `Contents` folder.

```sh
./gradlew runIde -PlocalIde="/Applications/Android Studio.app/Contents"
```

The sandbox has its own settings. The installable ZIP goes to `build/distributions/`. The verifier checks the SDK used for the build, so you can repeat the verification command with `-PlocalIde` for another IDE.

## What to check

- For a visual change, try it in a project, toggle reduced motion and turn the effect off. Confirm the previous appearance returns. List the IDE build you tried.
- For a bug fix, add one focused regression test when it would catch the problem. Skip tests that only mirror implementation details.
- Keep effects opt-in beyond the Minimal preset. Avoid document changes, background work for hidden editors, telemetry and hard-coded local paths.

## Where to work

| Area | Files |
| --- | --- |
| Options, defaults and storage | `MatrixOptions`, `MatrixSettings` |
| Settings and quick actions | `MatrixConfigurable`, `MatrixPreview`, `MatrixActions` |
| Rendering and cleanup | `MatrixEditors`, `MatrixRain`, `MatrixProgressBarUI`, `SignalMeterFactory` |
| Theme and syntax colors | `MatrixTheme`, `src/main/resources/themes/` |
| IDE registrations | `src/main/resources/META-INF/plugin.xml` |

Maintainers squash focused contributions into `development`. Only a [release pull request](docs/RELEASING.md) goes to `main`.
