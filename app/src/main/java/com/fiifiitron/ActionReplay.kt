
package com.fiifiitron

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import org.json.JSONArray
import org.json.JSONObject

private val ARGreen = Color(0xFFB8F34B)
private val ARCyan = Color(0xFF00E5F2)
private val ARDark = Color(0xFF071115)
private val ARPanel = Color(0xFF101D20)

private const val AR_PREFS = "fiifitron_action_replay"

@Composable
fun ActionReplayButton(
    emulator: NativeEmulator?,
    romKey: String,
    modifier: Modifier = Modifier
) {
    var showPanel by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .size(58.dp)
            .shadow(12.dp, CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF355C19),
                        Color(0xFF142A12),
                        ARDark
                    )
                ),
                CircleShape
            )
            .border(
                2.dp,
                Brush.sweepGradient(
                    listOf(
                        ARCyan,
                        ARGreen,
                        Color(0xFF5BFF8A),
                        ARCyan
                    )
                ),
                CircleShape
            )
            .clickable(enabled = emulator?.isCreated == true) {
                showPanel = true
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                "★",
                color = ARGreen,
                fontSize = 25.sp,
                lineHeight = 25.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                "AR",
                color = ARCyan,
                fontSize = 11.sp,
                lineHeight = 11.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp
            )
        }
    }

    if (showPanel && emulator != null) {
        ActionReplayDialog(
            emulator = emulator,
            romKey = romKey,
            onDismiss = { showPanel = false }
        )
    }
}

@Composable
private fun ActionReplayDialog(
    emulator: NativeEmulator,
    romKey: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    var cheats by remember(romKey) {
        mutableStateOf(loadReplayCheats(context, romKey))
    }

    var cheatName by remember { mutableStateOf("") }
    var cheatCode by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }

    fun saveAndApply(updated: List<ReplayCheat>) {
        cheats = updated
        saveReplayCheats(context, romKey, updated)

        val applied = emulator.applyCheats(updated)

        message = if (applied) {
            "CODES MIS À JOUR"
        } else {
            "ÉCHEC DE L'APPLICATION DES CODES"
        }
    }

    LaunchedEffect(emulator, romKey) {
        val applied = emulator.applyCheats(cheats)
        if (!applied) {
            message = "IMPOSSIBLE DE CHARGER LES CODES"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ARDark,
        titleContentColor = ARGreen,
        textContentColor = Color.White,
        title = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "★ ACTION REPLAY ★",
                    color = ARGreen,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.5.sp
                )
                Text(
                    "GAMESHARK • GAME GENIE",
                    color = ARCyan,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                OutlinedTextField(
                    value = cheatName,
                    onValueChange = { cheatName = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Nom du code") }
                )

                OutlinedTextField(
                    value = cheatCode,
                    onValueChange = { cheatCode = it.uppercase() },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Code de triche") },
                    placeholder = {
                        Text("Ex. : 01XXYYZZ")
                    }
                )

                Button(
                    onClick = {
                        val cleanCode = cheatCode
                            .trim()
                            .replace(" ", "")
                            .replace("-", "")
                            .uppercase()

                        if (cleanCode.isEmpty()) {
                            message = "ENTRE UN CODE"
                        } else {
                            val newCheat = ReplayCheat(
                                name = cheatName.trim()
                                    .ifBlank { "NOUVEAU CODE" },
                                code = cleanCode,
                                enabled = true
                            )

                            val updated = cheats + newCheat
                            saveAndApply(updated)

                            cheatName = ""
                            cheatCode = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ARGreen,
                        contentColor = Color(0xFF101A0A)
                    )
                ) {
                    Text(
                        "AJOUTER LE CODE",
                        fontWeight = FontWeight.Black
                    )
                }

                if (message != null) {
                    Text(
                        text = message!!,
                        color = ARCyan,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "MES CODES",
                        color = ARGreen,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp
                    )
                    Text(
                        "${cheats.size} CODE(S)",
                        color = ARCyan,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (cheats.isEmpty()) {
                    Text(
                        "AUCUN CODE ENREGISTRÉ",
                        color = Color.LightGray,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 190.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        itemsIndexed(
                            items = cheats,
                            key = { index, cheat ->
                                "${cheat.code}_$index"
                            }
                        ) { index, cheat ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        ARPanel,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .border(
                                        1.dp,
                                        ARCyan.copy(alpha = 0.35f),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        cheat.name,
                                        color = ARGreen,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        cheat.code,
                                        color = Color.White,
                                        fontSize = 10.sp
                                    )
                                }

                                Switch(
                                    checked = cheat.enabled,
                                    onCheckedChange = { enabled ->
                                        val updated = cheats.toMutableList()
                                        updated[index] = cheat.copy(
                                            enabled = enabled
                                        )
                                        saveAndApply(updated)
                                    }
                                )

                                TextButton(
                                    onClick = {
                                        val updated = cheats
                                            .toMutableList()
                                            .also { it.removeAt(index) }
                                        saveAndApply(updated)
                                    }
                                ) {
                                    Text(
                                        "✕",
                                        color = Color(0xFFFF6570),
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        saveAndApply(emptyList())
                        message = "TOUS LES CODES SUPPRIMÉS"
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color(0xFFFF7880)
                    )
                ) {
                    Text("EFFACER TOUS LES CODES")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    "FERMER",
                    color = ARCyan,
                    fontWeight = FontWeight.Black
                )
            }
        }
    )
}

private fun loadReplayCheats(
    context: Context,
    romKey: String
): List<ReplayCheat> {
    return try {
        val prefs = context.getSharedPreferences(
            AR_PREFS,
            Context.MODE_PRIVATE
        )

        val raw = prefs.getString("codes_$romKey", "[]")
            ?: "[]"

        val json = JSONArray(raw)
        val result = mutableListOf<ReplayCheat>()

        for (index in 0 until json.length()) {
            val item = json.optJSONObject(index) ?: continue

            result.add(
                ReplayCheat(
                    name = item.optString("name", "CODE"),
                    code = item.optString("code", ""),
                    enabled = item.optBoolean("enabled", true)
                )
            )
        }

        result
    } catch (_: Exception) {
        emptyList()
    }
}

private fun saveReplayCheats(
    context: Context,
    romKey: String,
    cheats: List<ReplayCheat>
) {
    try {
        val json = JSONArray()

        cheats.forEach { cheat ->
            json.put(
                JSONObject().apply {
                    put("name", cheat.name)
                    put("code", cheat.code)
                    put("enabled", cheat.enabled)
                }
            )
        }

        context.getSharedPreferences(
            AR_PREFS,
            Context.MODE_PRIVATE
        ).edit()
            .putString("codes_$romKey", json.toString())
            .apply()
    } catch (_: Exception) {
    }
}
