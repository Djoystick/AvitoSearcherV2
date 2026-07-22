package com.example.avitosearcherv2.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.avitosearcherv2.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateScreen(
    onBack: () -> Unit,
    onSave: (title: String, url: String) -> Unit,
    onOpenBrowser: () -> Unit,
    initialUrl: String = ""
) {
    var title by remember { mutableStateOf("") }
    var url by remember { mutableStateOf(initialUrl) }
    var isError by remember { mutableStateOf(false) }
    val urlCaptured = url.isNotBlank() && url.startsWith("http")

    // Update url if initialUrl changes (from browser)
    LaunchedEffect(initialUrl) {
        if (initialUrl.isNotBlank()) url = initialUrl
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Новый поиск", fontWeight = FontWeight.Bold, color = TextPrimary) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceDark)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (title.isBlank()) {
                        isError = true
                    } else {
                        val finalUrl = url.ifBlank { "https://www.avito.ru/rossiya" }
                        onSave(title, finalUrl)
                    }
                },
                containerColor = if (title.isNotBlank()) AvitoOrange else SurfaceVariantDark,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Check, contentDescription = "Сохранить")
            }
        },
        containerColor = BackgroundDark
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Title field
            OutlinedTextField(
                value = title,
                onValueChange = { title = it; isError = false },
                label = { Text("Название поиска") },
                isError = isError,
                supportingText = {
                    if (isError) Text("Введите название", color = StatusError)
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AvitoOrange,
                    focusedLabelColor = AvitoOrange,
                    cursorColor = AvitoOrange,
                    unfocusedBorderColor = TextMuted
                ),
                leadingIcon = { Icon(Icons.Default.Label, null, tint = AvitoOrange) }
            )

            // Browser button
            Button(
                onClick = onOpenBrowser,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SurfaceVariantDark),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Language, null, tint = AvitoOrange)
                Spacer(modifier = Modifier.width(10.dp))
                Text("Открыть Avito в браузере", color = TextPrimary, fontWeight = FontWeight.SemiBold)
            }

            // URL status card
            AnimatedVisibility(visible = urlCaptured, enter = fadeIn()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BadgeNew, RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.CheckCircle, null, tint = StatusActive, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Ссылка захвачена!", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BadgeNewText)
                        Text(
                            text = url.take(55) + if (url.length > 55) "…" else "",
                            fontSize = 11.sp,
                            color = BadgeNewText.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            // Manual URL field
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                label = { Text("URL (или вставьте вручную)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AvitoOrange,
                    focusedLabelColor = AvitoOrange,
                    cursorColor = AvitoOrange,
                    unfocusedBorderColor = TextMuted
                ),
                leadingIcon = { Icon(Icons.Default.Link, null, tint = if (urlCaptured) StatusActive else TextMuted) },
                trailingIcon = {
                    if (url.isNotBlank()) {
                        IconButton(onClick = { url = "" }) {
                            Icon(Icons.Default.Clear, null, tint = TextMuted)
                        }
                    }
                }
            )

            // Help text
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SurfaceVariantDark, RoundedCornerShape(10.dp))
                    .padding(12.dp)
            ) {
                Column {
                    Text("💡 Как это работает", fontWeight = FontWeight.SemiBold, color = TextSecondary, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "1. Нажмите «Открыть Avito в браузере»\n" +
                        "2. Выберите категорию и настройте фильтры\n" +
                        "3. Нажмите «Сохранить ссылку и вернуться»\n" +
                        "4. Нажмите ✓ для сохранения поиска",
                        fontSize = 12.sp,
                        color = TextMuted,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}
