package com.vazirinima.noto.ui.screens

import android.app.Activity
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vazirinima.noto.billing.BillingState
import com.vazirinima.noto.billing.MyketBillingManager

data class PricingPlan(
    val sku: String,
    val title: String,
    val period: String,
    val price: String,
    val discountBadge: String? = null,
    val isPopular: Boolean = false,
    val monthlyEquivalent: String? = null
)

private val pricingPlans = listOf(
    PricingPlan(
        sku = "noto_pro_monthly",
        title = "اشتراک ۱ ماهه",
        period = "۳۰ روز دسترسی کامل",
        price = "۳۹,۰۰۰ تومان",
        discountBadge = null,
        isPopular = false,
        monthlyEquivalent = "ماهانه ۳۹ هزار تومان"
    ),
    PricingPlan(
        sku = "noto_pro_3month",
        title = "اشتراک ۳ ماهه",
        period = "۹۰ روز دسترسی نامحدود",
        price = "۹۹,۰۰۰ تومان",
        discountBadge = "تخفیف ویژه",
        isPopular = true,
        monthlyEquivalent = "ماهی ۳۳,۰۰۰ تومان (۱۵٪ تخفیف)"
    ),
    PricingPlan(
        sku = "noto_pro_yearly",
        title = "اشتراک ۱ ساله (سالانه)",
        period = "۳۶۵ روز دسترسی کامل و پشتیبانی VIP",
        price = "۴۳۹,۰۰۰ تومان",
        discountBadge = "بهترین ارزش",
        isPopular = false,
        monthlyEquivalent = "ماهی ۳۶,۵۰۰ تومان"
    )
)

private val proFeatures = listOf(
    ProFeatureItem(
        icon = Icons.Outlined.SelfImprovement,
        title = "اتاق تمرکز (Focus Room)",
        description = "محیط صوتی آرامش‌بخش، تایمرهای پیشرفته پومودورو و تکنیک‌های تنفس عمیق"
    ),
    ProFeatureItem(
        icon = Icons.Outlined.Analytics,
        title = "گزارش و تحلیل پیشرفته فعالیت‌ها",
        description = "نمودارهای تحلیلی روند، توزیع برچسب‌ها و نرخ تکمیل کارها"
    ),
    ProFeatureItem(
        icon = Icons.Outlined.CloudSync,
        title = "پشتیبان‌گیری هوشمند ابری",
        description = "ذخیره و بازیابی نامحدود داده‌ها و همگام‌سازی ایمن یادداشت‌ها"
    ),
    ProFeatureItem(
        icon = Icons.Outlined.Palette,
        title = "شخصی‌سازی نامحدود",
        description = "دسترسی به تمامی پوسته‌های اختصاصی، فونت‌های پریمیوم و آیکون‌ها"
    ),
    ProFeatureItem(
        icon = Icons.Outlined.SupportAgent,
        title = "پشتیبانی اختصاصی VIP",
        description = "اولویت بالا در دریافت پاسخ و اعمال امکانات درخواستی در آپدیت‌ها"
    )
)

data class ProFeatureItem(
    val icon: ImageVector,
    val title: String,
    val description: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PremiumProScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val billingManager = remember { MyketBillingManager.getInstance(context) }
    val isPro by billingManager.isProFlow.collectAsState()
    val billingState by billingManager.billingStateFlow.collectAsState()

    var selectedSku by remember { mutableStateOf("noto_pro_3month") }
    var isLoading by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        billingManager.connect()
    }

    LaunchedEffect(billingState) {
        when (billingState) {
            is BillingState.Loading -> isLoading = true
            is BillingState.Purchased -> {
                isLoading = false
                Toast.makeText(context, "اشتراک نوتو پرو با موفقیت فعال شد!", Toast.LENGTH_LONG).show()
            }
            is BillingState.Restored -> {
                isLoading = false
                val restored = (billingState as BillingState.Restored).hasPro
                val msg = if (restored) "خریدهای قبلی شما با موفقیت بازیابی شدند." else "هیچ خرید فعالی در حساب مایکت شما یافت نشد."
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
            is BillingState.Error -> {
                isLoading = false
                val errorMsg = (billingState as BillingState.Error).message
                Toast.makeText(context, errorMsg, Toast.LENGTH_SHORT).show()
            }
            else -> isLoading = false
        }
    }

    val goldGradient = Brush.linearGradient(
        colors = listOf(
            Color(0xFFFFD700),
            Color(0xFFFFA000),
            Color(0xFFFF6F00)
        )
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "نوتو پرو (نسخه حرفه‌ای)",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowForward,
                            contentDescription = "بازگشت"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { Spacer(modifier = Modifier.height(4.dp)) }

            // هدر پرو
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(goldGradient)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPro) Icons.Filled.Verified else Icons.Filled.WorkspacePremium,
                                contentDescription = null,
                                modifier = Modifier.size(38.dp),
                                tint = Color.White
                            )
                        }

                        Text(
                            text = if (isPro) "شما عضو ویژه نوتو پرو هستید" else "ارتقا به نوتو پرو",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )

                        Text(
                            text = if (isPro)
                                "تمام امکانات حرفه‌ای، اتاق تمرکز و گزارش‌های تحلیلی برای شما فعال است."
                            else
                                "با خرید اشتراک پرو، پتانسیل کامل نوتو را آزاد کنید و بازدهی خود را دوچندان نمایید.",
                            fontSize = 13.sp,
                            color = Color.White.copy(alpha = 0.95f),
                            textAlign = TextAlign.Center,
                            lineHeight = 20.sp
                        )
                    }
                }
            }

            // لیست امکانات پرو
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "امکانات اختصاصی نوتو پرو:",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )

                    proFeatures.forEach { feature ->
                        ProFeatureRow(feature = feature)
                    }
                }
            }

            // انتخاب پلن خرید (اگر کاربر پرو نباشد)
            if (!isPro) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "انتخاب پلن اشتراک:",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                        )

                        pricingPlans.forEach { plan ->
                            PlanCard(
                                plan = plan,
                                isSelected = selectedSku == plan.sku,
                                onSelect = { selectedSku = plan.sku }
                            )
                        }
                    }
                }

                // دکمه پرداخت از مایکت
                item {
                    Button(
                        onClick = {
                            val activity = context as? Activity
                            if (activity != null) {
                                isLoading = true
                                billingManager.startPurchase(activity, selectedSku)
                            }
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFF9800),
                            contentColor = Color.White
                        )
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.ShoppingBag,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "خرید اشتراک و پرداخت از مایکت",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // دکمه بازیابی خرید قبلی
                item {
                    OutlinedButton(
                        onClick = {
                            isLoading = true
                            billingManager.restorePurchases()
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Restore,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "بازیابی خریدهای قبلی",
                            fontSize = 14.sp
                        )
                    }
                }
            } else {
                // وضعیت کاربر فعال
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF4CAF50),
                                modifier = Modifier.size(28.dp)
                            )
                            Column {
                                Text(
                                    text = "اشتراک شما فعال است",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "از تمامی قابلیت‌های حرفه‌ای بدون محدودیت لذت ببرید.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun PlanCard(
    plan: PricingPlan,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    val borderColor = if (isSelected) Color(0xFFFF9800) else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val borderWidth = if (isSelected) 2.dp else 1.dp
    val containerColor = if (isSelected) {
        Color(0xFFFF9800).copy(alpha = 0.08f)
    } else {
        MaterialTheme.colorScheme.surface
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(borderWidth, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RadioButton(
                        selected = isSelected,
                        onClick = onSelect,
                        colors = RadioButtonDefaults.colors(
                            selectedColor = Color(0xFFFF9800)
                        )
                    )
                    Text(
                        text = plan.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (plan.discountBadge != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (plan.isPopular) Color(0xFFFF9800) else Color(0xFFE91E63)
                    ) {
                        Text(
                            text = plan.discountBadge,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 40.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = plan.period,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = plan.price,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isSelected) Color(0xFFFF9800) else MaterialTheme.colorScheme.onSurface
                )
            }

            if (plan.monthlyEquivalent != null) {
                Text(
                    text = plan.monthlyEquivalent,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 40.dp)
                )
            }
        }
    }
}

@Composable
private fun ProFeatureRow(feature: ProFeatureItem) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFFF9800).copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = feature.icon,
                contentDescription = null,
                tint = Color(0xFFFF9800),
                modifier = Modifier.size(20.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = feature.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = feature.description,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp
            )
        }
    }
}
