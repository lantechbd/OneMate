package com.lantechbd.onemate.ui

import android.widget.Toast
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.clickable
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lantechbd.onemate.data.AccountViewModel
import com.lantechbd.onemate.data.SignInResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Wrong-PIN counter shared by all screens: 5 wrong tries lock the PIN for 30 seconds. */
object PinSession {
    var failed = 0
    var blockedUntil = 0L
}

/**
 * Security check before a sensitive change in the khata. It is asked EVERY time, with no "stay unlocked" window,
 * so nobody holding the phone can change anything:
 *  - normal changes: the phone's own lock (face, fingerprint, pattern or phone PIN); if the person cancels it or the
 *    phone has no lock, the app PIN is asked instead;
 *  - [hard] changes (deleting a customer with all entries): always the app PIN, which only the owner knows.
 * If no app PIN exists yet, it is created first.
 */
class PinGate internal constructor(private val vm: AccountViewModel, private val scope: CoroutineScope, private val activity: () -> androidx.fragment.app.FragmentActivity?) {
    /** 0 = closed, 1 = create PIN, 2 = ask PIN, 3 = set a new PIN after Google confirmation */
    var step by mutableStateOf(0)
        private set
    var error by mutableStateOf<String?>(null)
    private var action: (() -> Unit)? = null

    /** What the lock of the phone writes under its title; the khata words when it is empty. */
    private var say = ""

    fun require(hard: Boolean = true, say: String = "", run: () -> Unit) {
        this.say = say
        action = run
        error = null
        if (!hard && phoneLockAvailable()) askPhoneLock() else askAppPin()
    }

    private fun askAppPin() { step = if (vm.hasPin.value) 2 else 1 }

    private fun authenticators(): Int =
        if (android.os.Build.VERSION.SDK_INT >= 30) BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        else BiometricManager.Authenticators.BIOMETRIC_WEAK

    private fun phoneLockAvailable(): Boolean {
        val a = activity() ?: return false
        return BiometricManager.from(a).canAuthenticate(authenticators()) == BiometricManager.BIOMETRIC_SUCCESS
    }

    private fun askPhoneLock() {
        val a = activity() ?: run { askAppPin(); return }
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(t("Confirm it is you", "আপনি নিজে তা নিশ্চিত করুন"))
            .setSubtitle(say.ifEmpty { t("Unlock to change the khata", "খাতা বদলাতে আনলক করুন") })
            .setAllowedAuthenticators(authenticators())
            .apply {
                // The negative button is only allowed when the phone PIN / pattern is not offered in the same prompt.
                if (android.os.Build.VERSION.SDK_INT < 30) setNegativeButtonText(t("Use app PIN", "অ্যাপ পিন দিন"))
            }
            .build()
        val prompt = BiometricPrompt(a, ContextCompat.getMainExecutor(a), object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) { succeed() }
            // Cancelled or locked out: fall back to the app PIN, which is just as strong.
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) { askAppPin() }
        })
        prompt.authenticate(info)
    }

    /** Fingerprint / face only (no phone PIN or pattern): a quick alternative to typing the app PIN. */
    fun biometricAvailable(): Boolean {
        val a = activity() ?: return false
        return BiometricManager.from(a).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS
    }

    /** Asks for fingerprint / face. On cancel or failure the app PIN dialog simply stays open. */
    fun askBiometric() {
        val a = activity() ?: return
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(t("Confirm it is you", "আপনি নিজে তা নিশ্চিত করুন"))
            .setSubtitle(t("Fingerprint or face", "ফিঙ্গারপ্রিন্ট বা ফেস"))
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
            .setNegativeButtonText(t("Use app PIN", "অ্যাপ পিন দিন"))
            // No extra tap after the finger or face is recognised
            .setConfirmationRequired(false)
            .build()
        val prompt = BiometricPrompt(a, ContextCompat.getMainExecutor(a), object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) { succeed() }
        })
        prompt.authenticate(info)
    }

    fun close() { step = 0; error = null; action = null }

    internal fun toReset() { error = null; step = 3 }

    internal fun succeed() {
        PinSession.failed = 0
        val run = action
        step = 0; error = null; action = null
        run?.invoke()
    }

    internal fun create(pin: String, confirm: String) {
        val bad = newPinError(pin, confirm)
        when {
            bad != null -> error = bad
            vm.pinSyncing -> error = t("Still checking your account. Try again in a moment.", "অ্যাকাউন্ট যাচাই চলছে। একটু পরে আবার চেষ্টা করুন।")
            else -> scope.launch { vm.setPin(pin); succeed() }
        }
    }

    internal fun check(pin: String) {
        if (System.currentTimeMillis() < PinSession.blockedUntil) {
            error = t("Too many wrong attempts. Try again in 30 seconds.", "অনেকবার ভুল হয়েছে। ৩০ সেকেন্ড পরে আবার চেষ্টা করুন।")
            return
        }
        scope.launch {
            if (vm.verifyPin(pin)) succeed()
            else {
                PinSession.failed++
                if (PinSession.failed >= 5) { PinSession.failed = 0; PinSession.blockedUntil = System.currentTimeMillis() + 30_000L }
                error = t("Wrong PIN.", "ভুল পিন।")
            }
        }
    }

    internal fun vm() = vm
    internal fun scope() = scope
}

@Composable
fun rememberPinGate(vm: AccountViewModel = viewModel()): PinGate {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    return remember(vm) { PinGate(vm, scope) { context.findActivity() as? androidx.fragment.app.FragmentActivity } }
}

/** The PIN dialogs of [gate]. Put this once in the screen that uses the gate. */
@Composable
fun PinGateDialogs(gate: PinGate) {
    val context = LocalContext.current
    val vm = gate.vm()
    val scope = gate.scope()
    // The fingerprint / face prompt opens by itself when the PIN question appears; the finger is accepted at once
    androidx.compose.runtime.LaunchedEffect(gate.step) { if (gate.step == 2 && gate.biometricAvailable()) gate.askBiometric() }
    when (gate.step) {
        1 -> PinDialog(
            title = t("Create your PIN", "আপনার পিন তৈরি করুন"),
            message = t(
                "Changes to the khata are protected by a PIN so nobody else can change them. Choose a $PIN_MIN-$PIN_MAX digit PIN. The same PIN also protects locked history lines. If you forget it, you can reset it with your Google account.",
                "খাতার পরিবর্তন পিন দিয়ে সুরক্ষিত, যাতে অন্য কেউ বদলাতে না পারে। $PIN_MIN-$PIN_MAX সংখ্যার একটি পিন দিন। এই পিন লক করা হিস্টোরিও রক্ষা করে। ভুলে গেলে Google অ্যাকাউন্ট দিয়ে রিসেট করা যাবে।",
            ),
            submitLabel = t("Save PIN", "পিন সেভ করুন"),
            confirmField = true, error = gate.error,
            onSubmit = { pin, confirm -> gate.create(pin, confirm) },
            onDismiss = gate::close,
        )
        2 -> PinDialog(
            title = t("Enter your PIN", "আপনার পিন দিন"),
            message = t("This change to the khata needs your app PIN.", "খাতার এই পরিবর্তনের জন্য আপনার অ্যাপ পিন লাগবে।"),
            submitLabel = t("Continue", "চালিয়ে যান"),
            confirmField = false, error = gate.error,
            onSubmit = { pin, _ -> gate.check(pin) },
            onDismiss = gate::close,
            sideAction = if (gate.biometricAvailable()) ({
                Box(
                    Modifier.size(60.dp).clip(CircleShape).background(GColors.SurfaceHigh).clickable { gate.askBiometric() },
                    contentAlignment = Alignment.Center,
                ) { SvgIcon(Icons.Fingerprint, 34.dp, GColors.Amber, 1.8f) }
            }) else null,
            extra = {
                BasicText(
                    t("Forgot PIN?", "পিন ভুলে গেছেন?"),
                    modifier = Modifier.clickable {
                        val activity = context.findActivity()
                        if (vm.user.value == null || activity == null) {
                            Toast.makeText(context, t("Sign in with Google to reset your PIN.", "পিন রিসেট করতে Google দিয়ে লগইন করুন।"), Toast.LENGTH_LONG).show()
                        } else scope.launch {
                            when (vm.reauthenticate(activity)) {
                                SignInResult.Success -> gate.toReset()
                                SignInResult.Cancelled -> {}
                                else -> Toast.makeText(context, t("Could not confirm your Google account. Please try again.", "Google অ্যাকাউন্ট নিশ্চিত করা যায়নি। আবার চেষ্টা করুন।"), Toast.LENGTH_LONG).show()
                            }
                        }
                    }.padding(vertical = 4.dp),
                    style = label(14, GColors.Amber, FontWeight.SemiBold),
                )
            },
        )
        3 -> PinDialog(
            title = t("Set a new PIN", "নতুন পিন দিন"),
            message = t("Your Google account is confirmed.", "আপনার Google অ্যাকাউন্ট নিশ্চিত হয়েছে।"),
            submitLabel = t("Save PIN", "পিন সেভ করুন"),
            confirmField = true, error = gate.error,
            onSubmit = { pin, confirm -> gate.create(pin, confirm) },
            onDismiss = gate::close,
        )
        else -> {}
    }
}
