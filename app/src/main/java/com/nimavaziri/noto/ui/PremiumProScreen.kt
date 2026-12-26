package com.nimavaziri.noto.ui

import android.app.Activity
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nimavaziri.noto.BuildConfig
import ir.myket.billingclient.IabHelper

private const val SKU_PRO_LIFETIME = "noto_pro_lifetime"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PremiumProScreen(
    viewModel: NotoViewModel,
    isPersian: Boolean = true,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    var isBillingReady by remember { mutableStateOf(false) }
    var isCheckingPurchase by remember { mutableStateOf(false) }
    var iabHelper by remember { mutableStateOf<IabHelper?>(null) }

    // Initialize Myket Billing Helper
    DisposableEffect(Unit) {
        val helper = IabHelper(context, BuildConfig.IAB_PUBLIC_KEY).apply {
            enableDebugLogging(BuildConfig.DEBUG, "NotoMyketBilling")
        }
        iabHelper = helper

        helper.startSetup { result ->
            if (result.isSuccess) {
                isBillingReady = true
                // Query inventory to restore previous purchases automatically
                helper.queryInventoryAsync(true, listOf(SKU_PRO_LIFETIME)) { invResult, inventory ->
                    if (invResult.isSuccess && inventory != null) {
                        val purchase = inventory.getPurchase(SKU_PRO_LIFETIME)
                        if (purchase != null) {
                            viewModel.setProUser(true)
                        }
                    }
                }
            }
        }

        onDispose {
            try {
                helper.dispose()
            } catch (_: Exception) {}
            iabHelper = null
        }
    }

    val launchBuyFlow = {
        if (activity != null && iabHelper != null && isBillingReady) {
            try {
                iabHelper?.launchPurchaseFlow(
                    activity,
                    SKU_PRO_LIFETIME,
                    { result, purchase ->
                        if (result.isSuccess && purchase != null) {
                            viewModel.setProUser(true)
                            Toast.makeText(
                                context,
                                if (isPersian) "پرداخت با موفقیت انجام شد! نوتو پرو فعال گردید ⭐"
                                else "Purchase successful! NOTO Pro activated ⭐",
                                Toast.LENGTH_LONG
                            ).show()
                        } else if (result.response != IabHelper.IABHELPER_USER_CANCELLED) {
                            Toast.makeText(
                                context,
                                if (isPersian) "خطا در فرآیند پرداخت مایکت: ${result.message}"
                                else "Payment failed: ${result.message}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    "noto_secure_payload_${System.currentTimeMillis()}"
                )
            } catch (e: Exception) {
                Toast.makeText(
                    context,
                    if (isPersian) "خطا در اتصال به مایکت: ${e.localizedMessage}"
                    else "Billing error: ${e.localizedMessage}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        } else {
            Toast.makeText(
                context,
                if (isPersian) "در حال برقراری ارتباط با مایکت، لطفاً چند لحظه بعد تلاش کنید..."
                else "Connecting to Myket, please wait...",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val restorePurchases = {
        if (iabHelper != null && isBillingReady) {
            isCheckingPurchase = true
            iabHelper?.queryInventoryAsync(true, listOf(SKU_PRO_LIFETIME)) { invResult, inventory ->
                isCheckingPurchase = false
                if (invResult.isSuccess && inventory != null) {
                    val purchase = inventory.getPurchase(SKU_PRO_LIFETIME)
                    if (purchase != null) {
                        viewModel.setProUser(true)
                        Toast.makeText(
                            context,
                            if (isPersian) "خرید قبلی شما با موفقیت بازیابی شد ⭐"
                            else "Your previous purchase was restored ⭐",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        Toast.makeText(
                            context,
                            if (isPersian) "خریدی با این حساب مایکت یافت نشد."
                            else "No active purchase found on this account.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                } else {
                    Toast.makeText(
                        context,
                        if (isPersian) "خطا در بررسی حساب مایکت"
                        else "Failed to check Myket account",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isPersian) "ارتقا به نوتو پرو" else "Upgrade to NOTO Pro") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    modifier = Modifier.size(72.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Star,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = if (isPersian) "تجربه کامل و نامحدود NOTO" else "Full NOTO Experience",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (isPersian) "با فعال‌سازی نسخه پرو، به تمام ابزارهای پیشرفته مدیریت زمان و تمرکز دسترسی خواهید داشت."
                    else "Unlock all advanced productivity and focus tools with NOTO Pro.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            if (prefs.isProUser) {
                item {
                    OutlinedCard(
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                            Column {
                                Text(
                                    text = if (isPersian) "نسخه نوتو پرو برای شما فعال است ⭐" else "NOTO Pro is Active ⭐",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isPersian) "شما به تمام قابلیت‌های ویژه دسترسی کامل دارید." else "You have lifetime full access.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                item {
                    OutlinedCard(
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                            MaterialTheme.colorScheme.surface
                                        )
                                    )
                                )
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = if (isPersian) "دائمی و بدون انقضا" else "LIFETIME ACCESS",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            Text(
                                text = if (isPersian) "اشتراک مادام‌العمر نوتو پرو" else "NOTO Pro Lifetime Plan",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )

                            Text(
                                text = if (isPersian) "یک‌بار پرداخت، دسترسی همیشگی به تمام امکانات فعلی و آپدیت‌های آینده"
                                else "Pay once, enjoy lifetime updates and all features forever",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )

                            Button(
                                onClick = launchBuyFlow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(Icons.Rounded.ShoppingBag, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (isPersian) "ارتقا و پرداخت درون‌برنامه‌ای مایکت" else "Upgrade via Myket In-App Billing",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }

                            TextButton(
                                onClick = restorePurchases,
                                enabled = !isCheckingPurchase
                            ) {
                                Text(
                                    text = if (isCheckingPurchase) (if (isPersian) "در حال بررسی..." else "Checking...")
                                    else (if (isPersian) "قبلاً خریده‌اید؟ بازیابی خرید" else "Restore Previous Purchase"),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = if (isPersian) "امکانات اختصاصی نوتو پرو:" else "NOTO Pro Features:",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                )
            }

            item {
                FeatureBenefitItem(
                    icon = Icons.Rounded.HourglassBottom,
                    title = if (isPersian) "اتاق تمرکز پیشرفته (پومودورو)" else "Deep Focus Room (Pomodoro)",
                    description = if (isPersian) "تایمر تمرکز عمیق، فواصل استراحت، بازخورد لرزشی و ثبت خودکار جلسات"
                    else "Full Pomodoro timer with haptic vibration and auto session logging"
                )
            }

            item {
                FeatureBenefitItem(
                    icon = Icons.Rounded.QueryStats,
                    title = if (isPersian) "آمار و نمودارهای تحلیلی فعالیت‌ها" else "Activity Analytics & Trends",
                    description = if (isPersian) "گزارش‌های دقیق زمانی، نمودارهای خطی روند، نمودار توزیع کارها و هدف روزانه"
                    else "Daily trend charts, donut distribution and 2h daily goal tracking"
                )
            }

            item {
                FeatureBenefitItem(
                    icon = Icons.Rounded.Bolt,
                    title = if (isPersian) "برنامه‌ریز هوشمند بر اساس انرژی" else "Smart Energy-Based Planner",
                    description = if (isPersian) "پیشنهاد بهترین کارها متناسب با انرژی صبح، عصر و شب شما"
                    else "Smart task recommendations matched to your current energy level"
                )
            }

            item {
                FeatureBenefitItem(
                    icon = Icons.Rounded.AllInclusive,
                    title = if (isPersian) "پشتیبانی از آپدیت‌ها و قابلیت‌های جدید" else "All Future Pro Updates",
                    description = if (isPersian) "دسترسی خودکار به تمام امکانات و ابزارهایی که در آپدیت‌های بعدی اضافه می‌شوند"
                    else "Immediate automatic access to all future features and tools"
                )
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun FeatureBenefitItem(
    icon: ImageVector,
    title: String,
    description: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                modifier = Modifier.size(42.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp), fontWeight = FontWeight.Bold)
                Text(text = description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
