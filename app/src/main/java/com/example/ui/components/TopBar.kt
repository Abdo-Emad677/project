package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.i18n.AppLanguage
import com.example.i18n.TriageStrings
import com.example.model.Priority
import com.example.model.QueueCase
import com.example.ui.theme.BrandCoralDark
import com.example.ui.theme.BrandMint
import com.example.ui.theme.BrandTeal
import com.example.ui.theme.KpiCoral

@Composable
fun DashboardTopBar(
    language: AppLanguage,
    isDark: Boolean,
    criticalCount: Int,
    queueCases: List<QueueCase>,
    isWideLayout: Boolean,
    onBack: () -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleDark: () -> Unit,
    onStartNewStudy: () -> Unit,
    onProfileClick: () -> Unit,
    onSelectCase: (String) -> Unit,
    onOpenChat: () -> Unit
) {
    val t = { key: String -> TriageStrings.t(language, key) }
    var showNotifications by remember { mutableStateOf(false) }
    var showDoctorMenu by remember { mutableStateOf(false) }

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Start: Back + Brand lockup
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dashboard_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = t("Back")
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(BrandTeal),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MonitorHeart,
                            contentDescription = null,
                            tint = BrandMint,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurface)) { append("Triage") }
                            withStyle(SpanStyle(color = BrandCoralDark)) { append("Ray") }
                        },
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1
                    )

                    if (isWideLayout) {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .size(width = 1.dp, height = 22.dp)
                                .background(MaterialTheme.colorScheme.outline)
                        )
                        Text(
                            text = t("Pre-screening dashboard"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // End: Language, Notifications, Critical counter, Doctor menu, Theme
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onOpenChat,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("topbar_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = t("AI Assistant"),
                            tint = BrandTeal
                        )
                    }

                    TextButton(
                        onClick = onToggleLanguage,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dashboard_language_button")
                    ) {
                        Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (language == AppLanguage.AR) "EN" else "عربي",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { showNotifications = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("notifications_button")
                        ) {
                            Box {
                                Icon(Icons.Rounded.Notifications, contentDescription = t("Notifications"))
                                if (criticalCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(BrandCoralDark)
                                    )
                                }
                            }
                        }

                        DropdownMenu(
                            expanded = showNotifications,
                            onDismissRequest = { showNotifications = false }
                        ) {
                            Text(
                                text = t("Notifications"),
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                            HorizontalDivider()
                            val urgentCases = queueCases.filter { it.priority == Priority.High && it.decision == null }
                            if (urgentCases.isEmpty()) {
                                Text(
                                    text = t("No critical cases waiting"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(14.dp)
                                )
                            } else {
                                urgentCases.forEach { item ->
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = KpiCoral)
                                        },
                                        text = {
                                            Text("${item.patientCode} · ${item.finding} · ${item.score}%")
                                        },
                                        onClick = {
                                            onSelectCase(item.studyId)
                                            showNotifications = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (isWideLayout) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .border(1.5.dp, MaterialTheme.colorScheme.onSurfaceVariant, RoundedCornerShape(2.dp))
                            )
                            Text(
                                text = "$criticalCount ${t("critical")}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Box {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showDoctorMenu = true }
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                                .testTag("doctor_menu_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFD7EEEB)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "DA",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrandTeal
                                )
                            }
                            if (isWideLayout) {
                                Text(t("Dr. Ahmed"), style = MaterialTheme.typography.labelLarge)
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }

                        DropdownMenu(
                            expanded = showDoctorMenu,
                            onDismissRequest = { showDoctorMenu = false }
                        ) {
                            Text(
                                text = t("Dr. Ahmed"),
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text(t("Start a new study")) },
                                onClick = {
                                    showDoctorMenu = false
                                    onStartNewStudy()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(t("Profile")) },
                                onClick = {
                                    showDoctorMenu = false
                                    onProfileClick()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (isDark) t("Light mode") else t("Dark mode")) },
                                onClick = {
                                    showDoctorMenu = false
                                    onToggleDark()
                                }
                            )
                        }
                    }

                    IconButton(
                        onClick = onToggleDark,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("theme_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = t("Toggle theme")
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        }
    }
}
