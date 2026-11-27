package app.crimera.patches.newx.utils

import app.morphe.patcher.patch.InstallerType
import app.morphe.patcher.patch.PatchAvailability
import app.morphe.patcher.patch.PatchBuilder

/**
 * Mounts retain the stock manifest registrations. Extension activities and receivers still work
 * there because `newXMountComponentsPatch` hosts them in stock components, but changes that only
 * take effect through the manifest itself, such as a package rename, cannot. Apply this
 * to selectable patches: availability is selection metadata and is not inherited from their
 * dependencies.
 *
 * [default] must match the patch declaration so non-mount selection keeps its existing behavior.
 */
internal fun PatchBuilder<*>.unsupportedOnMount(default: Boolean = true) {
    availability { installer, _ ->
        when {
            installer == InstallerType.MOUNT -> PatchAvailability.UNAVAILABLE
            default -> PatchAvailability.ENABLED
            else -> PatchAvailability.DISABLED
        }
    }
}
