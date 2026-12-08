package app.crimera.patches.newx.utils

import app.morphe.patcher.patch.InstallerType
import app.morphe.patcher.patch.PatchAvailability
import app.morphe.patcher.patch.PatchBuilder

/**
 * Upstream marks the NewX patches that need settings or downloader components with this, because
 * a mount install keeps the stock manifest and never registers those components. In this fork
 * `newXMountComponentsPatch` hosts them in stock components instead, so the marker no longer makes
 * a patch unavailable on mounts and only keeps its default selection.
 *
 * Upstream's calls are left as they are so merging upstream does not conflict on them, and new
 * upstream patches work on mounts without changes. A patch that needs the manifest itself uses
 * [requiresStandardInstall]. A new manifest component would need hosting first; the release
 * workflow checks for one (see FORK.md).
 */
@Suppress("UNUSED_PARAMETER")
internal fun PatchBuilder<*>.unsupportedOnMount(default: Boolean = true) {
}

/**
 * For changes that only take effect through the manifest, such as a package rename, which a mount
 * install keeps. Apply it to selectable patches: availability is selection metadata and is not
 * inherited from their dependencies.
 *
 * [default] must match the patch declaration so non-mount selection keeps its existing behavior.
 */
internal fun PatchBuilder<*>.requiresStandardInstall(default: Boolean = true) {
    availability { installer, _ ->
        when {
            installer == InstallerType.MOUNT -> PatchAvailability.UNAVAILABLE
            default -> PatchAvailability.ENABLED
            else -> PatchAvailability.DISABLED
        }
    }
}
