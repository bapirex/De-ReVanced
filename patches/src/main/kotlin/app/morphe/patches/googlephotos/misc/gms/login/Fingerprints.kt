package app.morphe.patches.googlephotos.misc.gms.login

import app.morphe.patcher.Fingerprint

/**
 * Fingerprint for the SyncDeviceAccounts foreground wrapper method.
 *
 * In Google Photos v7.69 this is `afgu.f()`. It wraps the synchronized `g()` which
 * queries MicroG for device accounts and deletes any Photos accounts not found in
 * the result — causing forced logout when MicroG is temporarily unavailable.
 *
 * The string "Failed to load device accounts in foreground" is a stable log message
 * that survives ProGuard obfuscation across versions.
 */
internal object SyncDeviceAccountsForegroundFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf(),
    strings = listOf("Failed to load device accounts in foreground"),
)
