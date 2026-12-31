package com.fabiobassi.famigliab.wear.ui.components

import android.app.Activity
import android.app.RemoteInput
import android.content.Intent
import android.view.inputmethod.EditorInfo
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.ButtonGroup
import androidx.wear.compose.material3.CompactButtonDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TextButton
import androidx.wear.compose.material3.TextButtonDefaults
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import androidx.wear.input.RemoteInputIntentHelper
import androidx.wear.input.wearableExtender
import com.fabiobassi.famigliab.wear.R
import com.fabiobassi.famigliab.wear.theme.FamigliABWearTheme

private const val REMOTE_INPUT_KEY = "famigliab_wear_text_input"

class RemoteTextInputController(
    private val launchIntent: (Intent) -> Unit,
) {
    fun launch(
        label: String,
        suggestions: Array<CharSequence>? = null,
        allowEmojis: Boolean = true,
    ) {
        val remoteInput = RemoteInput.Builder(REMOTE_INPUT_KEY)
            .setLabel(label)
            .apply {
                if (!suggestions.isNullOrEmpty()) {
                    setChoices(suggestions)
                }
            }
            .wearableExtender {
                setEmojisAllowed(allowEmojis)
                setInputActionType(EditorInfo.IME_ACTION_DONE)
            }
            .build()

        val intent = RemoteInputIntentHelper.createActionRemoteInputIntent()
        RemoteInputIntentHelper.putRemoteInputsExtra(intent, listOf(remoteInput))
        RemoteInputIntentHelper.putTitleExtra(intent, label)
        launchIntent(intent)
    }
}

@Composable
fun rememberRemoteTextInput(onResult: (String) -> Unit): RemoteTextInputController {
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { activityResult ->
        if (activityResult.resultCode == Activity.RESULT_OK) {
            val results = RemoteInput.getResultsFromIntent(activityResult.data)
            val text = results?.getCharSequence(REMOTE_INPUT_KEY)?.toString()?.trim()
            if (!text.isNullOrEmpty()) {
                onResult(text)
            }
        }
    }
    return remember(launcher) {
        RemoteTextInputController { intent -> launcher.launch(intent) }
    }
}

@Composable
fun PersonSelectorGroup(
    selectedPerson: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val fabInteraction = remember { MutableInteractionSource() }
    val sabInteraction = remember { MutableInteractionSource() }

    ButtonGroup(modifier = modifier.fillMaxWidth()) {
        if (selectedPerson == "FAB") {
            Button(
                onClick = { onSelect("FAB") },
                interactionSource = fabInteraction,
                modifier = Modifier.animateWidth(fabInteraction),
            ) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("Fab")
                }
            }
        } else {
            FilledTonalButton(
                onClick = { onSelect("FAB") },
                interactionSource = fabInteraction,
                modifier = Modifier.animateWidth(fabInteraction),
            ) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("Fab")
                }
            }
        }

        if (selectedPerson == "SAB") {
            Button(
                onClick = { onSelect("SAB") },
                interactionSource = sabInteraction,
                modifier = Modifier.animateWidth(sabInteraction),
            ) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("Sab")
                }
            }
        } else {
            FilledTonalButton(
                onClick = { onSelect("SAB") },
                interactionSource = sabInteraction,
                modifier = Modifier.animateWidth(sabInteraction),
            ) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("Sab")
                }
            }
        }
    }
}

/**
 * Circular-watch-friendly on-display numeric keypad for fast expense amounts and odometer entry,
 * with a fallback button to invoke the system Wear OS on-display keyboard / voice input.
 */
@Composable
fun WearNumericKeypadScreen(
    title: String,
    initialValue: String,
    suffix: String,
    allowDecimal: Boolean,
    onConfirm: (String) -> Unit,
) {
    var input by remember(initialValue) { mutableStateOf(initialValue) }
    val keyboardInput = rememberRemoteTextInput { typed ->
        val sanitized = typed.replace(",", ".").filter { ch ->
            ch.isDigit() || (allowDecimal && ch == '.')
        }
        if (sanitized.isNotEmpty()) {
            input = sanitized
        }
    }

    val isValid = if (allowDecimal) {
        (input.toDoubleOrNull() ?: 0.0) > 0.0
    } else {
        (input.toIntOrNull() ?: -1) >= 0 && input.isNotEmpty()
    }

    fun appendDigit(digit: String) {
        if (input.length >= 9) return
        if (allowDecimal && input.contains('.')) {
            val decimals = input.substringAfter('.')
            if (decimals.length >= 2) return
        }
        input = if (input == "0" && digit != ".") digit else input + digit
    }

    fun appendDecimal() {
        if (!allowDecimal || input.contains('.')) return
        input = if (input.isEmpty()) "0." else "$input."
    }

    fun backspace() {
        if (input.isNotEmpty()) {
            input = input.dropLast(1)
        }
    }

    val displayText = if (input.isEmpty()) "0 $suffix" else "$input $suffix"

    ScreenScaffold {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = displayText,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )

                KeypadRow(
                    keys = listOf("1", "2", "3"),
                    onKeyClick = ::appendDigit,
                    modifier = Modifier.weight(1f),
                )
                KeypadRow(
                    keys = listOf("4", "5", "6"),
                    onKeyClick = ::appendDigit,
                    modifier = Modifier.weight(1f),
                )
                KeypadRow(
                    keys = listOf("7", "8", "9"),
                    onKeyClick = ::appendDigit,
                    modifier = Modifier.weight(1f),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (allowDecimal) {
                        TextButton(
                            onClick = ::appendDecimal,
                            modifier = Modifier
                                .weight(1f)
                                .height(26.dp),
                            colors = TextButtonDefaults.filledTonalTextButtonColors(),
                        ) {
                            Text(text = ".", style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        TextButton(
                            onClick = { keyboardInput.launch(label = title, allowEmojis = false) },
                            modifier = Modifier
                                .weight(1f)
                                .height(26.dp),
                            colors = TextButtonDefaults.filledTonalTextButtonColors(),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Keyboard,
                                contentDescription = stringResource(R.string.keyboard_input),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    TextButton(
                        onClick = { appendDigit("0") },
                        modifier = Modifier
                            .weight(1f)
                            .height(26.dp),
                        colors = TextButtonDefaults.filledTonalTextButtonColors(),
                    ) {
                        Text(text = "0", style = MaterialTheme.typography.labelLarge)
                    }

                    TextButton(
                        onClick = ::backspace,
                        onLongClick = { input = "" },
                        modifier = Modifier
                            .weight(1f)
                            .height(26.dp),
                        colors = TextButtonDefaults.filledTonalTextButtonColors(),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = stringResource(R.string.cancel),
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }

            EdgeButton(
                onClick = { if (isValid) onConfirm(input) },
                enabled = isValid,
                buttonSize = EdgeButtonSize.ExtraSmall,
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = stringResource(R.string.done),
                    modifier = Modifier.size(CompactButtonDefaults.SmallIconSize),
                )
            }
        }
    }
}

@Composable
private fun KeypadRow(
    keys: List<String>,
    onKeyClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        keys.forEach { key ->
            TextButton(
                onClick = { onKeyClick(key) },
                modifier = Modifier
                    .weight(1f)
                    .height(26.dp),
                colors = TextButtonDefaults.filledTonalTextButtonColors(),
            ) {
                Text(text = key, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@WearPreviewDevices
@Composable
private fun WearNumericKeypadPreview() {
    FamigliABWearTheme(useDynamicColor = false) {
        AppScaffold {
            WearNumericKeypadScreen(
                title = "Enter amount",
                initialValue = "24.50",
                suffix = "€",
                allowDecimal = true,
                onConfirm = {},
            )
        }
    }
}
