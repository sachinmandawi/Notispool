# Contributing to Notispool

Thank you for helping improve **Notispool**! Every bug report, feature idea, test report, translation, and pull request is welcome.

## Ways to Contribute

- **Report a bug:** Open a [Bug Report](https://github.com/sachinmandawi/Notispool/issues/new?template=bug_report.yml) (or use **Settings → Report a Bug** inside the app to prefill device info).
- **Suggest a feature:** Open a [Feature Request](https://github.com/sachinmandawi/Notispool/issues/new?template=feature_request.yml).
- **Submit code:** Fork this repo, make your changes on a new branch, and open a Pull Request against `main`.

## Pull Request Workflow

1. Fork `sachinmandawi/Notispool` and create a descriptive branch (e.g. `fix/whatsapp-sync-filter` or `feat/hindi-strings`).
2. Keep changes focused and minimal — avoid unrelated reformatting.
3. Run unit tests and a debug build locally (JDK 17 + Android SDK 35):
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```
   *(GitHub Actions automatically runs unit tests and debug/release builds on PRs; release signing is skipped safely on fork PRs.)*
4. Open a PR describing **what changed**, **why**, and attach **before/after screenshots** for UI updates.

## Project Guidelines

- **Privacy-first:** Do not add analytics, telemetry, ads, trackers, or broad permissions such as `QUERY_ALL_PACKAGES`.
- **No secrets in git:** Never commit keystores, tokens, or personal credentials.
- **No plaintext message logs:** Keep `SpoolLogger` metadata-only — never log notification bodies, contact names, or watch words.
- **Room schema safety:** If modifying Room entities or indices, include a proper tested migration.
- **Theme attribution:** Material/art theme presets in `SpoolThemeCatalog.kt` and `SpoolThemeArt.kt` are derived from [AntiGem](https://github.com/antigem/antigem) (GPL-3.0).

## License

By contributing, you agree that your contributions will be licensed under the [GNU General Public License v3.0](LICENSE).
