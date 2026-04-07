package app.morphe.patches.googlephotos.misc.gms.login

import app.morphe.patches.googlephotos.misc.extension.sharedExtensionPatch
import app.morphe.patches.shared.compat.AppCompatibilities
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.util.smali.ExternalLabel
import com.android.tools.smali.dexlib2.Opcode

private const val EXTENSION_CLASS_DESCRIPTOR =
    "Lapp/morphe/extension/shared/patches/GmsCoreSupportPatch;"

/**
 * Prevents Google Photos from deleting the logged-in account when MicroG is temporarily
 * unavailable (e.g., after Android kills its process).
 *
 * Root cause: On every `onResume()`, Photos fires `SyncDeviceAccountsTask` which queries
 * MicroG for device accounts. If MicroG returns empty (process killed, not yet restarted),
 * the task deletes ALL Photos accounts from SharedPreferences — forcing a logout.
 *
 * This patch guards the sync method: if MicroG's auth content provider is unreachable or
 * not responding, the sync is skipped entirely, preserving the existing account state.
 */
@Suppress("unused")
val preventAccountDeletionPatch = bytecodePatch(
    name = "Prevent account deletion on resume",
    description = "Prevents Google Photos from deleting the logged-in account " +
        "when MicroG is temporarily unavailable after a process kill.",
) {
    compatibleWith(AppCompatibilities.GOOGLE_PHOTOS)

    dependsOn(sharedExtensionPatch)

    execute {
        SyncDeviceAccountsForegroundFingerprint.method.apply {
            // Find the first return-void instruction to use as the skip target.
            val returnInstruction = instructions.first { it.opcode == Opcode.RETURN_VOID }

            // Inject a guard at the very start of the method. If MicroG's auth provider
            // is unavailable, skip the entire sync (which would otherwise delete accounts).
            addInstructionsWithLabels(
                0,
                """
                    invoke-static {}, $EXTENSION_CLASS_DESCRIPTOR->shouldSkipDeviceAccountSync()Z
                    move-result v0
                    if-nez v0, :skip
                """.trimIndent(),
                ExternalLabel("skip", returnInstruction),
            )
        }
    }
}
