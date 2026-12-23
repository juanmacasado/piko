# Piko Mount fork

This repository is an unofficial fork of [crimera/piko](https://github.com/crimera/piko). It is
licensed, like upstream, under the GNU GPL v3.0 or later with the attribution term in
[NOTICE](NOTICE). What the fork changes, with dates, is listed in [MODIFICATIONS.md](MODIFICATIONS.md).

## Branches

| Branch | Contents |
|---|---|
| `main` | Upstream `dev` plus the fork's commits. Morphe Manager reads `patches-bundle.json` from here. |
| `dev` | A copy of `main`, so Morphe's pre-release channel also stays on the fork. Do not commit to it. |

The forked library lives in [juanmacasado/piko-patches-library](https://github.com/juanmacasado/piko-patches-library)
on its `mount` branch, checked out here as the `piko-patches-library-lib` submodule. Upstream's
`settings.gradle.kts` builds against that folder instead of the published library when it exists.

## Releases

[`mount-release.yml`](.github/workflows/mount-release.yml) runs on every push to `main`. It builds
the bundle, publishes a release named after the upstream version plus a mount counter
(`3.12.0-dev.6.mount.4`, `3.12.0-mount.9`), and updates `patches-bundle.json` on `main` and `dev`. Upstream's own
release and translation workflows are disabled in this fork, as they need upstream's secrets.

## How mount support stays small

Upstream marks the NewX patches that need settings or downloader components with
`unsupportedOnMount()`. The fork keeps those calls exactly as upstream writes them and turns the
function into a no-op in [`InstallAvailability.kt`](patches/src/main/kotlin/app/crimera/patches/newx/utils/InstallAvailability.kt),
so merges do not conflict on them and new upstream patches work on mounts unchanged. Clone, which
needs the manifest itself, uses `requiresStandardInstall()` instead.

Before building, `mount-release.yml` runs [`check_mount_components.py`](.github/scripts/check_mount_components.py).
It fails the release when upstream declares a NewX manifest component that `MountComponents`
does not host, or builds an explicit intent for an extension class without going through it.
Route the new component through `MountComponents.activityIntent` or `receiverIntent`, then add it
to `HOSTED` in the script.

## Updating from upstream

Two scheduled workflows run every day:

1. The library fork's [`sync-upstream.yml`](https://github.com/juanmacasado/piko-patches-library/blob/mount/.github/workflows/sync-upstream.yml)
   merges the latest upstream library release into `mount`.
2. This repository's [`sync-upstream.yml`](.github/workflows/sync-upstream.yml) merges upstream `dev`
   into `main`, moves the submodule to the library version upstream asks for in
   `gradle/libs.versions.toml`, and starts a release. If the library fork does not have that
   version yet, it merges nothing and tries again the next day.

Changes to upstream's own workflows are left out, as they are disabled here.

Either one fails, and GitHub sends a notification, when the merge conflicts, usually because
upstream changed a line the fork also changed. To keep that rare, the fork leaves upstream's lines
as they are where it can: its bundle identity is a separate block at the end of
`patches/build.gradle.kts`, and its list of changes is in `MODIFICATIONS.md` instead of `NOTICE`.

To merge by hand:

```bash
git remote add upstream https://github.com/crimera/piko.git   # once
git config merge.ours.driver true                             # once, see .gitattributes
git fetch upstream dev
git switch main
git merge upstream/dev
# resolve conflicts, build with ./gradlew :patches:buildAndroid, then
git push origin main
```

And for the library, before the above if upstream asks for a newer version:

```bash
cd piko-patches-library-lib
git remote add upstream https://github.com/crimera/piko-patches-library.git   # once
git switch mount && git fetch upstream dev && git merge upstream/dev && git push origin mount
cd .. && git add piko-patches-library-lib && git commit -m "build: Update the forked library"
```
