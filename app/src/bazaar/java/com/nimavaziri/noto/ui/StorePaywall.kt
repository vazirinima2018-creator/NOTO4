package com.nimavaziri.noto.ui

import android.content.Context
import android.content.ContextWrapper
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nimavaziri.noto.BuildConfig
import ir.cafebazaar.poolakey.Payment
import ir.cafebazaar.poolakey.config.PaymentConfiguration
import ir.cafebazaar.poolakey.config.SecurityCheck
import ir.cafebazaar.poolakey.entity.PurchaseState
import ir.cafebazaar.poolakey.request.PurchaseRequest

private data class StorePlan(
    val sku: String,
    val titleFa: String,
    val titleEn: String,
    val priceFa: String,
    val priceEn: String,
    val detailFa: String,
    val detailEn: String,
    val badgeFa: String? = null,
    val badgeEn: String? = null
)

private val STORE_PLANS = listOf(
    StorePlan(
        sku = "noto_pro_monthly",
        titleFa = "اشتراک ۱ ماهه",
        titleEn = "1-Month Plan",
        priceFa = "۳۹٬۰۰۰ تومان",
        priceEn = "39,000 Toman",
        detailFa = "۳۰ روز دسترسی کامل",
        detailEn = "30 days full access"
    ),
    StorePlan(
        sku = "noto_pro_3month",
        titleFa = "اشتراک ۳ ماهه",
        titleEn = "3-Month Plan",
        priceFa = "۹۹٬۰۰۰ تومان",
        priceEn = "99,000 Toman",
        detailFa = "۹۰ روز دسترسی کامل (معادل ماهی ۳۳ هزار تومان)",
        detailEn = "90 days full access (about 33,000 Toman/month)",
        badgeFa = "تخفیف ویژه",
        badgeEn = "Special offer"
    ),
    StorePlan(
        sku = "noto_pro_yearly",
        titleFa = "اشتراک ۱ ساله",
        titleEn = "1-Year Plan",
        priceFa = "۴۳۹٬۰۰۰ تومان",
        priceEn = "439,000 Toman",
        detailFa = "۳۶۵ روز دسترسی کامل (معادل ماهی ۳۶٬۵۰۰ تومان)",
        detailEn = "365 days full access (about 36,500 Toman/month)"
    )
)

private val STORE_SKUS = STORE_PLANS.map { it.sku }

private tailrec fun Context.findComponentActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findComponentActivity()
    else -> null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StorePaywall(
    viewModel: NotoViewModel,
    isPersian: Boolean = true,
    onBack: () -> Unit
) {
    fun t(fa: String, en: String): String = if (isPersian) fa else en

    val context = LocalContext.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    val payment = remember {
        Payment(
            context = context,
            config = PaymentConfiguration(
                localSecurityCheck = SecurityCheck.Enable(
                    rsaPublicKey = BuildConfig.BAZAAR_RSA_PUBLIC_KEY
                )
            )
        )
    }

    var isConnected by remember { mutableStateOf(false) }
    var isBusy by remember { mutableStateOf(false) }
    var selectedSku by remember { mutableStateOf(STORE_PLANS[1].sku) }

    fun showToast(message: String, long: Boolean = false) {
        Toast.makeText(
            context,
            message,
            if (long) Toast.LENGTH_LONG else Toast.LENGTH_SHORT
        ).show()
    }

    LaunchedEffect(Unit) {
        viewModel.checkProExpiry()
    }

    // Reads active subscriptions from the Bazaar account. This is the source of truth.
    fun syncSubscriptions(notifyUser: Boolean) {
        payment.getSubscribedProducts {
            querySucceed { subscribed ->
                var active = false
                var expired = false
                subscribed.forEach { info ->
                    if (info.productId in STORE_SKUS && info.purchaseState == PurchaseState.PURCHASED) {
                        if (viewModel.activateProPlan(info.productId, info.purchaseTime)) {
                            active = true
                        } else {
                            expired = true
                        }
                    }
                }
                isBusy = false
                if (notifyUser) {
                    when {
                        active -> showToast(
                            t("خرید قبلی شما با موفقیت بازیابی شد ⭐", "Previous purchase restored ⭐"),
                            long = true
                        )
                        expired -> showToast(
                            t("اشتراک قبلی شما منقضی شده است.", "Your previous subscription has expired."),
                            long = true
                        )
                        else -> showToast(
                            t(
                                "اشتراک فعالی با این حساب بازار پیدا نشد.",
                                "No active subscription found on this Bazaar account."
                            )
                        )
                    }
                }
            }
            queryFailed {
                isBusy = false
                if (notifyUser) {
                    showToast(
                        t(
                            "خطا در بررسی حساب بازار. مطمئن شوید با حساب بازار وارد شده‌اید.",
                            "Could not check Bazaar account. Make sure you are logged in to Bazaar."
                        ),
                        long = true
                    )
                }
            }
        }
    }

    // Connect to Bazaar billing. Disconnect when the screen is left.
    DisposableEffect(Unit) {
        val connection = payment.connect {
            connectionSucceed {
                isConnected = true
                syncSubscriptions(notifyUser = false)
            }
            connectionFailed {
                isConnected = false
            }
            disconnected {
                isConnected = false
            }
        }
        onDispose {
            connection.disconnect()
            isConnected = false
        }
    }

    fun launchPurchase() {
        val activity = context.findComponentActivity()
        if (!isConnected || activity == null) {
            showToast(
                t(
                    "بازار روی گوشی یافت نشد یا هنوز متصل نشده است.",
                    "Bazaar is not connected yet. Please try again."
                )
            )
            return
        }
        if (isBusy) return
        isBusy = true
        payment.subscribeProduct(
            registry = activity.activityResultRegistry,
            request = PurchaseRequest(productId = selectedSku)
        ) {
            purchaseFlowBegan { }
            failedToBeginFlow {
                isBusy = false
                showToast(
                    t("شروع پرداخت از بازار ممکن نشد.", "Could not start the Bazaar payment."),
                    long = true
                )
            }
            purchaseSucceed { info ->
                isBusy = false
                val valid = info.productId in STORE_SKUS &&
                        info.purchaseState == PurchaseState.PURCHASED
                if (valid && viewModel.activateProPlan(info.productId, info.purchaseTime)) {
                    showToast(
                        t(
                            "پرداخت با موفقیت انجام شد! نوتو پرو فعال گردید ⭐",
                            "Purchase successful! NOTO Pro activated ⭐"
                        ),
                        long = true
                    )
                } else {
                    showToast(
                        t(
                            "خرید تأیید نشد. اگر مبلغی کسر شده، با پشتیبانی تماس بگیرید.",
                            "Purchase could not be verified. If you were charged, contact support."
                        ),
                        long = true
                    )
                }
            }
            purchaseCanceled {
                isBusy = false
            }
            purchaseFailed {
                isBusy = false
                showToast(t("پرداخت ناموفق بود.", "Payment failed."), long = true)
            }
        }
    }

    fun restorePurchases() {
        if (!isConnected) {
            showToast(
                t("بازار در دسترس نیست. دوباره تلاش کنید.", "Bazaar is not available. Please try again.")
            )
            return
        }
        isBusy = true
        syncSubscriptions(notifyUser = true)
    }

    val selectedPlan = STORE_PLANS.first { it.sku == selectedSku }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                title = { Text(t("ارتقا به نوتو پرو", "Upgrade to NOTO Pro")) },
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
                    text = t("تجربه کامل و نامحدود NOTO", "Full NOTO Experience"),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = t(
                        "با فعال‌سازی نسخه پرو، به تمام ابزارهای پیشرفته مدیریت زمان و تمرکز دسترسی خواهید داشت.",
                        "Unlock all advanced productivity and focus tools with NOTO Pro."
                    ),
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
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                            Column {
                                Text(
                                    text = t("نسخه نوتو پرو برای شما فعال است ⭐", "NOTO Pro is Active ⭐"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = t(
                                        "شما به تمام قابلیت‌های ویژه دسترسی دارید.",
                                        "You have access to all Pro features."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                item {
                    Text(
                        text = t("یک اشتراک را انتخاب کنید:", "Choose a plan:"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                items(STORE_PLANS) { plan ->
                    StorePlanCard(
                        plan = plan,
                        isPersian = isPersian,
                        selected = plan.sku == selectedSku,
                        onSelect = { selectedSku = plan.sku }
                    )
                }
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { launchPurchase() },
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Rounded.ShoppingBag, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isBusy) t("در حال انجام...", "Processing...")
                                else t(
                                    "پرداخت ${selectedPlan.priceFa} از بازار",
                                    "Pay ${selectedPlan.priceEn} via Bazaar"
                                ),
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                        TextButton(
                            onClick = { restorePurchases() },
                            enabled = !isBusy
                        ) {
                            Text(
                                text = if (isBusy) t("در حال بررسی...", "Checking...")
                                else t("قبلاً خریده‌اید؟ بازیابی خرید", "Restore Previous Purchase"),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = t("امکانات اختصاصی نوتو پرو:", "NOTO Pro Features:"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                )
            }
            item {
                StoreFeatureItem(
                    icon = Icons.Rounded.HourglassBottom,
                    title = t("اتاق تمرکز پیشرفته (پومودورو)", "Deep Focus Room (Pomodoro)"),
                    description = t(
                        "تایمر تمرکز عمیق، فواصل استراحت، بازخورد لرزشی و ثبت خودکار جلسات",
                        "Full Pomodoro timer with haptic vibration and auto session logging"
                    )
                )
            }
            item {
                StoreFeatureItem(
                    icon = Icons.Rounded.QueryStats,
                    title = t("آمار و نمودارهای تحلیلی فعالیت‌ها", "Activity Analytics & Trends"),
                    description = t(
                        "گزارش‌های دقیق زمانی، نمودارهای خطی روند، نمودار توزیع کارها و هدف روزانه",
                        "Daily trend charts, donut distribution and 2h daily goal tracking"
                    )
                )
            }
            item {
                StoreFeatureItem(
                    icon = Icons.Rounded.Bolt,
                    title = t("برنامه‌ریز هوشمند بر اساس انرژی", "Smart Energy-Based Planner"),
                    description = t(
                        "پیشنهاد بهترین کارها متناسب با انرژی صبح، عصر و شب شما",
                        "Smart task recommendations matched to your current energy level"
                    )
                )
            }
            item {
                StoreFeatureItem(
                    icon = Icons.Rounded.AllInclusive,
                    title = t("پشتیبانی از آپدیت‌ها و قابلیت‌های جدید", "All Future Pro Updates"),
                    description = t(
                        "دسترسی خودکار به تمام امکانات و ابزارهایی که در آپدیت‌های بعدی اضافه می‌شوند",
                        "Immediate automatic access to all future features and tools"
                    )
                )
            }
            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun StorePlanCard(
    plan: StorePlan,
    isPersian: Boolean,
    selected: Boolean,
    onSelect: () -> Unit
) {
    val title = if (isPersian) plan.titleFa else plan.titleEn
    val price = if (isPersian) plan.priceFa else plan.priceEn
    val detail = if (isPersian) plan.detailFa else plan.detailEn
    val badge = if (isPersian) plan.badgeFa else plan.badgeEn

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
            else MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RadioButton(selected = selected, onClick = null)
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (badge != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = price,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun StoreFeatureItem(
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
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
