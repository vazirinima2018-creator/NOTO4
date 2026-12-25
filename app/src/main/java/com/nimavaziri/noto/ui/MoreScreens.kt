package com.nimavaziri.noto.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nimavaziri.noto.online.OnlineGateway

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

@Composable
fun MoreContainerScreen(
    destination: MoreDestination?,
    onSelectDestination: (MoreDestination?) -> Unit,
    viewModel: NotoViewModel,
    onlineGateway: OnlineGateway,
    todayIso: String,
    onEditProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = destination != null) {
        onSelectDestination(null)
    }

    when (destination) {
        null -> {
            MoreMainMenu(
                viewModel = viewModel,
                onNavigate = onSelectDestination,
                modifier = modifier
            )
        }
        MoreDestination.PRO_UPGRADE -> {
            PremiumProScreen(
                viewModel = viewModel,
                onBackClick = { onSelectDestination(null) }
            )
        }
        MoreDestination.FOCUS_ROOM -> {
            FocusRoomScreen(
                viewModel = viewModel,
                onBack = { onSelectDestination(null) }
            )
        }
        MoreDestination.ACTIVITY_STATS -> {
            ActivityStatsScreen(
                viewModel = viewModel,
                onBack = { onSelectDestination(null) }
            )
        }
        MoreDestination.AI_HUB -> {
            AiHubScreen(
                viewModel = viewModel,
                onBack = { onSelectDestination(null) }
            )
        }
        MoreDestination.PODCAST -> {
            PodcastScreen(
                viewModel = viewModel,
                onBack = { onSelectDestination(null) }
            )
        }
        MoreDestination.PROJECTS -> {
            ProjectsScreen(
                viewModel = viewModel,
                onBack = { onSelectDestination(null) }
            )
        }
        MoreDestination.INTERESTS -> {
            InterestsScreen(
                viewModel = viewModel,
                onBack = { onSelectDestination(null) }
            )
        }
        MoreDestination.FINANCE -> {
            FinanceScreen(
                viewModel = viewModel,
                onBack = { onSelectDestination(null) }
            )
        }
        MoreDestination.ONLINE_TOOLS -> {
            OnlineToolsScreen(
                onBack = { onSelectDestination(null) }
            )
        }
        MoreDestination.BACKUP_RESTORE -> {
            BackupRestoreScreen(
                viewModel = viewModel,
                onBack = { onSelectDestination(null) }
            )
        }
        MoreDestination.SETTINGS -> {
            SettingsScreen(
                viewModel = viewModel,
                onBack = { onSelectDestination(null) }
            )
        }
        MoreDestination.ABOUT -> {
            AboutScreen(
                onBack = { onSelectDestination(null) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MoreMainMenu(
    viewModel: NotoViewModel,
    onNavigate: (MoreDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("بخش‌های بیشتر") }
            )
        },
        modifier = modifier
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                if (!prefs.isProUser) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigate(MoreDestination.PRO_UPGRADE) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ارتقا به نوتو پرو (NOTO Pro)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "دسترسی به اتاق تمرکز، آمار پیشرفته و امکانات ویژه",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                            Icon(
                                Icons.Default.ChevronLeft,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            item {
                MoreMenuItem(
                    icon = Icons.Default.Timer,
                    title = "اتاق تمرکز (پومودورو)",
                    subtitle = "تکنیک مدیریت زمان و تمرکز عمیق",
                    isPro = true,
                    isUnlocked = prefs.isProUser,
                    onClick = {
                        if (prefs.isProUser) onNavigate(MoreDestination.FOCUS_ROOM)
                        else onNavigate(MoreDestination.PRO_UPGRADE)
                    }
                )
            }

            item {
                MoreMenuItem(
                    icon = Icons.Default.Analytics,
                    title = "آمار و تحلیل فعالیت‌ها",
                    subtitle = "نمودارها و گزارش‌های دقیق زمانی",
                    isPro = true,
                    isUnlocked = prefs.isProUser,
                    onClick = {
                        if (prefs.isProUser) onNavigate(MoreDestination.ACTIVITY_STATS)
                        else onNavigate(MoreDestination.PRO_UPGRADE)
                    }
                )
            }

            item {
                MoreMenuItem(
                    icon = Icons.Default.Psychology,
                    title = "دستیار هوش مصنوعی (AI)",
                    subtitle = "تحلیل هوشمند و پاسخ به سوالات شما",
                    onClick = { onNavigate(MoreDestination.AI_HUB) }
                )
            }

            item {
                MoreMenuItem(
                    icon = Icons.Default.Podcasts,
                    title = "پادکست‌ها",
                    subtitle = "شنیدن و مدیریت پادکست‌های مورد علاقه",
                    onClick = { onNavigate(MoreDestination.PODCAST) }
                )
            }

            item {
                MoreMenuItem(
                    icon = Icons.Default.Folder,
                    title = "پروژه‌ها",
                    subtitle = "دسته‌بندی و مدیریت کارهای بزرگ",
                    onClick = { onNavigate(MoreDestination.PROJECTS) }
                )
            }

            item {
                MoreMenuItem(
                    icon = Icons.Default.Favorite,
                    title = "علاقه‌مندی‌ها",
                    subtitle = "کتاب‌ها، فیلم‌ها و ایده‌های جذاب",
                    onClick = { onNavigate(MoreDestination.INTERESTS) }
                )
            }

            item {
                MoreMenuItem(
                    icon = Icons.Default.AccountBalanceWallet,
                    title = "مدیریت مالی",
                    subtitle = "ثبت هزینه‌ها و درآمدهای روزانه",
                    onClick = { onNavigate(MoreDestination.FINANCE) }
                )
            }

            item {
                MoreMenuItem(
                    icon = Icons.Default.Language,
                    title = "ابزارهای آنلاین",
                    subtitle = "سرویس‌ها و قابلیت‌های اینترنتی",
                    onClick = { onNavigate(MoreDestination.ONLINE_TOOLS) }
                )
            }

            item {
                MoreMenuItem(
                    icon = Icons.Default.Backup,
                    title = "پشتیبان‌گیری و بازیابی",
                    subtitle = "حفظ و انتقال امن اطلاعات",
                    onClick = { onNavigate(MoreDestination.BACKUP_RESTORE) }
                )
            }

            item {
                MoreMenuItem(
                    icon = Icons.Default.Settings,
                    title = "تنظیمات",
                    subtitle = "شخصی‌سازی ظاهر، تم و زمان‌بندی",
                    onClick = { onNavigate(MoreDestination.SETTINGS) }
                )
            }

            item {
                MoreMenuItem(
                    icon = Icons.Default.Info,
                    title = "درباره نوتو",
                    subtitle = "اطلاعات نسخه و توسعه‌دهنده",
                    onClick = { onNavigate(MoreDestination.ABOUT) }
                )
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun MoreMenuItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    isPro: Boolean = false,
    isUnlocked: Boolean = true
) {
    val goldColor = Color(0xFFD4AF37)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (isPro && !isUnlocked) goldColor else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (isPro) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (isUnlocked) MaterialTheme.colorScheme.primaryContainer else goldColor.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = "PRO",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isUnlocked) MaterialTheme.colorScheme.primary else goldColor,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isPro && !isUnlocked) {
                Icon(
                    Icons.Default.Lock,
                    contentDescription = "قفل",
                    tint = goldColor,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Icon(
                    Icons.Default.ChevronLeft,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
