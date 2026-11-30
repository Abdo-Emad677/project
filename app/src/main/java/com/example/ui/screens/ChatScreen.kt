package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.AppLanguage
import com.example.i18n.TriageStrings
import com.example.model.ChatMessage
import com.example.model.ChatRole
import com.example.ui.components.GroundingSection
import com.example.ui.theme.AiBorderDark
import com.example.ui.theme.AiBorderLight
import com.example.ui.theme.AiSurfaceDark
import com.example.ui.theme.AiSurfaceLight
import com.example.ui.theme.BrandCoralDark
import com.example.ui.theme.BrandMint
import com.example.ui.theme.BrandTeal
import com.example.ui.theme.RejectBgDark
import com.example.ui.theme.RejectBgLight
import com.example.ui.theme.RejectRed
import com.example.ui.viewmodel.TriageUiState

@Composable
fun ChatScreen(
    uiState: TriageUiState,
    onBack: () -> Unit,
    onToggleLanguage: () -> Unit,
    onSelectRole: (ChatRole) -> Unit,
    onInputChange: (String) -> Unit,
    onToggleAttachContext: (Boolean) -> Unit,
    onSend: (String?) -> Unit,
    onClearChat: () -> Unit,
    onRetry: () -> Unit
) {
    val language = uiState.language
    val t = { key: String -> TriageStrings.t(language, key) }
    val listState = rememberLazyListState()

    LaunchedEffect(uiState.chatMessages.size, uiState.chatMessages.lastOrNull()?.text?.length) {
        if (uiState.chatMessages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.chatMessages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        // Top Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("chat_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = t("Back"))
                        }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(BrandTeal),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = BrandMint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = t("Clinical Radiology Assistant"),
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append(uiState.chatRole.modelName)
                                    if (uiState.chatRole.useSearchGrounding) {
                                        append(" · ")
                                        append(t("Search Grounding"))
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandTeal,
                                maxLines = 1
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = onToggleLanguage,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("chat_language_button")
                        ) {
                            Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (language == AppLanguage.AR) "EN" else "عربي")
                        }
                        if (uiState.chatMessages.isNotEmpty()) {
                            IconButton(
                                onClick = onClearChat,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("chat_clear_button")
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = t("New chat"))
                            }
                        }
                    }
                }

                // Role & Gemini Model Selector Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChatRole.entries.forEach { role ->
                        val selected = role == uiState.chatRole
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectRole(role) },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (role.useSearchGrounding) Icons.Rounded.Search else Icons.Rounded.Psychology,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = "${role.displayTitle(language)} (${role.modelName})",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrandTeal.copy(alpha = 0.14f),
                                selectedLabelColor = if (uiState.isDark) BrandMint else BrandTeal,
                                selectedLeadingIconColor = if (uiState.isDark) BrandMint else BrandTeal
                            ),
                            modifier = Modifier.testTag("chat_role_${role.name.lowercase()}")
                        )
                    }
                }

                Text(
                    text = uiState.chatRole.displaySubtitle(language),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                )

                // Active study context toggle
                uiState.currentStudy?.let { study ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = t("Attach active study context"),
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(
                                text = "${study.patientCode} · ${uiState.aiResult?.finding ?: study.finding}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Switch(
                            checked = uiState.attachStudyContext,
                            onCheckedChange = onToggleAttachContext,
                            modifier = Modifier.testTag("attach_study_context_switch")
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            }
        }

        // Message Thread
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (uiState.chatMessages.isEmpty()) {
                EmptyChatState(
                    language = language,
                    isDark = uiState.isDark,
                    onPickPrompt = { prompt -> onSend(prompt) }
                )
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .widthIn(max = 880.dp)
                        .fillMaxSize()
                        .testTag("chat_message_list")
                ) {
                    items(uiState.chatMessages, key = { it.id }) { msg ->
                        ChatBubble(
                            message = msg,
                            language = language,
                            isDark = uiState.isDark
                        )
                    }
                }
            }
        }

        // Error Banner
        if (uiState.chatError.isNotBlank()) {
            Surface(
                color = if (uiState.isDark) RejectBgDark else RejectBgLight,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = RejectRed, modifier = Modifier.size(16.dp))
                    Text(
                        text = uiState.chatError,
                        style = MaterialTheme.typography.bodySmall,
                        color = RejectRed,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onRetry) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(t("Retry"))
                    }
                }
            }
        }

        // Message Composer
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = uiState.chatInput,
                    onValueChange = onInputChange,
                    placeholder = {
                        Text(
                            text = t("Ask about chest X-ray findings, guidelines, or triage…"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input_field")
                )

                val canSend = uiState.chatInput.isNotBlank() && !uiState.chatStreaming
                Surface(
                    shape = CircleShape,
                    color = if (canSend) BrandTeal else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(48.dp)
                ) {
                    IconButton(
                        onClick = { onSend(null) },
                        enabled = canSend,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("chat_send_button")
                    ) {
                        if (uiState.chatStreaming) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = BrandMint,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = t("Send"),
                                tint = if (canSend) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyChatState(
    language: AppLanguage,
    isDark: Boolean,
    onPickPrompt: (String) -> Unit
) {
    val t = { key: String -> TriageStrings.t(language, key) }
    val prompts = listOf(
        t("Latest clinical guidelines for pneumonia triage?"),
        t("Walk me through differential diagnosis for this X-ray"),
        t("Draft a 3-line shift handoff summary"),
        t("What follow-up imaging is recommended?")
    )

    Column(
        modifier = Modifier
            .widthIn(max = 600.dp)
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (isDark) AiSurfaceDark else AiSurfaceLight),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = BrandCoralDark,
                modifier = Modifier.size(28.dp)
            )
        }
        Text(
            text = t("Start a clinical conversation"),
            style = MaterialTheme.typography.titleLarge
        )
        Text(
            text = t("Choose a Gemini specialist role above and ask about chest radiograph findings, differential reasoning, or live medical guidelines via Google Search."),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        prompts.forEach { prompt ->
            OutlinedButton(
                onClick = { onPickPrompt(prompt) },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = prompt,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessage,
    language: AppLanguage,
    isDark: Boolean
) {
    val t = { key: String -> TriageStrings.t(language, key) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        if (message.isUser) {
            Surface(
                shape = RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp),
                color = BrandTeal,
                modifier = Modifier.widthIn(max = 520.dp)
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        } else {
            Surface(
                shape = RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp),
                color = if (isDark) AiSurfaceDark else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (isDark) AiBorderDark else AiBorderLight),
                modifier = Modifier.widthIn(max = 640.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (message.role.useSearchGrounding) Icons.Rounded.Search else Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = BrandTeal,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${message.role.displayTitle(language)} · ${message.modelUsed}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = BrandTeal
                        )
                    }

                    if (message.text.isBlank() && message.isStreaming) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                            Text(
                                text = t("Thinking…"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    message.grounding?.let { grounding ->
                        GroundingSection(
                            grounding = grounding,
                            language = language,
                            isDark = isDark
                        )
                    }
                }
            }
        }
    }
}
