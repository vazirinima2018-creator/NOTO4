package com.nimavaziri.noto.ui

import android.app.Activity
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.android.vending.billing.IInAppBillingService
import com.nimavaziri.noto.BuildConfig
import org.json.JSONObject
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec

private data class ProPlan(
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

private val PRO_PLANS = listOf(
    ProPlan(
        sku = "noto_pro_monthly",
        titleFa = "اشتراک ۱ ماهه",
        titleEn = "1-Month Plan",
        priceFa = "۳۹٬۰۰۰ تومان",
        priceEn = "39,000 Toman",
        detailFa = "۳۰ روز دسترسی کامل",
        detailEn = "30 days full access"
    ),
    ProPlan(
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
    ProPlan(
        sku = "noto_pro_yearly",
        titleFa = "اشتراک ۱ ساله",
        titleEn = "1-Year Plan",
        priceFa = "۴۳۹٬۰۰۰ تومان",
        priceEn = "439,000 Toman",
        detailFa = "۳۶۵ روز دسترسی کامل (معادل ماهی ۳۶٬۵۰۰ تومان)",
        detailEn = "365 days full access (about 36,500 Toman/month)"
    )
)

private val PRO_SKUS = PRO_PLANS.map { it.sku }

// Results of checking the account's owned purchases
private const val SYNC_NONE = 0
private const val SYNC_ACTIVE = 1
private const val SYNC_EXPIRED = 2

private object MyketSecurity {
    fun verifyPurchase(base64PublicKey: String, signedData: String, signature: String): Boolean {
        if (signedData.isBlank() || base64PublicKey.isBlank() || signature.isBlank()) return false
        return try {
            val keyFactory = KeyFactory.getInstance("RSA")
            val decodedKey = Base64.decode(base64PublicKey, Base64.DEFAULT)
            val publicKey = keyFactory.generatePublic(X509EncodedKeySpec(decodedKey))
            val sig = Signature.getInstance("SHA1withRSA")
            sig.initVerify(publicKey)
            sig.update(signedData.toByteArray(Charsets.UTF_8))
            sig.verify(Base64.decode(signature, Base64.DEFAULT))
        } catch (_: Exception) {
            false
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PremiumProScreen(
    viewModel: NotoViewModel,
    isPersian: Boolean = true,
    onBack: () -> Unit
) {
    fun t(fa: String, en: String): String = if (isPersian) fa else en

    val context = LocalContext.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    var billingService by remember { mutableStateOf<IInAppBillingService?>(null) }
    var isCheckingPurchase by remember { mutableStateOf(false) }
    var selectedSku by remember { mutableStateOf(PRO_PLANS[1].sku) }

    // Clear pro access if a timed subscription has expired
    LaunchedEffect(Unit) {
        viewModel.checkProExpiry()
    }

    // Reads owned NOTO Pro purchases from Myket and grants access only for valid, unexpired ones
    fun syncOwnedPlans(iab: IInAppBillingService): Int {
        val owned = iab.getPurchases(3, context.packageName, "inapp", null) ?: return SYNC_NONE
        if (owned.getInt("RESPONSE_CODE", -1) != 0) return SYNC_NONE
        val skus = owned.getStringArrayList("INAPP_PURCHASE_ITEM_LIST") ?: return SYNC_NONE
        val datas = owned.getStringArrayList("INAPP_PURCHASE_DATA_LIST") ?: return SYNC_NONE
        val sigs = owned.getStringArrayList("INAPP_DATA_SIGNATURE_LIST") ?: return SYNC_NONE

        var active = false
        var expired = false
        for (i in skus.indices) {
            if (skus[i] !in PRO_SKUS || i >= datas.size || i >= sigs.size) continue
            if (!MyketSecurity.verifyPurchase(BuildConfig.IAB_PUBLIC_KEY, datas[i], sigs[i])) continue
            val purchaseTime = JSONObject(datas[i]).optLong("purchaseTime", 0L)
            if (purchaseTime <= 0L) continue
            if (viewModel.activateProPlan(skus[i], purchaseTime)) {
                active = true
            } else {
                expired = true
            }
        }
        return when {
            active -> SYNC_ACTIVE
            expired -> SYNC_EXPIRED
            else -> SYNC_NONE
        }
    }

    val buyLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val purchaseData = result.data?.getStringExtra("INAPP_PURCHASE_DATA").orEmpty()
        val dataSignature = result.data?.getStringExtra("INAPP_DATA_SIGNATURE").orEmpty()
        if (purchaseData.isBlank() || dataSignature.isBlank()) return@rememberLauncherForActivityResult

        if (!MyketSecurity.verifyPurchase(BuildConfig.IAB_PUBLIC_KEY, purchaseData, dataSignature)) {
            Toast.makeText(
                context,
                t("خطا در اعتبارسنجی امضای خرید مایکت", "Purchase signature verification failed"),
                Toast.LENGTH_SHORT
            ).show()
            return@rememberLauncherForActivityResult
        }
        try {
            val jo = JSONObject(purchaseData)
            val sku = jo.optString("productId")
            val state = jo.optInt("purchaseState", -1)
            if (sku in PRO_SKUS && state == 0) {
                val purchaseTime = jo.optLong("purchaseTime", 0L).takeIf { it > 0L }
                    ?: System.currentTimeMillis()
                if (viewModel.activateProPlan(sku, purchaseTime)) {
                    Toast.makeText(
                        context,
                        t("پرداخت با موفقیت انجام شد! نوتو پرو فعال گردید ⭐", "Purchase successful! NOTO Pro activated ⭐"),
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        } catch (_: Exception) {
        }
    }

    // Connect to Myket Billing Service via AIDL IPC
    DisposableEffect(Unit) {
        val serviceConnection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                val iab = IInAppBillingService.Stub.asInterface(service)
                billingService = iab
                try {
                    syncOwnedPlans(iab)
                } catch (_: Exception) {
                }
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                billingService = null
            }
        }
        val intent = Intent("ir.mservices.market.InAppBillingService.BIND").apply {
            setPackage("ir.mservices.market")
        }
        try {
            context.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
        } catch (_: Exception) {
        }
        onDispose {
            try {
                context.unbindService(serviceConnection)
            } catch (_: Exception) {
            }
            billingService = null
        }
    }

    val launchBuyFlow = {
        val service = billingService
        val sku = selectedSku
        if (service != null) {
            try {
                val buyBundle = service.getBuyIntent(
                    3,
                    context.packageName,
                    sku,
                    "inapp",
                    "noto_payload_${System.currentTimeMillis()}"
                )
                val response = buyBundle.getInt("RESPONSE_CODE", -1)
                val pendingIntent = buyBundle.getParcelable<PendingIntent>("BUY_INTENT")
                if (response == 0 && pendingIntent != null) {
                    val request = IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                    buyLauncher.launch(request)
                } else {
                    Toast.makeText(
                        context,
                        t("خطا در شروع پرداخت مایکت (کد: $response)", "Failed to start Myket payment ($response)"),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                Toast.makeText(
                    context,
                    t("خطا در ارسال درخواست به مایکت: ${e.message}", "Error: ${e.message}"),
                    Toast.LENGTH_SHORT
                ).show()
            }
        } else {
            Toast.makeText(
                context,
                t("برنامه مایکت روی گوشی یافت نشد یا در حال اتصال است...", "Myket app not ready..."),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val restorePurchases = {
        val service = billingService
        if (service == null) {
            Toast.makeText(
                context,
                t("برنامه مایکت در دسترس نیست. دوباره تلاش کنید.", "Myket is not available. Please try again."),
                Toast.LENGTH_SHORT
            ).show()
        } else {
            isCheckingPurchase = true
            try {
                when (syncOwnedPlans(service)) {
                    SYNC_ACTIVE -> Toast.makeText(
                        context,
                        t("خرید قبلی شما با موفقیت بازیابی شد ⭐", "Previous purchase restored ⭐"),
                        Toast.LENGTH_LONG
                    ).show()
                    SYNC_EXPIRED -> Toast.makeText(
                        context,
                        t("اشتراک قبلی شما منقضی شده است.", "Your previous subscription has expired."),
                        Toast.LENGTH_LONG
                    ).show()
                    else -> Toast.makeText(
                        context,
                        t("خریدی با این حساب مایکت پیدا نشد.", "No purchase found on this account."),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (_: Exception) {
                Toast.makeText(
                    context,
                    t("خطا در بررسی حساب مایکت", "Failed to check account"),
                    Toast.LENGTH_SHORT
                ).show()
            }
            isCheckingPurchase = false
        }
    }

    val selectedPlan = PRO_PLANS.first { it.sku == selectedSku }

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

                items(PRO_PLANS) { plan ->
                    PlanCard(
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
                            onClick = launchBuyFlow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Rounded.ShoppingBag, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = t(
                                    "پرداخت ${selectedPlan.priceFa} از مایکت",
                                    "Pay ${selectedPlan.priceEn} via Myket"
                                ),
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                        TextButton(
                            onClick = restorePurchases,
                            enabled = !isCheckingPurchase
                        ) {
                            Text(
                                text = if (isCheckingPurchase) t("در حال بررسی...", "Checking...")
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
                FeatureBenefitItem(
                    icon = Icons.Rounded.HourglassBottom,
                    title = t("اتاق تمرکز پیشرفته (پومودورو)", "Deep Focus Room (Pomodoro)"),
                    description = t(
                        "تایمر تمرکز عمیق، فواصل استراحت، بازخورد لرزشی و ثبت خودکار جلسات",
                        "Full Pomodoro timer with haptic vibration and auto session logging"
                    )
                )
            }
            item {
                FeatureBenefitItem(
                    icon = Icons.Rounded.QueryStats,
                    title = t("آمار و نمودارهای تحلیلی فعالیت‌ها", "Activity Analytics & Trends"),
                    description = t(
                        "گزارش‌های دقیق زمانی، نمودارهای خطی روند، نمودار توزیع کارها و هدف روزانه",
                        "Daily trend charts, donut distribution and 2h daily goal tracking"
                    )
                )
            }
            item {
                FeatureBenefitItem(
                    icon = Icons.Rounded.Bolt,
                    title = t("برنامه‌ریز هوشمند بر اساس انرژی", "Smart Energy-Based Planner"),
                    description = t(
                        "پیشنهاد بهترین کارها متناسب با انرژی صبح، عصر و شب شما",
                        "Smart task recommendations matched to your current energy level"
                    )
                )
            }
            item {
                FeatureBenefitItem(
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
private fun PlanCard(
    plan: ProPlan,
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
