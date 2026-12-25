package com.nimavaziri.noto.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nimavaziri.noto.BuildConfig
import com.nimavaziri.noto.R
import com.nimavaziri.noto.data.preferences.EnergyLevel
import com.nimavaziri.noto.data.preferences.ThemePreference
import com.nimavaziri.noto.online.ExternalLinkLauncher
import com.nimavaziri.noto.online.ExternalLinkResult
import com.nimavaziri.noto.online.OnlineGateway
import kotlinx.coroutines.launch

enum class MoreDestination {
    PRO_UPGRADE,
    FOCUS_ROOM,
    ACTIVITY_STATS,
    AI_HUB,
    PODCAST,
    PROJECTS,
    INTERESTS,
    FINANCE,
    ONLINE_TOOLS,
    BACKUP_RESTORE,
    SETTINGS,
    ABOUT
}

private data class AiHubEntry(
    val id: String,
    val icon: ImageVector,
    @StringRes val nameRes: Int,
    @StringRes val descRes: Int,
    @StringRes val hostRes: Int,
    @StringRes val urlRes: Int
)

private val AI_HUB_ENTRIES = listOf(
    AiHubEntry(
        id = "chatgpt",
        icon = Icons.Rounded.ChatBubbleOutline,
        nameRes = R.string.ai_hub_chatgpt_name,
        descRes = R.string.ai_hub_open_official_desc,
        hostRes = R.string.ai_hub_chatgpt_host,
        urlRes = R.string.chatgpt_official_url
    ),
    AiHubEntry(
        id = "gemini",
        icon = Icons.Rounded.AutoAwesome,
        nameRes = R.string.ai_hub_gemini_name,
        descRes = R.string.ai_hub_open_official_desc,
        hostRes = R.string.ai_hub_gemini_host,
        urlRes = R.string.ai_hub_gemini_url
    ),
    AiHubEntry(
        id = "claude",
        icon = Icons.Rounded.Psychology,
        nameRes = R.string.ai_hub_claude_name,
        descRes = R.string.ai_hub_open_official_desc,
        hostRes = R.string.ai_hub_claude_host,
        urlRes = R.string.ai_hub_claude_url
    ),
    AiHubEntry(
        id = "perplexity",
        icon = Icons.Rounded.TravelExplore,
        nameRes = R.string.ai_hub_perplexity_name,
        descRes = R.string.ai_hub_open_official_desc,
        hostRes = R.string.ai_hub_perplexity_host,
        urlRes = R.string.ai_hub_perplexity_url
    )
)

@StringRes
private fun ExternalLinkResult.toErrorStringResOrNull(): Int? = when (this) {
    ExternalLinkResult.LAUNCHED -> null
    ExternalLinkResult.INVALID_URL -> R.string.external_link_error_invalid
    ExternalLinkResult.NO_BROWSER_FOUND -> R.string.external_link_error_no_browser
    ExternalLinkResult.LAUNCH_FAILED -> R.string.external_link_error_failed
}

private data class MoreMenuEntry(
    val destination: MoreDestination,
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val accent: Boolean = false,
    val isProOnly: Boolean = false
)

@Composable
fun MoreContainerScreen(
    destination: MoreDestination?,
    onSelectDestination: (MoreDestination?) -> Unit,
    viewModel: NotoViewModel,
    onlineGateway: OnlineGateway,
    todayIso: String,
    onEditProfile: () -> Unit
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val interests by viewModel.interests.collectAsStateWithLifecycle()
    val transactions by viewModel.financeTransactions.collectAsStateWithLifecycle()
    val isPersian = prefs.languageTag.startsWith("fa")

    if (destination != null) {
        BackHandler { onSelectDestination(null) }
    }

    when (destination) {
        null -> MoreRootList(
            viewModel = viewModel,
            onSelect = { dest ->
                // بررسی قفل بودن برای کاربران عادی
                val isProDest = dest in listOf(MoreDestination.FOCUS_ROOM, MoreDestination.ACTIVITY_STATS)
                if (isProDest && !prefs.isProUser) {
                    onSelectDestination(MoreDestination.PRO_UPGRADE)
                } else {
                    onSelectDestination(dest)
                }
            },
            onEditProfile = onEditProfile
        )
        MoreDestination.PRO_UPGRADE -> PremiumProScreen(
            viewModel = viewModel,
            isPersian = isPersian,
            onBack = { onSelectDestination(null) }
        )
        MoreDestination.FOCUS_ROOM -> FocusRoomScreen(
            viewModel = viewModel,
            isPersian = isPersian,
            onBack = { onSelectDestination(null) }
        )
        MoreDestination.ACTIVITY_STATS -> ActivityStatsScreen(
            isPersian = isPersian,
            onBack = { onSelectDestination(null) }
        )
        MoreDestination.AI_HUB -> AiHubScreen(
            onBack = { onSelectDestination(null) }
        )
        MoreDestination.PODCAST -> PodcastScreen(
            viewModel = viewModel,
            onlineGateway = onlineGateway,
            onBack = { onSelectDestination(null) }
        )
        MoreDestination.PROJECTS -> PreviewProjectsScreen(
            isPersian = isPersian,
            projects = projects,
            tasks = tasks,
            notes = notes,
            onBack = { onSelectDestination(null) },
            onSaveProject = { id, name, color, description ->
                viewModel.saveProject(id, name, color, description)
            },
            onDeleteProject = viewModel::deleteProject
        )
        MoreDestination.INTERESTS -> Column(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
                SubScreenHeader(stringResource(R.string.more_interests_title)) {
                    onSelectDestination(null)
                }
            }
            Box(modifier = Modifier.weight(1f)) {
                InterestsHubScreen(
                    todayIso = todayIso,
                    isPersian = isPersian,
                    interests = interests,
                    transactions = transactions,
                    onAddInterest = viewModel::addInterest,
                    onCycleStatus = viewModel::cycleInterestStatus,
                    onUpdateRating = viewModel::updateInterestRating,
                    onDeleteInterest = viewModel::deleteInterest,
                    onAddTransaction = viewModel::addFinanceTransaction,
                    onDeleteTransaction = viewModel::deleteFinanceTransaction,
                    initialSection = InterestSection.MOVIES,
                    includeFinance = false
                )
            }
        }
        MoreDestination.FINANCE -> Column(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
                SubScreenHeader(stringResource(R.string.more_finance_title)) {
                    onSelectDestination(null)
                }
            }
            Box(modifier = Modifier.weight(1f)) {
                InterestsHubScreen(
                    todayIso = todayIso,
                    isPersian = isPersian,
                    interests = interests,
                    transactions = transactions,
                    onAddInterest = viewModel::addInterest,
                    onCycleStatus = viewModel::cycleInterestStatus,
                    onUpdateRating = viewModel::updateInterestRating,
                    onDeleteInterest = viewModel::deleteInterest,
                    onAddTransaction = viewModel::addFinanceTransaction,
                    onDeleteTransaction = viewModel::deleteFinanceTransaction,
                    initialSection = InterestSection.FINANCE,
                    showSectionSelector = false
                )
            }
        }
        MoreDestination.ONLINE_TOOLS -> OnlineToolsScreen(
            onlineGateway = onlineGateway,
            onBack = { onSelectDestination(null) }
        )
        MoreDestination.BACKUP_RESTORE -> BackupRestoreScreen(
            viewModel = viewModel,
            onBack = { onSelectDestination(null) }
        )
        MoreDestination.SETTINGS -> SettingsScreen(
            viewModel = viewModel,
            onBack = { onSelectDestination(null) }
        )
        MoreDestination.ABOUT -> AboutScreen(
            onBack = { onSelectDestination(null) }
        )
    }
}

@Composable
private fun MoreRootList(
    viewModel: NotoViewModel,
    onSelect: (MoreDestination) -> Unit,
    onEditProfile: () -> Unit
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val interests by viewModel.interests.collectAsStateWithLifecycle()
    val transactions by viewModel.financeTransactions.collectAsStateWithLifecycle()
    val isPersian = prefs.languageTag.startsWith("fa")

    val items = listOf(
        MoreMenuEntry(
            MoreDestination.PRO_UPGRADE,
            Icons.Rounded.Star,
            if (isPersian) "ارتقا به نوتو پرو (NOTO Pro)" else "Upgrade to NOTO Pro",
            if (isPersian) "برنامه‌ریز هوشمند، اتاق تمرکز و آمار پیشرفته" else "Smart energy planner, focus room & charts",
            accent = true
        ),
        MoreMenuEntry(
            MoreDestination.FOCUS_ROOM,
            Icons.Rounded.HourglassBottom,
            if (isPersian) "اتاق تمرکز (پومودورو)" else "Focus Room (Pomodoro)",
            if (isPersian) "تایمر تمرکز عمیق، استراحت و ثبت دستاوردها" else "Deep focus timer, breaks & achievement logging",
            accent = true,
            isProOnly = true
        ),
        MoreMenuEntry(
            MoreDestination.ACTIVITY_STATS,
            Icons.Rounded.QueryStats,
            stringResource(R.string.more_stats_title),
            stringResource(R.string.more_stats_sub),
            accent = true,
            isProOnly = true
        ),
        MoreMenuEntry(
            MoreDestination.AI_HUB,
            Icons.Rounded.AutoAwesome,
            stringResource(R.string.more_ai_hub_title),
            stringResource(R.string.more_ai_hub_sub)
        ),
        MoreMenuEntry(
            MoreDestination.PODCAST,
            Icons.Rounded.Headphones,
            stringResource(R.string.more_podcast_title),
            stringResource(R.string.more_podcast_sub),
            accent = true
        ),
        MoreMenuEntry(
            MoreDestination.PROJECTS,
            Icons.Rounded.CreateNewFolder,
            stringResource(R.string.projects_title),
            stringResource(
                R.string.more_projects_sub_format,
                notoDigits(projects.size, isPersian)
            )
        ),
        MoreMenuEntry(
            MoreDestination.INTERESTS,
            Icons.Rounded.Bookmark,
            stringResource(R.string.more_interests_title),
            stringResource(
                R.string.more_interests_sub_format,
                notoDigits(interests.size, isPersian)
            )
        ),
        MoreMenuEntry(
            MoreDestination.FINANCE,
            Icons.Rounded.AccountBalanceWallet,
            stringResource(R.string.more_finance_title),
            stringResource(
                R.string.more_finance_sub_format,
                notoDigits(transactions.size, isPersian)
            ),
            accent = true
        ),
        MoreMenuEntry(
            MoreDestination.ONLINE_TOOLS,
            Icons.Rounded.OpenInBrowser,
            stringResource(R.string.more_online_title),
            stringResource(R.string.more_online_sub)
        ),
        MoreMenuEntry(
            MoreDestination.BACKUP_RESTORE,
            Icons.Rounded.Backup,
            stringResource(R.string.more_backup_title),
            stringResource(R.string.more_backup_sub)
        ),
        MoreMenuEntry(
            MoreDestination.SETTINGS,
            Icons.Rounded.Settings,
            stringResource(R.string.more_settings_title),
            stringResource(R.string.more_settings_sub)
        ),
        MoreMenuEntry(
            MoreDestination.ABOUT,
            Icons.Rounded.Info,
            stringResource(R.string.more_about_title),
            stringResource(R.string.more_about_sub)
        )
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                stringResource(R.string.nav_more),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold
            )
        }

        // Profile Card
        item {
            NotoPreviewCard(cornerRadius = 24, onClick = onEditProfile) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    FantasyVectorAvatar(
                        avatarId = prefs.userAvatarId,
                        auraId = prefs.userAuraId,
                        size = 62.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            prefs.userFullName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            prefs.userBioMotto.ifBlank {
                                listOf(prefs.userRoleTitle, prefs.userCity)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" · ")
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            stringResource(R.string.more_profile_edit),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Pro Promo Banner (نمایش در صورت کاربر عادی بودن)
        if (!prefs.isProUser) {
            item {
                OutlinedCard(
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(MoreDestination.PRO_UPGRADE) }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                        MaterialTheme.colorScheme.surface
                                    )
                                )
                            )
                            .padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                modifier = Modifier.size(46.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Star, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(24.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isPersian) "ارتقا به NOTO Pro" else "Upgrade to NOTO Pro",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isPersian) "برنامه‌ریز انرژی، پومودورو و آمار پیشرفته" else "Energy planner, focus room & full charts",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // Menu Items Card
        item {
            NotoPreviewCard(cornerRadius = 24) {
                Column {
                    items.forEachIndexed { index, entry ->
                        MoreMenuItem(
                            entry = entry,
                            isProUser = prefs.isProUser,
                            onClick = { onSelect(entry.destination) }
                        )
                        if (index < items.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 74.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        }
                    }
                }
            }
        }

        // Theme Preference Card
        item {
            NotoPreviewCard(cornerRadius = 24) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        stringResource(R.string.appearance_warm_paper),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            Triple(ThemePreference.LIGHT, R.string.theme_light, Icons.Rounded.LightMode),
                            Triple(ThemePreference.DARK, R.string.theme_dark, Icons.Rounded.DarkMode),
                            Triple(ThemePreference.SYSTEM, R.string.theme_system, Icons.Rounded.PhoneAndroid)
                        ).forEach { (theme, labelRes, icon) ->
                            val selected = prefs.theme == theme
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .clickable { viewModel.setTheme(theme) },
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                contentColor = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                                )
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(icon, null, Modifier.size(17.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        stringResource(labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(88.dp)) }
    }
}

@Composable
private fun MoreMenuItem(
    entry: MoreMenuEntry,
    isProUser: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 68.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            modifier = Modifier.size(44.dp),
            shape = RoundedCornerShape(16.dp),
            color = if (entry.accent) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.primaryContainer
            },
            contentColor = if (entry.accent) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onPrimaryContainer
            }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(entry.icon, contentDescription = null, modifier = Modifier.size(21.dp))
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    entry.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                    fontWeight = FontWeight.Bold
                )
                if (entry.isProOnly && !isProUser) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "PRO",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Text(
                entry.subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 19.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            if (entry.isProOnly && !isProUser) Icons.Rounded.Lock else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = if (entry.isProOnly && !isProUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = if (entry.isProOnly && !isProUser) Modifier.size(18.dp) else Modifier.size(24.dp)
        )
    }
}

@Composable
private fun SubScreenHeader(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.action_close)
            )
        }
        Text(
            title,
            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 21.sp),
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun LinkErrorCard(
    @StringRes messageRes: Int,
    onDismiss: () -> Unit
) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
            Text(
                text = stringResource(messageRes),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Text(stringResource(R.string.action_close))
            }
        }
    }
}

@Composable
private fun AiHubScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var linkError by rememberSaveable { mutableStateOf<ExternalLinkResult?>(null) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SubScreenHeader(stringResource(R.string.more_ai_hub_title), onBack) }
        item {
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Text(
                    text = stringResource(R.string.ai_hub_intro_notice),
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        linkError?.toErrorStringResOrNull()?.let { errRes ->
            item {
                LinkErrorCard(
                    messageRes = errRes,
                    onDismiss = { linkError = null }
                )
            }
        }
        items(AI_HUB_ENTRIES, key = { it.id }) { service ->
            val targetUrl = stringResource(service.urlRes)
            OutlinedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 68.dp)
                    .clickable {
                        val result = ExternalLinkLauncher.openInExternalBrowser(context, targetUrl)
                        linkError = result.takeIf { it != ExternalLinkResult.LAUNCHED }
                    },
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = service.icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = stringResource(service.nameRes),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Text(
                            text = stringResource(service.descRes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = stringResource(service.hostRes),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PodcastScreen(
    viewModel: NotoViewModel,
    onlineGateway: OnlineGateway,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val castboxUrl = stringResource(R.string.castbox_official_url)
    val episodes by viewModel.podcastEpisodes.collectAsStateWithLifecycle()
    val playingSource by onlineGateway.currentlyPlayingSource.collectAsStateWithLifecycle()
    var rssUrl by rememberSaveable { mutableStateOf("") }
    var linkError by rememberSaveable { mutableStateOf<ExternalLinkResult?>(null) }
    val totalBytes = episodes.sumOf { it.localBytes }
    val storageFormatted = "%.2f MB".format(totalBytes / (1024.0 * 1024.0))

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { SubScreenHeader(stringResource(R.string.more_podcast_title), onBack) }
        linkError?.toErrorStringResOrNull()?.let { errRes ->
            item {
                LinkErrorCard(
                    messageRes = errRes,
                    onDismiss = { linkError = null }
                )
            }
        }
        item {
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(44.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Headphones,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.podcast_castbox_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = castboxUrl,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    Button(
                        onClick = {
                            val result = ExternalLinkLauncher.openInExternalBrowser(context, castboxUrl)
                            linkError = result.takeIf { it != ExternalLinkResult.LAUNCHED }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.podcast_castbox_open_btn))
                    }
                    Text(
                        text = stringResource(R.string.podcast_castbox_external_note),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (!onlineGateway.isOnlineFlavor) {
            item {
                OutlinedCard(shape = RoundedCornerShape(16.dp)) {
                    Text(
                        text = stringResource(R.string.podcast_rss_offline_notice),
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            item {
                OutlinedCard(shape = RoundedCornerShape(16.dp)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = rssUrl,
                            onValueChange = { rssUrl = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.podcast_rss_label)) },
                            shape = RoundedCornerShape(14.dp)
                        )
                        Button(
                            onClick = { viewModel.fetchPodcastRss(rssUrl) },
                            enabled = rssUrl.isNotBlank(),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(stringResource(R.string.podcast_add_rss))
                        }
                        Text(
                            text = stringResource(R.string.podcast_data_note),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        item {
            Text(
                text = stringResource(R.string.podcast_storage_used, storageFormatted),
                style = MaterialTheme.typography.labelLarge
            )
        }
        items(episodes, key = { it.id }) { ep ->
            val targetSource = ep.localFilePath ?: ep.audioUrl
            val isPlaying = playingSource == targetSource
            OutlinedCard(shape = RoundedCornerShape(16.dp)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(ep.title, style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (onlineGateway.isOnlineFlavor && (ep.localFilePath != null || ep.audioUrl.isNotBlank())) {
                            Button(
                                onClick = {
                                    if (isPlaying) onlineGateway.stopAudio()
                                    else onlineGateway.playAudio(context, targetSource)
                                },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text(
                                    stringResource(
                                        when {
                                            isPlaying -> R.string.podcast_stop
                                            ep.localFilePath != null -> R.string.podcast_play_offline
                                            else -> R.string.podcast_stream
                                        }
                                    )
                                )
                            }
                        }
                        if (onlineGateway.isOnlineFlavor && ep.localFilePath == null) {
                            OutlinedButton(
                                onClick = { viewModel.downloadEpisode(ep) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text(stringResource(R.string.podcast_download))
                            }
                        }
                        if (ep.localFilePath != null) {
                            OutlinedButton(
                                onClick = { viewModel.deleteDownloadedEpisode(ep) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text(
                                    stringResource(R.string.podcast_delete_file),
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineToolsScreen(
    onlineGateway: OnlineGateway,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var customUrl by rememberSaveable { mutableStateOf("") }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { SubScreenHeader(stringResource(R.string.more_online_title), onBack) }
        if (!onlineGateway.isOnlineFlavor) {
            item {
                OutlinedCard(shape = RoundedCornerShape(16.dp)) {
                    Text(
                        text = stringResource(R.string.online_offline_flavor_notice),
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            item {
                OutlinedCard(shape = RoundedCornerShape(16.dp)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                onlineGateway.openExternalCustomTab(
                                    context,
                                    context.getString(R.string.chatgpt_official_url)
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(stringResource(R.string.online_open_chatgpt))
                        }
                        Text(
                            text = stringResource(R.string.online_honest_notice),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item {
                OutlinedCard(shape = RoundedCornerShape(16.dp)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = customUrl,
                            onValueChange = { customUrl = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.online_custom_url_label)) },
                            shape = RoundedCornerShape(14.dp)
                        )
                        OutlinedButton(
                            onClick = { onlineGateway.openExternalCustomTab(context, customUrl) },
                            enabled = customUrl.isNotBlank(),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(stringResource(R.string.online_open_url))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BackupRestoreScreen(
    viewModel: NotoViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preview by viewModel.backupPreview.collectAsStateWithLifecycle()
    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val jsonText = viewModel.buildJsonBackup()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(jsonText.toByteArray(Charsets.UTF_8))
                }
            }
        }
    }
    val exportMdLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val mdText = viewModel.buildMarkdownExport()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(mdText.toByteArray(Charsets.UTF_8))
                }
            }
        }
    }
    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (!raw.isNullOrBlank()) {
                viewModel.inspectBackupJson(raw)
            }
        }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SubScreenHeader(stringResource(R.string.more_backup_title), onBack) }
        item {
            OutlinedCard(shape = RoundedCornerShape(16.dp)) {
                Text(
                    text = stringResource(R.string.backup_safety_note),
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item {
            Button(
                onClick = { exportJsonLauncher.launch("noto_backup_v1.json") },
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(stringResource(R.string.backup_export_json))
            }
        }
        item {
            OutlinedButton(
                onClick = { importJsonLauncher.launch(arrayOf("application/json", "text/*")) },
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(stringResource(R.string.backup_import_json))
            }
        }
        item {
            OutlinedButton(
                onClick = { exportMdLauncher.launch("noto_export.md") },
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(stringResource(R.string.backup_export_md))
            }
        }
        preview?.let { p ->
            item {
                OutlinedCard(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            stringResource(R.string.backup_preview_title, p.schemaVersion),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            stringResource(
                                R.string.backup_preview_counts,
                                p.projectCount,
                                p.noteCount,
                                p.taskCount,
                                p.linkedTaskNotePairs
                            )
                        )
                        Button(
                            onClick = { viewModel.confirmRestoreBackup(replaceExisting = false) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(stringResource(R.string.backup_confirm_merge))
                        }
                        OutlinedButton(
                            onClick = { viewModel.confirmRestoreBackup(replaceExisting = true) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(
                                stringResource(R.string.backup_confirm_replace),
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        TextButton(onClick = viewModel::dismissBackupPreview) {
                            Text(stringResource(R.string.action_cancel))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsScreen(
    viewModel: NotoViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { SubScreenHeader(stringResource(R.string.more_settings_title), onBack) }

        // Test/Developer Pro Switch
        item {
            OutlinedCard(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (prefs.languageTag.startsWith("fa")) "وضعیت اشتراک NOTO Pro" else "NOTO Pro Status",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (prefs.isProUser) (if (prefs.languageTag.startsWith("fa")) "نسخه پرو فعال است ⭐" else "Pro Activated ⭐")
                            else (if (prefs.languageTag.startsWith("fa")) "نسخه رایگان (تستی)" else "Free Version"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.isProUser,
                        onCheckedChange = viewModel::setProUser
                    )
                }
            }
        }

        item {
            Text(stringResource(R.string.settings_language), style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = prefs.languageTag.startsWith("fa"),
                    onClick = { viewModel.setLanguage("fa") },
                    label = { Text(stringResource(R.string.lang_persian)) }
                )
                FilterChip(
                    selected = prefs.languageTag.startsWith("en"),
                    onClick = { viewModel.setLanguage("en") },
                    label = { Text(stringResource(R.string.lang_english)) }
                )
            }
        }
        item {
            Text(stringResource(R.string.settings_theme), style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = prefs.theme == ThemePreference.SYSTEM,
                    onClick = { viewModel.setTheme(ThemePreference.SYSTEM) },
                    label = { Text(stringResource(R.string.theme_system)) }
                )
                FilterChip(
                    selected = prefs.theme == ThemePreference.LIGHT,
                    onClick = { viewModel.setTheme(ThemePreference.LIGHT) },
                    label = { Text(stringResource(R.string.theme_light)) }
                )
                FilterChip(
                    selected = prefs.theme == ThemePreference.DARK,
                    onClick = { viewModel.setTheme(ThemePreference.DARK) },
                    label = { Text(stringResource(R.string.theme_dark)) }
                )
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.settings_pin_podcast),
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = prefs.showPodcastShortcutOnToday,
                    onCheckedChange = viewModel::setPinPodcast
                )
            }
        }
        // Energy & Smart Planning Settings Card
        item {
            OutlinedCard(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            stringResource(R.string.settings_energy_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            stringResource(R.string.settings_energy_sub),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    EnergyWindowRow(
                        title = stringResource(R.string.energy_morning),
                        currentLevel = prefs.morningEnergy,
                        onSelectLevel = viewModel::setMorningEnergy
                    )
                    EnergyWindowRow(
                        title = stringResource(R.string.energy_afternoon),
                        currentLevel = prefs.afternoonEnergy,
                        onSelectLevel = viewModel::setAfternoonEnergy
                    )
                    EnergyWindowRow(
                        title = stringResource(R.string.energy_night),
                        currentLevel = prefs.nightEnergy,
                        onSelectLevel = viewModel::setNightEnergy
                    )
                }
            }
        }
        item {
            OutlinedCard(shape = RoundedCornerShape(16.dp)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        stringResource(R.string.settings_battery_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        stringResource(R.string.settings_battery_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            viewModel.sendTestNotification(
                                if (prefs.languageTag.startsWith("fa")) "اعلان یادآور کارهای NOTO روی گوشی شما فعال و آماده است!"
                                else "NOTO local task reminder notifications are active!"
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(
                            if (prefs.languageTag.startsWith("fa")) "ارسال نوتیفیکیشن آزمایشی همین الان"
                            else "Send Test Notification Now"
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                            }
                            runCatching { context.startActivity(intent) }
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(stringResource(R.string.settings_open_app_info))
                    }
                }
            }
        }
    }
}

@Composable
private fun EnergyWindowRow(
    title: String,
    currentLevel: EnergyLevel,
    onSelectLevel: (EnergyLevel) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                EnergyLevel.LOW to R.string.energy_low,
                EnergyLevel.MEDIUM to R.string.energy_medium,
                EnergyLevel.HIGH to R.string.energy_high
            ).forEach { (level, labelRes) ->
                val selected = currentLevel == level
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clickable { onSelectLevel(level) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    contentColor = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    border = BorderStroke(
                        1.dp,
                        if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                    )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutScreen(onBack: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { SubScreenHeader(stringResource(R.string.more_about_title), onBack) }
        item {
            OutlinedCard(shape = RoundedCornerShape(16.dp)) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_noto_lockup),
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier.height(36.dp),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(
                            R.string.about_version_format,
                            BuildConfig.VERSION_NAME,
                            stringResource(R.string.flavor_label)
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.about_privacy_summary),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
        item {
            OutlinedCard(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.about_credit_header_en),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = stringResource(R.string.about_credit_en),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = stringResource(R.string.about_credit_fa),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }
        item {
            OutlinedCard(shape = RoundedCornerShape(16.dp)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.about_licenses_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = stringResource(R.string.about_licenses_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
