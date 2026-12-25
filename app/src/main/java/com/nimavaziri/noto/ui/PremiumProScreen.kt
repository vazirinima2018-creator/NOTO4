package com.nimavaziri.noto.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

enum class SubscriptionPlan(
    val titleFa: String,
    val titleEn: String,
    val priceFa: String,
    val priceEn: String,
    val periodFa: String,
    val periodEn: String,
    val badgeFa: String? = null,
    val badgeEn: String? = null
) {
    MONTHLY(
        titleFa = "اشتراک ماهانه",
        titleEn = "Monthly Plan",
        priceFa = "۳۹,۰۰۰ تومان",
        priceEn = "$2.99",
        periodFa = "ماهیانه",
        periodEn = "/ month"
    ),
    YEARLY(
        titleFa = "اشتراک سالانه",
        titleEn = "Yearly Plan",
        priceFa = "۲۴۹,۰۰۰ تومان",
        priceEn = "$19.99",
        periodFa = "سالیانه",
        periodEn = "/ year",
        badgeFa = "محبوب‌ترین (۴۵٪ تخفیف)",
        badgeEn = "Best Value (45% OFF)"
    ),
    LIFETIME(
        titleFa = "دسترسی مادام‌العمر",
        titleEn = "Lifetime Access",
        priceFa = "۴۹۰,۰۰۰ تومان",
        priceEn = "$39.99",
        periodFa = "یک‌بار پرداخت برای همیشه",
        periodEn = "One-time payment",
        badgeFa = "ویژه",
        badgeEn = "Special"
    )
}

private data class ProFeature(
    val icon: ImageVector,
    val titleFa: String,
    val titleEn: String,
    val descFa: String,
    val descEn: String
)

private val PRO_FEATURES = listOf(
    ProFeature(
        icon = Icons.Rounded.ElectricBolt,
        titleFa = "برنامه‌ریز هوشمند سطح انرژی",
        titleEn = "Energy Smart Planner",
        descFa = "پیشنهاد خودکار تسک‌ها متناسب با انرژی صبح، عصر و شب",
        descEn = "Smart task suggestions based on circadian energy"
    ),
    ProFeature(
        icon = Icons.Rounded.HourglassBottom,
        titleFa = "اتاق تمرکز و پومودورو پیشرفته",
        titleEn = "Focus Room & Pomodoro",
        descFa = "مدیریت زمان تمرکز عمیق، استراحت و ثبت دستاوردها",
        descEn = "Deep work sessions with interval analytics"
    ),
    ProFeature(
        icon = Icons.Rounded.QueryStats,
        titleFa = "داشبورد نمودارها و آمار فعالیت",
        titleEn = "Activity Analytics Dashboard",
        descFa = "تحلیل روند هفتگی، مقایسه روزها و هدف‌گذاری روزانه",
        descEn = "Visual charts, trends, and daily time goals"
    ),
    ProFeature(
        icon = Icons.Rounded.LockOpen,
        titleFa = "بدون محدودیت و بدون تبلیغات",
        titleEn = "Unlimited & 100% Offline",
        descFa = "پشتیبان‌گیری نامحدود و دسترسی همیشگی به تمام قابلیت‌ها",
        descEn = "Unlimited backups and full offline privacy"
    )
)

@Composable
fun PremiumProScreen(
    viewModel: NotoViewModel,
    isPersian: Boolean,
    onBack: () -> Unit
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    var selectedPlan by rememberSaveable { mutableStateOf(SubscriptionPlan.YEARLY) }
    var showSuccessDialog by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = if (prefs.isProUser) (if (isPersian) "کاربر ویژه ⭐" else "PRO ACTIVE ⭐") else "NOTO Pro",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        // Hero Banner
        item {
            OutlinedCard(
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                    MaterialTheme.colorScheme.surface
                                )
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            modifier = Modifier.size(54.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(28.dp))
                            }
                        }
                        Text(
                            text = if (prefs.isProUser)
                                (if (isPersian) "شما کاربر حرفه‌ای NOTO Pro هستید 🎉" else "You are a NOTO Pro User 🎉")
                            else
                                (if (isPersian) "ارتقا به نسخه حرفه‌ای NOTO" else "Upgrade to NOTO Pro"),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (isPersian) "تمام پتانسیل بهره‌وری و برنامه‌ریزی هوشمند خود را آزاد کنید" else "Unlock full productivity power and smart planning",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Feature Highlights
        items(PRO_FEATURES.size) { index ->
            val feature = PRO_FEATURES[index]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    modifier = Modifier.size(42.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(feature.icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(22.dp))
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isPersian) feature.titleFa else feature.titleEn,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isPersian) feature.descFa else feature.descEn,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Subscription Plans
        if (!prefs.isProUser) {
            item {
                Text(
                    text = if (isPersian) "انتخاب پلن اشتراک" else "Choose Your Plan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            items(SubscriptionPlan.values().size) { index ->
                val plan = SubscriptionPlan.values()[index]
                val isSelected = selectedPlan == plan
                val badge = if (isPersian) plan.badgeFa else plan.badgeEn

                OutlinedCard(
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedPlan = plan }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f) else Color.Transparent)
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.Star,
                            contentDescription = null,
                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = if (isPersian) plan.titleFa else plan.titleEn,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (badge != null) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primary
                                    ) {
                                        Text(
                                            text = badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = if (isPersian) plan.periodFa else plan.periodEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Text(
                            text = if (isPersian) plan.priceFa else plan.priceEn,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Action Purchase Button
            item {
                Button(
                    onClick = {
                        viewModel.setProUser(true)
                        showSuccessDialog = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(
                        text = if (isPersian) "خرید و فعال‌سازی فوری نسخه پرو" else "Subscribe to Pro Now",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Trust & Store Note
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isPersian) "پرداخت امن از طریق کافه‌بازار، مایکت و گوگل‌پلی" else "Secure in-app purchase via App Store / Play Store",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item { Spacer(Modifier.height(30.dp)) }
    }

    if (showSuccessDialog) {
        AlertDialog(
            onDismissRequest = { showSuccessDialog = false },
            icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp)) },
            title = {
                Text(
                    text = if (isPersian) "تبریک! نسخه پرو فعال شد 🎉" else "NOTO Pro Activated 🎉",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (isPersian)
                        "پلن «${selectedPlan.titleFa}» فعال گردید و تمام امکانات پیشرفته (اتاق تمرکز، برنامه‌ریز انرژی، آمار کامل) برای شما باز شدند."
                    else
                        "Plan '${selectedPlan.titleEn}' is now active. All pro features have been unlocked."
                )
            },
            confirmButton = {
                Button(onClick = { showSuccessDialog = false; onBack() }) {
                    Text(if (isPersian) "ورود به دنیای پرو" else "Let's Go")
                }
            }
        )
    }
}
