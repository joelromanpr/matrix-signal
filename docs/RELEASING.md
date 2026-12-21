# Releasing Matrix Signal

`development` is the integration branch. Each merge to `main` ships a stable GitHub release.

1. Open a small preparation PR into `development`. Set the next stable `major.minor.patch` in [gradle.properties](../gradle.properties) and replace the change notes in [plugin.xml](../src/main/resources/META-INF/plugin.xml). Keep the plugin ID unchanged.
2. Check the supported range in [build.gradle.kts](../build.gradle.kts). Before extending it, check the platform API changes and Java requirements. Test with the oldest supported SDK and the current stable IntelliJ IDEA and Android Studio builds. Run `./gradlew test buildPlugin verifyPlugin -PlocalIde="/path/to/IDE"` for each installed IDE. Verify theme restoration and reduced motion in a sandbox.
3. After the preparation PR lands, open a [release PR from development into main](https://github.com/joelromanpr/matrix-signal/compare/main...development?expand=1). Use a title such as `release: Matrix Signal v1.1.0`. Review the complete diff and wait for the required `build` check. **Create a merge commit** so the branches retain their common history. Keep both branches.
4. The [CI workflow](../.github/workflows/ci.yml) tests, builds and verifies the merge commit. Its release job downloads that exact ZIP, checks the artifact digest and publishes the ZIP with a SHA-256 file and generated notes. The tag uses the merge commit's UTC date, for example `2026-12-21-v1.0.0`. The version suffix distinguishes same-day releases.
5. Check the [release](https://github.com/joelromanpr/matrix-signal/releases/latest) and compare the downloaded asset with its checksum using `shasum -a 256 -c matrix-signal-1.0.0.zip.sha256` with the actual version. Submit the same ZIP as a stable update in [JetBrains Marketplace](https://plugins.jetbrains.com/). Check review status separately from GitHub publication.

If the build fails, fix it through `development`. For a transient upload failure, inspect the run and any draft release before retrying. Never move an existing release tag or reuse a published plugin version. Ship a patch to correct a published release.
