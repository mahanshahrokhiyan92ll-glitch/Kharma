package com.kharma.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.util.Locale
import java.util.UUID

private val green = Color(0xFF176B45)
private val cream = Color(0xFFF6F8F4)
private data class Product(val id:String=UUID.randomUUID().toString(),val name:String,val price:Long,val cost:Long)
private data class Sale(val name:String,val qty:Double,val price:Long,val cost:Long,val time:Long=System.currentTimeMillis()) { val total=(qty*price).toLong(); val profit=total-(qty*cost).toLong() }
private data class Expense(val title:String,val amount:Long,val time:Long=System.currentTimeMillis())

class MainActivity:ComponentActivity(){
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent { Kharma(this) }}
}
private fun Long.fa()=NumberFormat.getNumberInstance(Locale("fa","IR")).format(this)
@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun Kharma(activity:ComponentActivity){
 val prefs=activity.getSharedPreferences("kharma",0)
 val products= remember { mutableStateListOf<Product>().apply { try { val a=JSONArray(prefs.getString("p","[]")); for(i in 0 until a.length()){val o=a.getJSONObject(i);add(Product(o.getString("id"),o.getString("name"),o.getLong("price"),o.getLong("cost")))}}catch(_:Exception){} } }
 val sales= remember { mutableStateListOf<Sale>().apply { try { val a=JSONArray(prefs.getString("s","[]"));for(i in 0 until a.length()){val o=a.getJSONObject(i);add(Sale(o.getString("name"),o.getDouble("qty"),o.getLong("price"),o.getLong("cost"),o.getLong("time")))}}catch(_:Exception){} } }
 val expenses= remember { mutableStateListOf<Expense>().apply { try { val a=JSONArray(prefs.getString("e","[]"));for(i in 0 until a.length()){val o=a.getJSONObject(i);add(Expense(o.getString("title"),o.getLong("amount"),o.getLong("time")))}}catch(_:Exception){} } }
 fun persist(){
  val p=JSONArray();products.forEach{p.put(JSONObject().put("id",it.id).put("name",it.name).put("price",it.price).put("cost",it.cost))}
  val s=JSONArray();sales.forEach{s.put(JSONObject().put("name",it.name).put("qty",it.qty).put("price",it.price).put("cost",it.cost).put("time",it.time))}
  val e=JSONArray();expenses.forEach{e.put(JSONObject().put("title",it.title).put("amount",it.amount).put("time",it.time))}
  prefs.edit().putString("p",p.toString()).putString("s",s.toString()).putString("e",e.toString()).apply()
 }
 var tab by remember { mutableIntStateOf(0) }
 var dialog by remember { mutableIntStateOf(0) }
 var name by remember { mutableStateOf("") };var price by remember { mutableStateOf("") };var cost by remember { mutableStateOf("") };var qty by remember { mutableStateOf("1") };var title by remember { mutableStateOf("") };var amount by remember { mutableStateOf("") };var selected by remember { mutableStateOf<Product?>(null) }
 val revenue=sales.sumOf{it.total};val profit=sales.sumOf{it.profit}-expenses.sumOf{it.amount}
 MaterialTheme(colorScheme=lightColorScheme(primary=green,background=cream,surface=Color.White)){
 Scaffold(containerColor=cream,topBar={CenterAlignedTopAppBar(title={Text("خرما",fontWeight=FontWeight.Bold,color=green)},navigationIcon={Icon(Icons.Default.Spa,null,tint=green)})},bottomBar={
 NavigationBar(containerColor=Color.White){listOf("خانه","محصولات","فروش","هزینه","گزارش").forEachIndexed{i,label->NavigationBarItem(selected=tab==i,onClick={tab=i},icon={Icon(listOf(Icons.Default.Home,Icons.Default.Inventory2,Icons.Default.PointOfSale,Icons.Default.Receipt,Icons.Default.Assessment)[i],null)},label={Text(label,fontSize=10.sp)})}}
 }){pad->
 Column(Modifier.fillMaxSize().padding(pad).padding(16.dp)){
 when(tab){
 0->{Text("خوش آمدی 🌴",fontSize=24.sp,fontWeight=FontWeight.Bold);Text("خلاصه کسب‌وکار امروز",color=Color.Gray);Spacer(Modifier.height(16.dp));Metric("مجموع فروش",revenue);Metric("سود خالص",profit);Metric("تعداد محصولات",products.size.toLong());Metric("تعداد فروش‌ها",sales.size.toLong())}
 1->{Row(verticalAlignment=Alignment.CenterVertically){Text("محصولات",fontSize=22.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f));Button(onClick={name="";price="";cost="";dialog=1}){Icon(Icons.Default.Add,null);Text("افزودن")}};Spacer(Modifier.height(12.dp));LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)){items(products){p->Card(shape=RoundedCornerShape(14.dp)){Row(Modifier.fillMaxWidth().padding(14.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(p.name,fontWeight=FontWeight.Bold);Text("فروش: ${p.price.fa()} تومان  •  خرید: ${p.cost.fa()} تومان",fontSize=12.sp,color=Color.Gray)};IconButton(onClick={products.remove(p);persist()}){Icon(Icons.Default.Delete,null,tint=Color.Red)}}}}}}
 2->{Text("ثبت فروش",fontSize=22.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.height(12.dp));if(products.isEmpty())Text("اول از بخش محصولات، یک محصول اضافه کن.") else {products.forEach{p->Card(onClick={selected=p;qty="1";dialog=2},modifier=Modifier.fillMaxWidth().padding(vertical=4.dp)){Row(Modifier.padding(14.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(p.name,fontWeight=FontWeight.Bold);Text("${p.price.fa()} تومان / کیلو",color=Color.Gray)};Text("ثبت فروش",color=green)}}};Text("فروش‌های اخیر",fontWeight=FontWeight.Bold);sales.take(20).forEach{Text("${it.name} • ${it.qty} کیلو • ${it.total.fa()} تومان",Modifier.padding(6.dp))}}}
 3->{Row(verticalAlignment=Alignment.CenterVertically){Text("هزینه‌ها",fontSize=22.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f));Button(onClick={title="";amount="";dialog=3}){Icon(Icons.Default.Add,null);Text("ثبت هزینه")}};expenses.forEach{Text("${it.title}  •  ${it.amount.fa()} تومان",Modifier.padding(10.dp))}}
 4->{Text("گزارش مالی",fontSize=22.sp,fontWeight=FontWeight.Bold);Metric("کل فروش",revenue);Metric("بهای تمام‌شده",sales.sumOf{(it.qty*it.cost).toLong()});Metric("هزینه‌ها",expenses.sumOf{it.amount});Metric("سود خالص",profit);Text("سود خالص = فروش − بهای خرید کالای فروخته‌شده − هزینه‌ها",color=Color.Gray,fontSize=12.sp)}
 }
 }
 }}
 if(dialog!=0) AlertDialog(onDismissRequest={dialog=0},title={Text(when(dialog){1->"افزودن محصول";2->"ثبت فروش";else->"ثبت هزینه"})},text={
 Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
 if(dialog==1){Field("نام محصول",name){name=it};Field("قیمت فروش هر کیلو (تومان)",price,KeyboardType.Number){price=it};Field("قیمت خرید هر کیلو (تومان)",cost,KeyboardType.Number){cost=it}}
 if(dialog==2){Text(selected?.name.orEmpty());Field("مقدار به کیلو",qty,KeyboardType.Decimal){qty=it}}
 if(dialog==3){Field("عنوان هزینه",title){title=it};Field("مبلغ (تومان)",amount,KeyboardType.Number){amount=it}}
 }
 },confirmButton={TextButton(onClick={
 when(dialog){
 1->{val a=price.toLongOrNull();val b=cost.toLongOrNull();if(name.isNotBlank()&&a!=null&&b!=null){products.add(Product(name=name.trim(),price=a,cost=b));persist();dialog=0}}
 2->{val q=qty.replace(',','.').toDoubleOrNull();val p=selected;if(q!=null&&q>0&&p!=null){sales.add(0,Sale(p.name,q,p.price,p.cost));persist();dialog=0}}
 3->{val a=amount.toLongOrNull();if(title.isNotBlank()&&a!=null&&a>0){expenses.add(0,Expense(title,a));persist();dialog=0}}
 }
 }){Text("ذخیره")}},dismissButton={TextButton(onClick={dialog=0}){Text("انصراف")}})
}
@Composable private fun Metric(label:String,value:Long){Card(Modifier.fillMaxWidth().padding(vertical=5.dp),shape=RoundedCornerShape(16.dp)){Column(Modifier.padding(16.dp)){Text(label,color=Color.Gray);Text("${value.fa()} تومان",fontSize=22.sp,fontWeight=FontWeight.Bold,color=green)}}}
@Composable private fun Field(label:String,value:String,keyboardType:KeyboardType=KeyboardType.Text,onChange:(String)->Unit){OutlinedTextField(value,onChange,label={Text(label)},modifier=Modifier.fillMaxWidth(),singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=keyboardType))}
