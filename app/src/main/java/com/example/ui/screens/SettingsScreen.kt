package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AiProviderConfig
import com.example.data.model.AiProviderMode
import com.example.data.model.ThemeMode
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.viewmodel.ApiTestState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    aiConfig: AiProviderConfig,
    apiTestState: ApiTestState,
    onSelectTheme: (ThemeMode) -> Unit,
    onSaveAiConfig: (AiProviderConfig) -> Unit,
    onResetAiConfig: () -> Unit,
    onTestAiConfig: (AiProviderConfig) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val financeColors = LocalFinanceColors.current
    var selectedMode by remember(aiConfig.mode) { mutableStateOf(aiConfig.mode) }
    var apiKey by remember(aiConfig.customApiKey) { mutableStateOf(aiConfig.customApiKey) }
    var baseUrl by remember(aiConfig.customBaseUrl) { mutableStateOf(aiConfig.customBaseUrl) }
    var modelName by remember(aiConfig.customModelName) { mutableStateOf(aiConfig.customModelName) }
    var showApiKey by remember { mutableStateOf(false) }

    val draftConfig = AiProviderConfig(
        mode = selectedMode,
        customApiKey = apiKey.trim(),
        customBaseUrl = baseUrl.trim(),
        customModelName = modelName.trim()
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Geri"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // AI Provider Configuration Card (Built-in vs Custom Gemini vs Custom OpenAI-compatible)
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Key,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Yapay Zekâ API Sağlayıcısı",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Text(
                                text = "Varsayılan olarak yerleşik Gemini AI (Firebase AI Logic) ek anahtar gerekmeden çalışır. Dilerseniz aşağıdan kendi Gemini veya OpenAI uyumlu farklı bir API anahtarınızı tanımlayabilirsiniz. Anahtarınız yalnızca cihazınızda saklanır.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            AiProviderMode.entries.forEach { mode ->
                                val isSelected = selectedMode == mode
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.background
                                    },
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedMode = mode
                                            if (mode == AiProviderMode.CUSTOM_GEMINI && (modelName.isBlank() || modelName.startsWith("gpt"))) {
                                                modelName = "gemini-2.5-flash"
                                            } else if (mode == AiProviderMode.CUSTOM_OPENAI_COMPATIBLE && (modelName.isBlank() || modelName.startsWith("gemini"))) {
                                                modelName = "gpt-4o-mini"
                                            }
                                        }
                                        .testTag("provider_mode_${mode.name}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        RadioButton(
                                            selected = isSelected,
                                            onClick = null
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(mode.label, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                text = mode.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            if (selectedMode != AiProviderMode.BUILTIN_FIREBASE) {
                                OutlinedTextField(
                                    value = apiKey,
                                    onValueChange = { apiKey = it },
                                    label = { Text("API Anahtarı (API Key)") },
                                    placeholder = {
                                        Text(
                                            if (selectedMode == AiProviderMode.CUSTOM_GEMINI) "AIza..."
                                            else "sk-..."
                                        )
                                    },
                                    singleLine = true,
                                    visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        IconButton(onClick = { showApiKey = !showApiKey }) {
                                            Icon(
                                                imageVector = if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = "Anahtarı göster/gizle"
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("custom_api_key_input")
                                )

                                if (selectedMode == AiProviderMode.CUSTOM_OPENAI_COMPATIBLE) {
                                    OutlinedTextField(
                                        value = baseUrl,
                                        onValueChange = { baseUrl = it },
                                        label = { Text("API Base URL") },
                                        placeholder = { Text("https://api.openai.com/v1") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("custom_base_url_input")
                                    )
                                }

                                OutlinedTextField(
                                    value = modelName,
                                    onValueChange = { modelName = it },
                                    label = { Text("Model Adı") },
                                    placeholder = {
                                        Text(
                                            if (selectedMode == AiProviderMode.CUSTOM_GEMINI) "gemini-2.5-flash"
                                            else "gpt-4o-mini / llama-3.3-70b"
                                        )
                                    },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("custom_model_input")
                                )
                            }

                            // Test result feedback banner
                            if (apiTestState.resultMessage != null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (apiTestState.isSuccess) {
                                        financeColors.positive.copy(alpha = 0.14f)
                                    } else {
                                        MaterialTheme.colorScheme.errorContainer
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (apiTestState.isSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                            contentDescription = null,
                                            tint = if (apiTestState.isSuccess) financeColors.positive else MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = apiTestState.resultMessage,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (apiTestState.isSuccess) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onTestAiConfig(draftConfig) },
                                    enabled = !apiTestState.isTesting,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("test_api_button")
                                ) {
                                    if (apiTestState.isTesting) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Test Et")
                                    }
                                }
                                Button(
                                    onClick = { onSaveAiConfig(draftConfig) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("save_api_config_button")
                                ) {
                                    Text("Kaydet")
                                }
                            }

                            if (aiConfig.mode != AiProviderMode.BUILTIN_FIREBASE) {
                                OutlinedButton(
                                    onClick = {
                                        selectedMode = AiProviderMode.BUILTIN_FIREBASE
                                        apiKey = ""
                                        onResetAiConfig()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Yerleşik Gemini Varsayılanına Dön")
                                }
                            }
                        }
                    }
                }

                // Theme Selection Card
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Görünüm ve Tema", style = MaterialTheme.typography.titleMedium)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    ThemeMode.SYSTEM to "Sistem",
                                    ThemeMode.LIGHT to "Açık Tema",
                                    ThemeMode.DARK to "Koyu Tema"
                                ).forEach { (mode, label) ->
                                    FilterChip(
                                        selected = themeMode == mode,
                                        onClick = { onSelectTheme(mode) },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag("theme_mode_${mode.name}")
                                    )
                                }
                            }
                        }
                    }
                }

                // Device-Local Storage & Privacy Card
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text("Cihaz İçi Özel Saklama", style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                text = "Giriş veya hesap gerekmeden kişisel kullanım için yapılandırılmıştır. Tüm maaş, bütçe, harcama, varlık ve hedef bütçe verileriniz yalnızca bu cihazda güvenle saklanır.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}
