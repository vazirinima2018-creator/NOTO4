package com.vazirinima.noto.billing

import android.app.Activity
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.SharedPreferences
import android.os.Bundle
import android.os.IBinder
import com.android.vending.billing.IInAppBillingService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID

sealed class BillingState {
    object Idle : BillingState()
    object Loading : BillingState()
    object Connected : BillingState()
    data class Purchased(val sku: String) : BillingState()
    data class Restored(val hasPro: Boolean) : BillingState()
    data class Error(val message: String) : BillingState()
}

sealed class PurchaseResult {
    data class Success(val sku: String) : PurchaseResult()
    object Cancelled : PurchaseResult()
    data class Failed(val error: String) : PurchaseResult()
}

class MyketBillingManager private constructor(private val context: Context) {

    companion object {
        const val BILLING_RESPONSE_RESULT_OK = 0
        const val BILLING_RESPONSE_RESULT_USER_CANCELED = 1
        const val BILLING_RESPONSE_RESULT_BILLING_UNAVAILABLE = 3
        const val BILLING_RESPONSE_RESULT_ITEM_UNAVAILABLE = 4
        const val BILLING_RESPONSE_RESULT_DEVELOPER_ERROR = 5
        const val BILLING_RESPONSE_RESULT_ERROR = 6
        const val BILLING_RESPONSE_RESULT_ITEM_ALREADY_OWNED = 7
        const val BILLING_RESPONSE_RESULT_ITEM_NOT_OWNED = 8

        const val RC_BUY = 10001
        private const val PREFS_NAME = "noto_billing_prefs"
        private const val KEY_IS_PRO = "is_pro_active"
        private const val KEY_PURCHASED_SKU = "purchased_sku"

        private const val MYKET_PACKAGE = "ir.mservices.market"
        private const val MYKET_SERVICE_ACTION = "ir.mservices.market.InAppBillingService.BIND"

        // کلید عمومی RSA برنامه در مایکت
        private const val RSA_PUBLIC_KEY =
            "MIGfMA0GCSqGSIb3DQEBAQUAA4GNADCBiQKBgQCQLOzkqG4iMxkf6zbMufGB+rW9ZdGEIzWzME1g6zfhdDbS2FXZPp5YG9INFmrBrskJ+zP/W/aSZI/+dPnnNcHmVxYayGd8HzThzawyel2udcQsPvMjOjvMCWRWlO70PPN6Y0V6F5gB9bu1mXu4Uz55kIjQvWMZYb0RmpxWrvMYzQIDAQAB"

        @Volatile
        private var instance: MyketBillingManager? = null

        fun getInstance(context: Context): MyketBillingManager {
            return instance ?: synchronized(this) {
                instance ?: MyketBillingManager(context.applicationContext).also { instance = it }
            }
        }
    }

    private var billingService: IInAppBillingService? = null
    private var isBound = false
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _isProFlow = MutableStateFlow(prefs.getBoolean(KEY_IS_PRO, false))
    val isProFlow: StateFlow<Boolean> = _isProFlow.asStateFlow()

    private val _billingStateFlow = MutableStateFlow<BillingState>(BillingState.Idle)
    val billingStateFlow: StateFlow<BillingState> = _billingStateFlow.asStateFlow()

    private var pendingPayload: String = ""

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            billingService = IInAppBillingService.Stub.asInterface(service)
            isBound = true
            _billingStateFlow.value = BillingState.Connected
            checkExistingPurchases()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            billingService = null
            isBound = false
        }
    }

    fun connect() {
        if (isBound && billingService != null) return
        try {
            val intent = Intent(MYKET_SERVICE_ACTION).apply {
                `package` = MYKET_PACKAGE
            }
            val bindResult = context.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
            if (!bindResult) {
                _billingStateFlow.value = BillingState.Error("برنامه مایکت روی گوشی شما یافت نشد.")
            }
        } catch (e: Exception) {
            _billingStateFlow.value = BillingState.Error("خطا در اتصال به مایکت: ${e.localizedMessage}")
        }
    }

    fun disconnect() {
        if (isBound) {
            try {
                context.unbindService(serviceConnection)
            } catch (_: Exception) {}
            isBound = false
            billingService = null
        }
    }

    fun startPurchase(activity: Activity, sku: String) {
        val service = billingService
        if (service == null) {
            connect()
            _billingStateFlow.value = BillingState.Error("در حال برقراری ارتباط با مایکت، لطفاً دوباره امتحان کنید.")
            return
        }

        _billingStateFlow.value = BillingState.Loading
        CoroutineScope(Dispatchers.IO).launch {
            try {
                pendingPayload = UUID.randomUUID().toString()
                val buyIntentBundle: Bundle = service.getBuyIntent(
                    3,
                    context.packageName,
                    sku,
                    "inapp",
                    pendingPayload
                )
                val responseCode = buyIntentBundle.getInt("RESPONSE_CODE", -1)
                if (responseCode == BILLING_RESPONSE_RESULT_OK) {
                    val pendingIntent = buyIntentBundle.getParcelable<PendingIntent>("BUY_INTENT")
                    if (pendingIntent != null) {
                        activity.startIntentSenderForResult(
                            pendingIntent.intentSender,
                            RC_BUY,
                            Intent(),
                            0,
                            0,
                            0
                        )
                    } else {
                        _billingStateFlow.value = BillingState.Error("خطا در دریافت درگاه پرداخت.")
                    }
                } else if (responseCode == BILLING_RESPONSE_RESULT_ITEM_ALREADY_OWNED) {
                    setProPurchased(sku, true)
                    _billingStateFlow.value = BillingState.Purchased(sku)
                } else {
                    _billingStateFlow.value = BillingState.Error("خطای پرداخت مایکت (کد: $responseCode)")
                }
            } catch (e: Exception) {
                _billingStateFlow.value = BillingState.Error("خطا در شروع فرایند خرید: ${e.localizedMessage}")
            }
        }
    }

    fun handleActivityResult(requestCode: Int, resultCode: Int, data: Intent?): PurchaseResult {
        if (requestCode != RC_BUY) return PurchaseResult.Cancelled
        if (resultCode != Activity.RESULT_OK || data == null) {
            _billingStateFlow.value = BillingState.Idle
            return PurchaseResult.Cancelled
        }

        val responseCode = data.getIntExtra("RESPONSE_CODE", -1)
        val purchaseData = data.getStringExtra("INAPP_PURCHASE_DATA")
        val dataSignature = data.getStringExtra("INAPP_DATA_SIGNATURE")

        if (responseCode == BILLING_RESPONSE_RESULT_OK && purchaseData != null && dataSignature != null) {
            val verified = Security.verifyPurchase(RSA_PUBLIC_KEY, purchaseData, dataSignature)
            if (verified) {
                try {
                    val json = JSONObject(purchaseData)
                    val sku = json.getString("productId")
                    setProPurchased(sku, true)
                    _billingStateFlow.value = BillingState.Purchased(sku)
                    return PurchaseResult.Success(sku)
                } catch (e: Exception) {
                    _billingStateFlow.value = BillingState.Error("خطا در تحلیل اطلاعات خرید")
                    return PurchaseResult.Failed(e.localizedMessage ?: "Unknown error")
                }
            } else {
                _billingStateFlow.value = BillingState.Error("تایید امنیتی خرید ناموفق بود.")
                return PurchaseResult.Failed("امضای دیجیتال مایکت نامعتبر است.")
            }
        } else {
            _billingStateFlow.value = BillingState.Error("خرید ناموفق بود (کد: $responseCode)")
            return PurchaseResult.Failed("Purchase failed with code $responseCode")
        }
    }

    fun restorePurchases() {
        val service = billingService
        if (service == null) {
            connect()
            _billingStateFlow.value = BillingState.Error("در حال اتصال به مایکت...")
            return
        }

        _billingStateFlow.value = BillingState.Loading
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val ownedItems = service.getPurchases(3, context.packageName, "inapp", null)
                val responseCode = ownedItems.getInt("RESPONSE_CODE", -1)
                if (responseCode == BILLING_RESPONSE_RESULT_OK) {
                    val ownedSkus = ownedItems.getStringArrayList("INAPP_PURCHASE_ITEM_LIST") ?: arrayListOf()
                    val purchaseDataList = ownedItems.getStringArrayList("INAPP_PURCHASE_DATA_LIST") ?: arrayListOf()
                    val signatureList = ownedItems.getStringArrayList("INAPP_DATA_SIGNATURE_LIST") ?: arrayListOf()

                    var hasValidPro = false
                    var activeSku = ""

                    for (i in purchaseDataList.indices) {
                        val purchaseData = purchaseDataList[i]
                        val signature = signatureList.getOrNull(i) ?: ""
                        if (Security.verifyPurchase(RSA_PUBLIC_KEY, purchaseData, signature)) {
                            val sku = ownedSkus.getOrNull(i) ?: ""
                            if (sku.startsWith("noto_pro")) {
                                hasValidPro = true
                                activeSku = sku
                                break
                            }
                        }
                    }

                    if (hasValidPro) {
                        setProPurchased(activeSku, true)
                        _billingStateFlow.value = BillingState.Restored(true)
                    } else {
                        setProPurchased("", false)
                        _billingStateFlow.value = BillingState.Restored(false)
                    }
                } else {
                    _billingStateFlow.value = BillingState.Error("خطا در بازیابی خریدها (کد: $responseCode)")
                }
            } catch (e: Exception) {
                _billingStateFlow.value = BillingState.Error("خطا در بازیابی: ${e.localizedMessage}")
            }
        }
    }

    private fun checkExistingPurchases() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val service = billingService ?: return@launch
                val ownedItems = service.getPurchases(3, context.packageName, "inapp", null)
                val responseCode = ownedItems.getInt("RESPONSE_CODE", -1)
                if (responseCode == BILLING_RESPONSE_RESULT_OK) {
                    val ownedSkus = ownedItems.getStringArrayList("INAPP_PURCHASE_ITEM_LIST") ?: arrayListOf()
                    val purchaseDataList = ownedItems.getStringArrayList("INAPP_PURCHASE_DATA_LIST") ?: arrayListOf()
                    val signatureList = ownedItems.getStringArrayList("INAPP_DATA_SIGNATURE_LIST") ?: arrayListOf()

                    var hasValidPro = false
                    var activeSku = ""
                    for (i in purchaseDataList.indices) {
                        val purchaseData = purchaseDataList[i]
                        val signature = signatureList.getOrNull(i) ?: ""
                        if (Security.verifyPurchase(RSA_PUBLIC_KEY, purchaseData, signature)) {
                            val sku = ownedSkus.getOrNull(i) ?: ""
                            if (sku.startsWith("noto_pro")) {
                                hasValidPro = true
                                activeSku = sku
                                break
                            }
                        }
                    }
                    setProPurchased(activeSku, hasValidPro)
                }
            } catch (_: Exception) {}
        }
    }

    private fun setProPurchased(sku: String, active: Boolean) {
        prefs.edit()
            .putBoolean(KEY_IS_PRO, active)
            .putString(KEY_PURCHASED_SKU, sku)
            .apply()
        _isProFlow.value = active
    }
}
