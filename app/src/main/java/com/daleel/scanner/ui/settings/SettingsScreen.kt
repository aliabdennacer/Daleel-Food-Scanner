package com.daleel.scanner.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daleel.scanner.BuildConfig
import com.daleel.scanner.R
import com.daleel.scanner.data.KeyCheck
import kotlinx.coroutines.launch
import com.daleel.scanner.ui.theme.DaleelColors

@Composable
fun SettingsScreen(geminiKey: String, onSaveKey: (String) -> Unit, onTestKey: suspend (String) -> KeyCheck) {
    val context = LocalContext.current
    var key by remember(geminiKey) { mutableStateOf(geminiKey) }
    var visible by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<KeyCheck?>(null) }
    val scope = rememberCoroutineScope()

    Column(
        Modifier
            .fillMaxSize()
            .background(DaleelColors.Ground)
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.settings_title), fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 4.dp))

        Section(Icons.Outlined.AutoAwesome, stringResource(R.string.settings_ai_title)) {
            Text(stringResource(R.string.settings_ai_body), style = MaterialTheme.typography.bodyMedium, color = DaleelColors.Muted)
            OutlinedTextField(
                value = key,
                onValueChange = { key = it.trim(); saved = false },
                label = { Text(stringResource(R.string.settings_key_label)) },
                singleLine = true,
                visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    IconButton(onClick = { visible = !visible }) {
                        Icon(if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, null)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onSaveKey(key); saved = true },
                    enabled = key != geminiKey || !saved,
                    colors = ButtonDefaults.buttonColors(containerColor = DaleelColors.Green),
                ) { Text(stringResource(R.string.settings_save)) }
                if (geminiKey.isNotEmpty()) {
                    TextButton(onClick = { key = ""; onSaveKey(""); saved = true }) { Text(stringResource(R.string.settings_remove)) }
                }
                if (saved) Text(stringResource(R.string.settings_saved), color = DaleelColors.Green, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = {
                    testing = true
                    testResult = null
                    scope.launch {
                        testResult = onTestKey(key)
                        testing = false
                    }
                },
                enabled = key.isNotBlank() && !testing,
            ) {
                if (testing) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp) else Text(stringResource(R.string.settings_test))
            }
            testResult?.let { r ->
                val (text, good) = when (r) {
                    is KeyCheck.Ok -> stringResource(R.string.settings_test_ok, r.model) to true
                    is KeyCheck.Invalid -> stringResource(R.string.settings_test_fail, r.detail) to false
                    is KeyCheck.Failed -> stringResource(R.string.settings_test_fail, r.detail) to false
                    KeyCheck.Offline -> stringResource(R.string.ai_error_offline) to false
                }
                Text(text, color = if (good) DaleelColors.Green else Color(0xFFB2392D), fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            TextButton(onClick = {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey")))
            }) { Text(stringResource(R.string.settings_get_key)) }
            Text(stringResource(R.string.settings_key_steps), style = MaterialTheme.typography.bodySmall, color = DaleelColors.Muted)
        }

        Section(Icons.Outlined.Language, stringResource(R.string.settings_language)) {
            Text(stringResource(R.string.settings_language_body), style = MaterialTheme.typography.bodyMedium, color = DaleelColors.Muted)
        }

        Text(
            stringResource(R.string.settings_version, BuildConfig.VERSION_NAME) + "\n" + stringResource(R.string.data_source),
            style = MaterialTheme.typography.bodySmall,
            color = DaleelColors.Muted,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

@Composable
private fun Section(icon: ImageVector, title: String, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, null, tint = DaleelColors.Green)
            Text(title, style = MaterialTheme.typography.titleMedium)
        }
        content()
    }
}
