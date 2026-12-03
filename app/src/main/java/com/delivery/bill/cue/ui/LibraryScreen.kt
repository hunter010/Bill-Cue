@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.delivery.bill.cue.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.delivery.bill.cue.*
import com.delivery.bill.cue.R
import com.delivery.bill.cue.data.*
import com.delivery.bill.cue.domain.BillKind
import java.util.UUID

private fun ItemTemplate.label()=if(AppStrings.locale().language=="zh")nameZh else name
@Composable internal fun LibraryScreen(model:BillViewModel,pick:Boolean,back:()->Unit,use:(ItemTemplate)->Unit){
    val activity=androidx.activity.compose.LocalActivity.current as? MainActivity
    activity?.let { PurchaseDialog(it) }
    val templates by model.templates.collectAsStateWithLifecycle()
    var query by rememberSaveable{mutableStateOf("")};var filter by rememberSaveable{mutableStateOf("all")}
    var editing by remember{mutableStateOf<ItemTemplate?>(null)};var inspected by remember{mutableStateOf<ItemTemplate?>(null)}
    var deleting by remember{mutableStateOf<ItemTemplate?>(null)}
    val rows=templates.filter{(filter=="all"||(filter=="builtin")==it.builtin)&&(query.isBlank()||it.name.contains(query,true)||it.nameZh.contains(query,true))}
    BoxWithConstraints(Modifier.fillMaxSize()){
        LazyVerticalGrid(columns=GridCells.Fixed(if(maxWidth>=840.dp)2 else 1),contentPadding=PaddingValues(22.dp),verticalArrangement=Arrangement.spacedBy(12.dp),horizontalArrangement=Arrangement.spacedBy(12.dp),modifier=Modifier.testTag("library_list")){
            item(span={GridItemSpan(maxLineSpan)}){Column(verticalArrangement=Arrangement.spacedBy(16.dp)){
                BackButton(modifier=Modifier,contentPadding=PaddingValues(start=0.dp,end=12.dp),onBack=back)
                Header(t(if(pick)R.string.library_choose else R.string.library_title),t(if(pick)R.string.library_pick_hint else R.string.library_subtitle))
                OutlinedTextField(query,{query=it},singleLine=true,placeholder={Text(t(R.string.library_search))},leadingIcon={Icon(Icons.Outlined.Search,null)},modifier=Modifier.fillMaxWidth().testTag("library_search"),shape=RoundedCornerShape(14.dp))
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf("all" to R.string.nav_all,"builtin" to R.string.library_builtin,"custom" to R.string.library_mine).forEach{(key,label)->FilterChip(filter==key,{filter=key},label={Text(t(label))})}}
                OutlinedButton(onClick={if(activity?.let{!(it.application as BillApplication).canUseProFeatures}==true)activity.showUnlock() else editing=ItemTemplate("custom-${UUID.randomUUID()}","",kind=BillKind.SUBSCRIPTION)},modifier=Modifier.fillMaxWidth().heightIn(min=54.dp).testTag("new_template")){Icon(Icons.Outlined.Add,null);Text(t(R.string.library_create),Modifier.padding(start=8.dp))}
                Note(t(R.string.library_not_expense))
                Text(t(R.string.library_count,rows.size),style=MaterialTheme.typography.bodySmall)
            }}
            if(rows.isEmpty())item(span={GridItemSpan(maxLineSpan)}){EmptyState(t(R.string.library_empty),t(R.string.library_empty_hint))}
            items(rows,key={it.id}){item->Surface(shape=Shape,border=BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant)){
                Row(verticalAlignment=Alignment.CenterVertically){Row(Modifier.weight(1f).clickable{if(!item.builtin&&activity?.let{!(it.application as BillApplication).canUseProFeatures}==true)activity.showUnlock() else if(pick)use(item)else inspected=item}.padding(14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    ItemIcon(item.label(),item.kind,item.iconKey,item.iconData)
                    Column(Modifier.weight(1f)){Text(item.label(),fontWeight=FontWeight.SemiBold);Text("${item.kind.localizedLabel} · ${t(if(item.builtin)R.string.library_builtin else R.string.library_mine)}",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
                };if(!item.builtin)IconButton(onClick={if(activity?.let{!(it.application as BillApplication).canUseProFeatures}==true)activity.showUnlock() else editing=item}){Icon(Icons.Outlined.Edit,t(R.string.template_edit_named,item.name))}}
            }}
        }
    }
    inspected?.let{item->ModalBottomSheet(onDismissRequest={inspected=null}){Column(Modifier.fillMaxWidth().padding(22.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
        Header(item.label(),t(if(item.builtin)R.string.library_builtin else R.string.library_mine));ItemIcon(item.label(),item.kind,item.iconKey,item.iconData,76)
        Note(t(R.string.library_not_expense))
        Button(onClick={inspected=null;use(item)},modifier=Modifier.fillMaxWidth()){Text(t(R.string.template_use))}
        if(!item.builtin){OutlinedButton(onClick={inspected=null;editing=item},modifier=Modifier.fillMaxWidth()){Text(t(R.string.template_edit))};TextButton(onClick={inspected=null;deleting=item}){Text(t(R.string.template_delete),color=MaterialTheme.colorScheme.error)}}
    }}}
    editing?.let{original->TemplateEditor(original,pick,{editing=null}){item->model.saveTemplate(item){editing=null;filter="custom";if(pick)use(item)}}}
    deleting?.let{item->AlertDialog(onDismissRequest={deleting=null},title={Text(t(R.string.template_delete_title))},text={Text(t(R.string.template_delete_note,item.name))},confirmButton={TextButton(onClick={model.deleteTemplate(item.id);deleting=null}){Text(t(R.string.delete))}},dismissButton={TextButton(onClick={deleting=null}){Text(t(R.string.cancel))}})}
}
@Composable private fun TemplateEditor(original:ItemTemplate,pick:Boolean,dismiss:()->Unit,save:(ItemTemplate)->Unit){
    var name by rememberSaveable(original.id){mutableStateOf(original.name)};var kind by remember(original.id){mutableStateOf(original.kind)}
    var key by remember(original.id){mutableStateOf(original.iconKey)};var data by remember(original.id){mutableStateOf(original.iconData)};var error by remember{mutableStateOf(false)}
    ModalBottomSheet(onDismissRequest=dismiss){Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal=22.dp).padding(bottom=28.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
        Text(t(if(original.name.isBlank())R.string.library_create else R.string.template_edit),style=MaterialTheme.typography.headlineSmall)
        IconEditor(name,kind,key,data){k,d->key=k;data=d}
        OutlinedTextField(name,{name=it},label={Text(t(R.string.name_label))},singleLine=true,modifier=Modifier.fillMaxWidth().testTag("template_name"))
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){BillKind.entries.forEach{v->FilterChip(kind==v,{kind=v},label={Text(v.localizedLabel)})}}
        Note(t(R.string.template_edit_note))
        if(error)Text(t(R.string.error_name_length),color=MaterialTheme.colorScheme.error)
        Button(onClick={if(name.isBlank()||name.trim().length>80)error=true else save(original.copy(name=name.trim(),nameZh=name.trim(),kind=kind,iconKey=key,iconData=data))},modifier=Modifier.fillMaxWidth().testTag("save_template")){Text(t(if(pick)R.string.template_save_use else R.string.template_save))}
        TextButton(onClick=dismiss){Text(t(R.string.cancel))}
    }}
}
