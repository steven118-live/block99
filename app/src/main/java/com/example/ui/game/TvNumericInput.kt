package com.example.ui.game

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.theme.GoldRank
import com.example.ui.theme.HudBorderBright
import com.example.ui.theme.HudBorderCyan
import com.example.ui.theme.HudNavyFill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.PauseBlue
import com.example.ui.theme.PauseCyan
import com.example.ui.theme.TextCyanLabel
import com.example.ui.theme.TextMutedBlue
import com.example.ui.theme.TextWhiteDigit

/**
 * Rock-solid, zero-jitter numeric control for Android TV D-pad navigation.
 * Avoids mounting an active BasicTextField / IME session inside verticalScroll on TV focus,
 * completely eliminating the viewport resize / bringIntoView jitter loop.
 * Users can step with −/+ directly or press OK on the value box to open a clean remote keypad dialog.
 */
@Composable
fun TvNumericStepperField(
    label: String,
    value: Int,
    minValue: Int,
    maxValue: Int,
    step: Int = 1,
    testTag: String,
    onValueCommit: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showKeypad by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            color = TextMutedBlue,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .tvFocusHighlight(RoundedCornerShape(10.dp))
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0A1D47))
                    .border(1.4.dp, HudBorderCyan.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                    .clickable(enabled = value > minValue) {
                        onValueCommit((value - step).coerceIn(minValue, maxValue))
                    }
                    .testTag("${testTag}_minus"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Remove,
                    contentDescription = label,
                    tint = if (value > minValue) TextCyanLabel else TextMutedBlue.copy(alpha = 0.35f),
                    modifier = Modifier.size(22.dp),
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .tvFocusHighlight(RoundedCornerShape(10.dp))
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0A1D47))
                    .border(1.4.dp, HudBorderCyan.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                    .clickable { showKeypad = true }
                    .padding(horizontal = 12.dp)
                    .testTag(testTag),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = value.toString(),
                        color = GoldRank,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        maxLines = 1,
                    )
                    Text(
                        text = stringResource(R.string.tv_keypad_edit_hint),
                        color = TextMutedBlue,
                        fontSize = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .tvFocusHighlight(RoundedCornerShape(10.dp))
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0A1D47))
                    .border(1.4.dp, HudBorderCyan.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                    .clickable(enabled = value < maxValue) {
                        onValueCommit((value + step).coerceIn(minValue, maxValue))
                    }
                    .testTag("${testTag}_plus"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = label,
                    tint = if (value < maxValue) TextCyanLabel else TextMutedBlue.copy(alpha = 0.35f),
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }

    if (showKeypad) {
        TvNumericKeypadDialog(
            title = label,
            initialValue = value,
            minValue = minValue,
            maxValue = maxValue,
            onConfirm = { picked ->
                showKeypad = false
                onValueCommit(picked)
            },
            onDismiss = { showKeypad = false },
        )
    }
}

@Composable
private fun TvNumericKeypadDialog(
    title: String,
    initialValue: Int,
    minValue: Int,
    maxValue: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val maxDigits = maxValue.toString().length.coerceAtLeast(1)
    var draft by remember { mutableStateOf(initialValue.toString()) }
    val firstKeyFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { firstKeyFocus.requestFocus() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BackHandler(onBack = onDismiss)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xC2050D26))
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 320.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(HudNavyFill)
                    .border(2.dp, HudBorderCyan, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = title,
                    color = TextCyanLabel,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0A1D47))
                        .border(1.6.dp, GoldRank.copy(alpha = 0.85f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = draft.ifEmpty { "_" },
                        color = GoldRank,
                        fontFamily = OrbitronFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        letterSpacing = 2.sp,
                    )
                }
                Text(
                    text = stringResource(R.string.tv_keypad_range_hint, minValue, maxValue),
                    color = TextMutedBlue,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                )

                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                )
                rows.forEachIndexed { rIdx, row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        row.forEachIndexed { cIdx, digit ->
                            val isFirst = rIdx == 0 && cIdx == 0
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .then(if (isFirst) Modifier.focusRequester(firstKeyFocus) else Modifier)
                                    .tvFocusHighlight(RoundedCornerShape(10.dp))
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF14316B))
                                    .border(1.2.dp, HudBorderCyan.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                    .clickable {
                                        val next = (if (draft == "0") digit else draft + digit).take(maxDigits)
                                        draft = next
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = digit,
                                    color = TextWhiteDigit,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                )
                            }
                        }
                    }
                }

                // Bottom row: Clear | 0 | Backspace
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .tvFocusHighlight(RoundedCornerShape(10.dp))
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF2B1020))
                            .border(1.2.dp, HudBorderCyan.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                            .clickable { draft = "" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.tv_keypad_clear),
                            color = TextCyanLabel,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 1,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .tvFocusHighlight(RoundedCornerShape(10.dp))
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF14316B))
                            .border(1.2.dp, HudBorderCyan.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .clickable {
                                if (draft != "0" && draft.length < maxDigits) {
                                    draft += "0"
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "0",
                            color = TextWhiteDigit,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .tvFocusHighlight(RoundedCornerShape(10.dp))
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF14316B))
                            .border(1.2.dp, HudBorderCyan.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .clickable {
                                if (draft.isNotEmpty()) draft = draft.dropLast(1)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = stringResource(R.string.tv_keypad_clear),
                            tint = TextCyanLabel,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, TextMutedBlue.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .tvFocusHighlight(RoundedCornerShape(12.dp)),
                    ) {
                        Text(
                            text = stringResource(R.string.tv_keypad_cancel),
                            color = TextMutedBlue,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                    Button(
                        onClick = {
                            val parsed = draft.toIntOrNull()?.coerceIn(minValue, maxValue) ?: initialValue
                            onConfirm(parsed)
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            contentColor = Color(0xFF041736),
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .tvFocusHighlight(RoundedCornerShape(12.dp))
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.horizontalGradient(listOf(PauseCyan, HudBorderBright, PauseBlue))),
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.tv_keypad_confirm),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
