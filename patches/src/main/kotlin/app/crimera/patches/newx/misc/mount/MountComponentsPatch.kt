/*
 * Copyright (C) 2026 juanmacasado <https://github.com/juanmacasado/piko>
 *
 * See the included NOTICE file for GPLv3 §7(b) terms that apply to this code.
 */

package app.crimera.patches.newx.misc.mount

import app.crimera.patches.newx.misc.extension.newXExtensionPatch
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceXml
import app.morphe.patcher.util.proxy.mutableTypes.MutableClass
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.morphe.patcher.util.smali.toInstruction
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.builder.MethodImplementationBuilder
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod
import com.android.tools.smali.dexlib2.immutable.ImmutableMethodParameter
import java.util.logging.Logger

private const val MOUNT_COMPONENTS_DESCRIPTOR = "Lapp/morphe/extension/crimera/mount/MountComponents;"
private const val CLASS_LOADER = "Ljava/lang/ClassLoader;"
private const val STRING = "Ljava/lang/String;"
private const val INTENT = "Landroid/content/Intent;"

private data class FactoryMethod(
    val name: String,
    val returnType: String,
    val resolver: String,
)

private val FACTORY_METHODS = listOf(
    FactoryMethod("instantiateActivity", "Landroid/app/Activity;", "resolveActivity"),
    FactoryMethod("instantiateReceiver", "Landroid/content/BroadcastReceiver;", "resolveReceiver"),
)

/**
 * Lets the extension's activities and broadcast receivers run on a mount install.
 *
 * A mount install keeps the stock manifest registered, so the components other patches add to the
 * manifest do not exist for the system. The stock manifest does declare an
 * `android:appComponentFactory` (AndroidX merges `CoreComponentFactory` into every app that uses
 * it), and that class is loaded from the patched dex. Its `instantiateActivity` and
 * `instantiateReceiver` are hooked so that `MountComponents` can swap a registered stock class
 * for an extension class carried by the intent. On a standard install the extension components
 * are registered, `MountComponents` never redirects, and the hook only returns its input.
 */
internal val newXMountComponentsPatch =
    patch(
        description = "Hosts extension activities and receivers in stock components on mount installs.",
    ) {
        dependsOn(newXExtensionPatch)

        execute {
            val factory =
                resourceXml("AndroidManifest.xml").use { manifest ->
                    manifest.elements("application").firstOrNull()
                        ?.attribute("android:appComponentFactory")
                }

            if (factory.isNullOrBlank()) {
                // Standard installs do not need the hook; mount installs then cannot open the
                // extension screens, which MountComponents detects and reports at runtime.
                Logger.getLogger(this::class.java.name).warning(
                    "The manifest declares no appComponentFactory; extension activities and " +
                        "receivers will only work on a standard install",
                )
                return@execute
            }

            val factoryClass = mutableClassDefBy("L${factory.replace('.', '/')};")
            FACTORY_METHODS.forEach { factoryClass.hookFactoryMethod(it) }
        }
    }

private fun MutableClass.hookFactoryMethod(target: FactoryMethod) {
    val parameters = listOf(CLASS_LOADER, STRING, INTENT)
    val resolve =
        "invoke-static/range { p2 .. p3 }, $MOUNT_COMPONENTS_DESCRIPTOR->${target.resolver}" +
            "($STRING$INTENT)$STRING\n" +
            "move-result-object p2"

    val existing =
        methods.firstOrNull { method ->
            method.name == target.name &&
                method.returnType == target.returnType &&
                method.parameterTypes.map(CharSequence::toString) == parameters
        }
    if (existing != null) {
        if (AccessFlags.ABSTRACT.isSet(existing.accessFlags) || existing.implementation == null) {
            throw PatchException("$type.${target.name} has no implementation to hook")
        }
        existing.addInstructions(0, resolve)
        return
    }

    // The factory inherits the method: override it with one that resolves, then calls super.
    val superclass = superclass ?: throw PatchException("$type has no superclass")
    val placeholder =
        MethodImplementationBuilder(5).apply {
            addInstruction("return-void".toInstruction())
        }.methodImplementation
    val override =
        MutableMethod(
            ImmutableMethod(
                type,
                target.name,
                parameters.map { ImmutableMethodParameter(it, emptySet(), null) },
                target.returnType,
                AccessFlags.PUBLIC.value,
                emptySet(),
                emptySet(),
                placeholder,
            ),
        )
    methods.add(override)
    val implementation =
        override.implementation ?: throw PatchException("$type.${target.name} override has no body")
    implementation.removeInstruction(implementation.instructions.lastIndex)
    override.addInstructions(
        0,
        """
            $resolve
            invoke-super/range { p0 .. p3 }, $superclass->${target.name}($CLASS_LOADER$STRING$INTENT)${target.returnType}
            move-result-object v0
            return-object v0
        """.trimIndent(),
    )
}
