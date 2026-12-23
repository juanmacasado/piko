# Modifications

This is a modified version of [Piko](https://github.com/crimera/piko), maintained at
https://github.com/juanmacasado/piko. It is not affiliated with or endorsed by the upstream
authors, and it tracks the upstream `dev` branch.

Modifications Copyright (C) 2026 juanmacasado, licensed under the same terms as Piko: the GNU
General Public License v3.0 or later, with the attribution term in [NOTICE](NOTICE). NOTICE is
kept exactly as upstream ships it.

## 2026-11-27

- NewX patches work on mount (root) installs: `newXMountComponentsPatch` hooks the app's
  `appComponentFactory` so extension activities and receivers are hosted in non-exported stock
  components. Only Clone stays unavailable on mounts.
- Restore Twitter branding also renames the `APP_NAME` string.
- The bundle is renamed "Piko Mount (unofficial fork)", builds against the fork of Piko Patches
  Library in `piko-patches-library-lib`, and is released by `.github/workflows/mount-release.yml`.

## 2026-12-08

- Upstream's `unsupportedOnMount()` calls are kept unchanged and the function no longer makes a
  patch unavailable on mounts; Clone uses `requiresStandardInstall()` instead. A release check
  fails when upstream adds a NewX manifest component that is not hosted on mounts.

## 2026-12-13

- This list moved here from NOTICE, which is again identical to upstream's, so that upstream
  changes to NOTICE merge without conflicts.
- The release check only flags explicit intents for extension classes, not intents for other apps.

## 2026-12-23

- The bundle's identity is set in a separate block at the end of `patches/build.gradle.kts`, leaving
  upstream's block unchanged.
- The daily sync also moves the forked library to the version upstream asks for, and leaves out
  changes to upstream's workflows.

The full list of changes is in the git history of the fork.
