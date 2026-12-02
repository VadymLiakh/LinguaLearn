package ua.kpi.lingualearn.speech

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState

/**
 * Розпізнавання мовлення через системний сервіс (RecognizerIntent).
 * Повертає функцію запуску: speechInput("en") відкриває системний діалог «Говоріть»,
 * а результат (список гіпотез) передається в onResult.
 * Цей спосіб не потребує дозволу RECORD_AUDIO — запис виконує системний застосунок.
 */
@Composable
fun rememberSpeechInput(
    onResult: (List<String>) -> Unit,
    onUnavailable: () -> Unit,
): (String) -> Unit {
    val resultCallback = rememberUpdatedState(onResult)
    val unavailable = rememberUpdatedState(onUnavailable)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val list = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS).orEmpty()
            resultCallback.value(list)
        }
    }
    return { lang ->
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, TtsManager.recognizerTag(lang))
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Говоріть…")
        }
        try {
            launcher.launch(intent)
        } catch (e: ActivityNotFoundException) {
            unavailable.value()
        }
    }
}
