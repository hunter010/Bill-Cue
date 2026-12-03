package com.delivery.bill.cue.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.delivery.bill.cue.PurchaseConfig
import com.delivery.bill.cue.MainActivity
import com.delivery.bill.cue.R
import com.delivery.bill.cue.t

private val Forest = Color(0xFF065F46)
private val Mint = Color(0xFFA7F3D0)
private const val PrivacyUrl = "https://docs.google.com/document/d/e/2PACX-1vRbrEQ657oiTFtjiCGP57voNvHzKq_dkXKq7Unbfbu3FYSdHj8MmUY4NLC1zN8b6NlFws6npXyBQ5VM/pub"

@Composable internal fun PurchaseCard(activity:MainActivity){
    if(!PurchaseConfig.ENABLED)return
    val unlocked by activity.purchase.unlocked.collectAsStateWithLifecycle()
    if(unlocked)return
    Surface(shape=Shape,color=MaterialTheme.colorScheme.primaryContainer,modifier=Modifier.fillMaxWidth()){
        Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
            Text(t(R.string.purchase_title),style=MaterialTheme.typography.titleMedium)
            Text(t(R.string.purchase_subtitle))
            Text(t(R.string.purchase_description),style=MaterialTheme.typography.bodySmall)
            Button(onClick=activity::showUnlock,modifier=Modifier.fillMaxWidth()){Text(t(R.string.purchase_buy))}
            TextButton(onClick={activity.purchase.restore()}){Text(t(R.string.purchase_restore))}
        }
    }
}

@Composable internal fun PurchaseDialog(activity:MainActivity){
    if(!PurchaseConfig.ENABLED)return
    val unlocked by activity.purchase.unlocked.collectAsStateWithLifecycle()
    val status by activity.purchase.status.collectAsStateWithLifecycle()
    val context=LocalContext.current
    val uriHandler=LocalUriHandler.current
    var terms by remember { mutableStateOf(false) }
    LaunchedEffect(unlocked){if(unlocked)activity.showPurchaseDialog.value=false}
    if(!unlocked&&activity.showPurchaseDialog.value){
        Dialog(onDismissRequest={activity.showPurchaseDialog.value=false},properties=DialogProperties(usePlatformDefaultWidth=false)){
            Surface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background){
                Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).widthIn(max=520.dp).alignCenterIfWide(),horizontalAlignment=Alignment.CenterHorizontally){
                    Row(Modifier.fillMaxWidth().padding(start=20.dp,end=20.dp,top=8.dp),horizontalArrangement=Arrangement.End){
                        FilledTonalIconButton(onClick={activity.showPurchaseDialog.value=false},modifier=Modifier.testTag("purchase_close")){
                            Icon(Icons.Outlined.Close,t(R.string.cancel))
                        }
                    }
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal=20.dp),verticalArrangement=Arrangement.spacedBy(22.dp)){
                        Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)){
                            Surface(shape=androidx.compose.foundation.shape.CircleShape,color=Color(0xFF0A2E23),border=BorderStroke(4.dp,Mint),modifier=Modifier.size(80.dp)){
                                Box(contentAlignment=Alignment.Center){Icon(Icons.Outlined.WorkspacePremium,null,Modifier.size(38.dp),tint=Mint)}
                            }
                            Text(t(R.string.pro_headline),style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold,textAlign=TextAlign.Center)
                            Text(t(R.string.pro_tagline),style=MaterialTheme.typography.bodyLarge,color=MaterialTheme.colorScheme.onSurfaceVariant,textAlign=TextAlign.Center)
                            Text(t(R.string.pro_privacy),style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant,textAlign=TextAlign.Center)
                        }
                        Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
                            Text(t(R.string.pro_everything),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
                            ProFeature(Icons.Outlined.Block,R.string.pro_ad_free,R.string.pro_ad_free_note)
                            ProFeature(Icons.Outlined.AllInclusive,R.string.pro_unlimited,R.string.pro_unlimited_note)
                            ProFeature(Icons.Outlined.CloudSync,R.string.pro_drive,R.string.pro_drive_note)
                            ProFeature(Icons.Outlined.GridView,R.string.pro_library,R.string.pro_library_note)
                        }
                        Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
                            Surface(shape=androidx.compose.foundation.shape.RoundedCornerShape(24.dp),color=MaterialTheme.colorScheme.surface,border=BorderStroke(2.dp,Forest),modifier=Modifier.fillMaxWidth()){
                                Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                                    Surface(shape=androidx.compose.foundation.shape.RoundedCornerShape(50),color=Mint){Text(t(R.string.pro_one_time),Modifier.padding(horizontal=12.dp,vertical=5.dp),fontSize=12.sp,color=Color(0xFF064E3B),fontWeight=FontWeight.Bold)}
                                    Row(verticalAlignment=Alignment.CenterVertically,modifier=Modifier.fillMaxWidth()){
                                        Column(Modifier.weight(1f)){Text(t(R.string.pro_lifetime),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold);Text(t(R.string.pro_pay_once),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
                                        Text("$6.99",style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold,color=Forest)
                                    }
                                }
                            }
                            Button(onClick={activity.purchase.buy(activity)},modifier=Modifier.fillMaxWidth().heightIn(min=54.dp).testTag("purchase_buy"),colors=ButtonDefaults.buttonColors(containerColor=Forest,contentColor=Color.White)){
                                Text(t(R.string.pro_upgrade),fontWeight=FontWeight.Bold)
                            }
                            Text(t(R.string.pro_no_subscription),modifier=Modifier.fillMaxWidth(),textAlign=TextAlign.Center,style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically){
                                TextButton(onClick={activity.purchase.restore()},modifier=Modifier.testTag("purchase_restore")){Text(t(R.string.purchase_restore))}
                                TextButton(onClick={terms=true}){Text(t(R.string.pro_terms))}
                                TextButton(onClick={uriHandler.openUri(PrivacyUrl)}){Text(t(R.string.privacy_policy))}
                            }
                            status?.let{Text(it,modifier=Modifier.fillMaxWidth().testTag("purchase_status"),textAlign=TextAlign.Center,color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)}
                        }
                    }
                }
            }
        }
    }
    if(terms)AlertDialog(onDismissRequest={terms=false},title={Text(t(R.string.pro_terms))},text={Text(remember(context){runCatching{context.assets.open("bill_cue_terms_en.md").bufferedReader().use{it.readText()}}.getOrDefault("")},Modifier.verticalScroll(rememberScrollState()))},confirmButton={TextButton(onClick={terms=false}){Text(t(R.string.inbox_close))}})
}

private fun Modifier.alignCenterIfWide():Modifier = this // The max-width column preserves tablet and foldable readability.

@Composable private fun ProFeature(icon:androidx.compose.ui.graphics.vector.ImageVector,title:Int,detail:Int){
    Row(verticalAlignment=Alignment.Top,horizontalArrangement=Arrangement.spacedBy(12.dp)){
        Surface(shape=androidx.compose.foundation.shape.RoundedCornerShape(12.dp),color=MaterialTheme.colorScheme.primaryContainer){Icon(icon,null,Modifier.padding(10.dp).size(20.dp),tint=MaterialTheme.colorScheme.primary)}
        Column{Text(t(title),fontWeight=FontWeight.SemiBold,style=MaterialTheme.typography.bodyMedium);Text(t(detail),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
    }
}
