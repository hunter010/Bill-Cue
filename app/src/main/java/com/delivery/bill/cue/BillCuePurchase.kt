package com.delivery.bill.cue

import android.app.Activity
import android.app.Application
import com.android.billingclient.api.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Entitlement comes from Google Play's current owned-purchases query, never from local flags. */
class BillCuePurchase(private val app:Application):PurchasesUpdatedListener {
    companion object { const val PRODUCT_ID="bill_cue_unlock" }
    private val client=BillingClient.newBuilder(app).setListener(this).enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()).enableAutoServiceReconnection().build()
    private val owned=MutableStateFlow(false)
    val unlocked=owned.asStateFlow()
    private val statusValue=MutableStateFlow<String?>(null)
    val status=statusValue.asStateFlow()
    private var details:ProductDetails?=null
    private var connecting=false
    private var restoreRequested=false
    fun connect(){if(client.isReady){refresh();return};if(connecting)return;connecting=true;client.startConnection(object:BillingClientStateListener {
        override fun onBillingServiceDisconnected(){connecting=false;statusValue.value=app.getString(R.string.purchase_unavailable)}
        override fun onBillingSetupFinished(result:BillingResult){connecting=false;if(result.responseCode==BillingClient.BillingResponseCode.OK){refresh();loadProduct()}else statusValue.value=app.getString(R.string.purchase_unavailable)}
    })}
    fun refresh(){if(!client.isReady){connect();return};client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()){result,purchases->
        if(result.responseCode==BillingClient.BillingResponseCode.OK){owned.value=purchases.any{PRODUCT_ID in it.products&&it.purchaseState==Purchase.PurchaseState.PURCHASED};if(restoreRequested){statusValue.value=if(owned.value)null else app.getString(R.string.purchase_not_found);restoreRequested=false};purchases.filter{PRODUCT_ID in it.products&&it.purchaseState==Purchase.PurchaseState.PURCHASED&&!it.isAcknowledged}.forEach(::acknowledge)}
        else statusValue.value=app.getString(R.string.purchase_unavailable)
    }}
    private fun loadProduct(){client.queryProductDetailsAsync(QueryProductDetailsParams.newBuilder().setProductList(listOf(QueryProductDetailsParams.Product.newBuilder().setProductId(PRODUCT_ID).setProductType(BillingClient.ProductType.INAPP).build())).build()){result,response->details=if(result.responseCode==BillingClient.BillingResponseCode.OK)response.productDetailsList.firstOrNull() else null}}
    fun buy(activity:Activity){
        if(!client.isReady){statusValue.value=app.getString(R.string.purchase_unavailable);connect();return}
        // Refresh eligible offers before opening checkout; a cached offer may have expired.
        client.queryProductDetailsAsync(QueryProductDetailsParams.newBuilder().setProductList(listOf(QueryProductDetailsParams.Product.newBuilder().setProductId(PRODUCT_ID).setProductType(BillingClient.ProductType.INAPP).build())).build()){result,response->
            val product=if(result.responseCode==BillingClient.BillingResponseCode.OK)response.productDetailsList.firstOrNull() else null
            val offer=product?.oneTimePurchaseOfferDetailsList?.firstOrNull()
            val token=offer?.offerToken
            if(product==null||token.isNullOrBlank()){statusValue.value=app.getString(R.string.purchase_unavailable);return@queryProductDetailsAsync}
            val params=BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(product).setOfferToken(token).build()
            val launch=client.launchBillingFlow(activity,BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(params)).build())
            if(launch.responseCode!=BillingClient.BillingResponseCode.OK)statusValue.value=app.getString(R.string.purchase_unavailable)
        }
    }
    fun restore(){statusValue.value=null;restoreRequested=true;refresh()}
    override fun onPurchasesUpdated(result:BillingResult,purchases:MutableList<Purchase>?){when(result.responseCode){BillingClient.BillingResponseCode.OK->{purchases?.filter{PRODUCT_ID in it.products&&it.purchaseState==Purchase.PurchaseState.PURCHASED&&!it.isAcknowledged}?.forEach(::acknowledge);refresh()};BillingClient.BillingResponseCode.USER_CANCELED->Unit;else->statusValue.value=app.getString(R.string.purchase_unavailable)}}
    private fun acknowledge(purchase:Purchase){client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build()){result->if(result.responseCode!=BillingClient.BillingResponseCode.OK)statusValue.value=app.getString(R.string.purchase_unavailable)}}
    fun close(){client.endConnection()}
}
