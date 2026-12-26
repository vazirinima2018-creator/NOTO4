package com.nimavaziri.noto.ui

import android.app.Activity
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.IBinder
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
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

private const val SKU_PRO_LIFETIME = "noto_pro_lifetime"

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
    val context = LocalContext.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    var billingService by remember { mutableStateOf<IInAppBillingService?>(null) }
    var isCheckingPurchase by remember { mutableStateOf(false) }

    val buyLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val purchaseData = result.data?.getStringExtra("INAPP_PURCHASE_DATA").orEmpty()
            val dataSignature = result.data?.getStringExtra("INAPP_DATA_SIGNATURE").orEmpty()

            if (purchaseData.isNotBlank() && dataSignature.isNotBlank()) {
                val isValid = MyketSecurity.verifyPurchase(
                    BuildConfig.IAB_PUBLIC_KEY,
                    purchaseData,
                    dataSignature
                )
                if (isValid) {
                    try {
                        val jo = JSONObject(purchaseData)
                        val sku = jo.optString("productId")
                        val state = jo.optInt("purchaseState", -1)
                        if (sku == SKU_PRO_LIFETIME && state == 0) {
                            viewModel.setProUser(true)
                            Toast.makeText(
                                context,
                                if (isPersian) "پرداخت با موفقیت انجام شد! نوتو پرو فعال گردید ⭐"
                                else "Purchase successful! NOTO Pro activated ⭐",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    } catch (_: Exception) {}
                } else {
                    Toast.makeText(
                        context,
                        if (isPersian) "خطا در اعتبارسنجی امضای خرید مایکت" else "Purchase signature verification failed",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    // Connect to Myket Billing Service via AIDL IPC
    DisposableEffect(Unit) {
        val serviceConnection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                val iab = IInAppBillingService.Stub.asInterface(service)
                billingService = iab

                // Check existing owned purchases
                try {
                    val ownedItems = iab.getPurchases(3, context.packageName, "inapp", null)
                    val response = ownedItems?.getInt("RESPONSE_CODE", -1) ?: -1
                    if (response == 0) {
                        val ownedSkus = ownedItems?.getStringArrayList("INAPP_PURCHASE_ITEM_LIST")
                        val purchaseDataList = ownedItems?.getStringArrayList("INAPP_PURCHASE_DATA_LIST")
                        val signatureList = ownedItems?.getStringArrayList("INAPP_DATA_SIGNATURE_LIST")

                        if (ownedSkus != null && purchaseDataList != null && signatureList != null) {
                            for (i in ownedSkus.indices) {
                                if (ownedSkus[i] == SKU_PRO_LIFETIME) {
                                    val data = purchaseDataList[i]
                                    val sig = signatureList[i]
                                    if (MyketSecurity.verifyPurchase(BuildConfig.IAB_PUBLIC_KEY, data, sig)) {
                                        viewModel.setProUser(true)
                                    }
                                }
                            }
                        }
                    }
                } catch (_: Exception) {}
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
        } catch (_: Exception) {}

        onDispose {
            try {
                context.unbindService(serviceConnection)
            } catch (_: Exception) {}
            billingService = null
        }
    }

    val launchBuyFlow = {
        val service = billingService
        if (service != null) {
            try {
                val buyBundle = service.getBuyIntent(
                    3,
                    context.packageName,
                    SKU_PRO_LIFETIME,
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
                        if (isPersian) "خطا در شروع پرداخت مایکت (کد: $response)" else "Failed to start Myket payment ($response)",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                Toast.makeText(
                    context,
                    if (isPersian) "خطا در ارسال درخواست به مایکت: ${e.message}" else "Error: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        } else {
            Toast.makeText(
                context,
                if (isPersian) "برنامه مایکت روی گوشی یافت نشد یا در حال اتصال است..." else "Myket app not ready...",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val restorePurchases = {
        val service = billingService
        if (service != null) {
            isCheckingPurchase = true
            try {
                val ownedItems = service.getPurchases(3, context.packageName, "inapp", null)
                val response = ownedItems?.getInt("RESPONSE_CODE", -1) ?: -1
                isCheckingPurchase = false
                if (response == 0) {
                    val ownedSkus = ownedItems?.getStringArrayList("INAPP_PURCHASE_ITEM_LIST")
                    val purchaseDataList = ownedItems?.getStringArrayList("INAPP_PURCHASE_DATA_LIST")
                    val signatureList = ownedItems?.getStringArrayList("INAPP_DATA_SIGNATURE_LIST")
                    var found = false

                    if (ownedSkus != null && purchaseDataList != null && signatureList != null) {
                        for (i in ownedSkus.indices) {
                            if (ownedSkus[i] == SKU_PRO_LIFETIME) {
                                val data = purchaseDataList[i]
                                val sig = signatureList[i]
                                if (MyketSecurity.verifyPurchase(BuildConfig.IAB_PUBLIC_KEY, data, sig)) {
                                    viewModel.setProUser(true)
                                    found = true
                                    Toast.makeText(
                                        context,
                                        if (isPersian) "خرید قبلی شما با موفقیت بازیابی شد ⭐" else "Previous purchase restored ⭐",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    break
                                }
                            }
                        }
                    }
                    if (!found) {
                        Toast.makeText(
                            context,
                            if (isPersian) "خریدی با این حساب مایکت پیدا نشد." else "No purchase found on this account.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                } else {
                    Toast.makeText(
                        context,
                        if (isPersian) "خطا در بررسی حساب مایکت" else "Failed to check account",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (_: Exception) {
                isCheckingPurchase = false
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
