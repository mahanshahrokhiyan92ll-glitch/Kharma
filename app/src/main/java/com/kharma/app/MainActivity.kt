package com.kharma.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlinx.coroutines.delay
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.util.Locale
import java.util.UUID

private val green = Color(0xFF176B45)
private val cream = Color(0xFFF6F8F4)
private data class Product(val id:String=UUID.randomUUID().toString(),val name:String,val price:Long,val cost:Long,val boxPrice:Long=0,val boxCost:Long=0,val itemPrice:Long=0,val itemCost:Long=0,val imageUri:String="")
private data class Sale(val name:String,val qty:Double,val price:Long,val cost:Long,val unit:String="کیلو",val time:Long=System.currentTimeMillis()) {
    val total=(qty*price).toLong()
    val profit=total-(qty*cost).toLong()
}
private data class Expense(val title:String,val amount:Long,val time:Long=System.currentTimeMillis())
private data class OrderLine(val productId:String,val product:String,val qty:Double,val unit:String,val unitPrice:Long){val total:Long get()=(qty*unitPrice).toLong()}
private data class BuyerOrder(val id:String=UUID.randomUUID().toString(),val buyer:String,val phone:String,val product:String,val qty:Double,val unit:String,val unitPrice:Long,val paid:Long,val notes:String="",val time:Long=System.currentTimeMillis(),val status:String="ثبت‌شده",val items:List<OrderLine> = emptyList()){val total:Long get()=if(items.isNotEmpty())items.sumOf{it.total}else(qty*unitPrice).toLong();val debt:Long get()=(total-paid).coerceAtLeast(0L)}
private fun readOrderLines(o:JSONObject):List<OrderLine>{val a=o.optJSONArray("items")?:return emptyList();return buildList{for(i in 0 until a.length()){val x=a.optJSONObject(i)?:continue;add(OrderLine(x.optString("productId",""),x.optString("product",""),x.optDouble("qty",0.0),x.optString("unit","کیلو"),x.optLong("unitPrice",0)))}}}
private fun orderLinesJson(lines:List<OrderLine>)=JSONArray().apply{lines.forEach{put(JSONObject().put("productId",it.productId).put("product",it.product).put("qty",it.qty).put("unit",it.unit).put("unitPrice",it.unitPrice))}}

class MainActivity:ComponentActivity(){
    override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent{Kharma(this)}}
}
private fun Long.fa()=NumberFormat.getNumberInstance(Locale("fa","IR")).format(this)

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun Kharma(activity:ComponentActivity){
    val prefs=activity.getSharedPreferences("kharma",0)
    val durableStore=remember { KharmaStore(activity) }
    val products=remember{mutableStateListOf<Product>().apply{
        try{val a=JSONArray(durableStore.readOrImport("p",prefs.getString("p","[]") ?: "[]"));for(i in 0 until a.length()){
            val o=a.getJSONObject(i)
            add(Product(o.getString("id"),o.getString("name"),o.getLong("price"),o.getLong("cost"),o.optLong("boxPrice",0),o.optLong("boxCost",0),o.optLong("itemPrice",0),o.optLong("itemCost",0),o.optString("imageUri","")))
        }}catch(_:Exception){}
    }}
    val sales=remember{mutableStateListOf<Sale>().apply{
        try{val a=JSONArray(durableStore.readOrImport("s",prefs.getString("s","[]") ?: "[]"));for(i in 0 until a.length()){
            val o=a.getJSONObject(i);add(Sale(o.getString("name"),o.getDouble("qty"),o.getLong("price"),o.getLong("cost"),o.optString("unit","کیلو"),o.getLong("time")))
        }}catch(_:Exception){}
    }}
    val expenses=remember{mutableStateListOf<Expense>().apply{
        try{val a=JSONArray(durableStore.readOrImport("e",prefs.getString("e","[]") ?: "[]"));for(i in 0 until a.length()){
            val o=a.getJSONObject(i);add(Expense(o.getString("title"),o.getLong("amount"),o.getLong("time")))
        }}catch(_:Exception){}
    }}
    val orders=remember{mutableStateListOf<BuyerOrder>().apply{try{val a=JSONArray(durableStore.readOrImport("o",prefs.getString("o","[]") ?: "[]"));for(i in 0 until a.length()){val o=a.getJSONObject(i);add(BuyerOrder(o.getString("id"),o.getString("buyer"),o.optString("phone",""),o.getString("product"),o.getDouble("qty"),o.getString("unit"),o.getLong("unitPrice"),o.optLong("paid",0),o.optString("notes",""),o.getLong("time"),o.optString("status","ثبت‌شده"),readOrderLines(o)))}}catch(_:Exception){}}}
    fun persist(){
        val p=JSONArray();products.forEach{p.put(JSONObject().put("id",it.id).put("name",it.name).put("price",it.price).put("cost",it.cost).put("boxPrice",it.boxPrice).put("boxCost",it.boxCost).put("itemPrice",it.itemPrice).put("itemCost",it.itemCost).put("imageUri",it.imageUri))}
        val s=JSONArray();sales.forEach{s.put(JSONObject().put("name",it.name).put("qty",it.qty).put("price",it.price).put("cost",it.cost).put("unit",it.unit).put("time",it.time))}
        val e=JSONArray();expenses.forEach{e.put(JSONObject().put("title",it.title).put("amount",it.amount).put("time",it.time))}
        val o=JSONArray();orders.forEach{o.put(JSONObject().put("id",it.id).put("buyer",it.buyer).put("phone",it.phone).put("product",it.product).put("qty",it.qty).put("unit",it.unit).put("unitPrice",it.unitPrice).put("paid",it.paid).put("notes",it.notes).put("time",it.time).put("status",it.status).put("items",orderLinesJson(it.items)))}
        val snapshots=mapOf("p" to p.toString(),"s" to s.toString(),"e" to e.toString(),"o" to o.toString())
        durableStore.saveAll(snapshots)
        // Keep legacy copies temporarily for rollback compatibility.
        prefs.edit().putString("p",p.toString()).putString("s",s.toString()).putString("e",e.toString()).putString("o",o.toString()).apply()
    }
    var tab by remember{mutableIntStateOf(0)}
    var settingsOpen by remember{mutableStateOf(false)}
    var snakeOpen by remember{mutableStateOf(false)}
    var wheelOpen by remember{mutableStateOf(false)}
    var eggOpen by remember{mutableStateOf(false)}
    var dateBurst by remember{mutableStateOf(false)}
    DisposableEffect(activity) {
        val sensorManager = activity.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        var lastShake = 0L
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val x = event.values[0] / SensorManager.GRAVITY_EARTH
                val y = event.values[1] / SensorManager.GRAVITY_EARTH
                val z = event.values[2] / SensorManager.GRAVITY_EARTH
                val force = kotlin.math.sqrt(x*x + y*y + z*z)
                val now = System.currentTimeMillis()
                if (force > 2.7f && now - lastShake > 1800L) {
                    lastShake = now
                    dateBurst = true
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        if (accelerometer != null) sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_GAME)
        onDispose { sensorManager.unregisterListener(listener) }
    }
    var selectedTheme by remember{mutableStateOf(prefs.getString("theme","سبز کلاسیک") ?: "سبز کلاسیک")}
    val themes=listOf("سبز کلاسیک","آبی اقیانوسی","بنفش","تیره","نارنجی")
    var dialog by remember{mutableIntStateOf(0)}
    var name by remember{mutableStateOf("")};var price by remember{mutableStateOf("")};var cost by remember{mutableStateOf("")}
    var boxPrice by remember{mutableStateOf("")};var boxCost by remember{mutableStateOf("")};var itemPrice by remember{mutableStateOf("")};var itemCost by remember{mutableStateOf("")};var photoUri by remember{mutableStateOf("")}
    var qty by remember{mutableStateOf("1")};var saleUnit by remember{mutableStateOf("کیلو")}
    var title by remember{mutableStateOf("")};var amount by remember{mutableStateOf("")}
    var selected by remember{mutableStateOf<Product?>(null)}
    var editingSale by remember{mutableStateOf<Sale?>(null)}
    var editingExpense by remember{mutableStateOf<Expense?>(null)}
    var editQty by remember{mutableStateOf("")}
    var editPrice by remember{mutableStateOf("")}
    var editCost by remember{mutableStateOf("")}
    var editTitle by remember{mutableStateOf("")}
    var editAmount by remember{mutableStateOf("")}
    var resetTarget by remember{mutableStateOf("sales")}
    var buyerName by remember{mutableStateOf("")};var buyerPhone by remember{mutableStateOf("")};var orderQty by remember{mutableStateOf("1")};var orderUnit by remember{mutableStateOf("کیلو")};var orderDeposit by remember{mutableStateOf("0")};var orderNotes by remember{mutableStateOf("")};var orderProduct by remember{mutableStateOf<Product?>(null)};var orderLines by remember{mutableStateOf(listOf<OrderLine>())};val orderQtyText=remember{mutableStateMapOf<String,String>()}
    var paymentOrder by remember{mutableStateOf<BuyerOrder?>(null)};var paymentAmount by remember{mutableStateOf("")}
    var editingOrder by remember{mutableStateOf<BuyerOrder?>(null)};var editBuyerName by remember{mutableStateOf("")};var editBuyerPhone by remember{mutableStateOf("")};var editOrderQty by remember{mutableStateOf("")};var editOrderUnit by remember{mutableStateOf("کیلو")};var editOrderPrice by remember{mutableStateOf("")};var editOrderPaid by remember{mutableStateOf("")};var editOrderNotes by remember{mutableStateOf("")};var deletingOrder by remember{mutableStateOf<BuyerOrder?>(null)}
    val photoPicker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri:Uri?->
        if(uri!=null){try{activity.contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)}catch(_:Exception){};photoUri=uri.toString()}
    }
    val backupLauncher=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")){uri:Uri?->
        if(uri!=null){try{val backup=JSONObject().put("format","kharma-backup-v1");val p=JSONArray();products.forEach{p.put(JSONObject().put("id",it.id).put("name",it.name).put("price",it.price).put("cost",it.cost).put("boxPrice",it.boxPrice).put("boxCost",it.boxCost).put("itemPrice",it.itemPrice).put("itemCost",it.itemCost).put("imageUri",it.imageUri))};val s=JSONArray();sales.forEach{s.put(JSONObject().put("name",it.name).put("qty",it.qty).put("price",it.price).put("cost",it.cost).put("unit",it.unit).put("time",it.time))};val e=JSONArray();expenses.forEach{e.put(JSONObject().put("title",it.title).put("amount",it.amount).put("time",it.time))};val o=JSONArray();orders.forEach{o.put(JSONObject().put("id",it.id).put("buyer",it.buyer).put("phone",it.phone).put("product",it.product).put("qty",it.qty).put("unit",it.unit).put("unitPrice",it.unitPrice).put("paid",it.paid).put("notes",it.notes).put("time",it.time).put("status",it.status).put("items",orderLinesJson(it.items)))};backup.put("products",p).put("sales",s).put("expenses",e).put("orders",o);activity.contentResolver.openOutputStream(uri)?.use{it.write(backup.toString().toByteArray(Charsets.UTF_8))}}catch(_:Exception){}}
    }
    val restoreLauncher=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri:Uri?->
        if(uri!=null){try{val raw=activity.contentResolver.openInputStream(uri)?.bufferedReader()?.use{it.readText()}?:throw IllegalStateException("empty");val backup=JSONObject(raw);require(backup.optString("format")=="kharma-backup-v1");products.clear();sales.clear();expenses.clear();orders.clear();val p=backup.getJSONArray("products");for(i in 0 until p.length()){val x=p.getJSONObject(i);products.add(Product(x.getString("id"),x.getString("name"),x.getLong("price"),x.getLong("cost"),x.optLong("boxPrice",0),x.optLong("boxCost",0),x.optLong("itemPrice",0),x.optLong("itemCost",0),x.optString("imageUri","")))};val s=backup.getJSONArray("sales");for(i in 0 until s.length()){val x=s.getJSONObject(i);sales.add(Sale(x.getString("name"),x.getDouble("qty"),x.getLong("price"),x.getLong("cost"),x.optString("unit","کیلو"),x.optLong("time",System.currentTimeMillis())))};val e=backup.getJSONArray("expenses");for(i in 0 until e.length()){val x=e.getJSONObject(i);expenses.add(Expense(x.getString("title"),x.getLong("amount"),x.optLong("time",System.currentTimeMillis())))};val o=backup.getJSONArray("orders");for(i in 0 until o.length()){val x=o.getJSONObject(i);orders.add(BuyerOrder(x.getString("id"),x.getString("buyer"),x.optString("phone",""),x.getString("product"),x.getDouble("qty"),x.getString("unit"),x.getLong("unitPrice"),x.optLong("paid",0),x.optString("notes",""),x.optLong("time",System.currentTimeMillis()),x.optString("status","ثبت‌شده"),readOrderLines(x)))};persist()}catch(_:Exception){}}
    }
    fun newProduct(){selected=null;name="";price="";cost="";boxPrice="";boxCost="";itemPrice="";itemCost="";photoUri="";dialog=1}
    fun editProduct(p:Product){selected=p;name=p.name;price=p.price.toString();cost=p.cost.toString();boxPrice=if(p.boxPrice>0)p.boxPrice.toString() else "";boxCost=if(p.boxCost>0)p.boxCost.toString() else "";itemPrice=if(p.itemPrice>0)p.itemPrice.toString() else "";itemCost=if(p.itemCost>0)p.itemCost.toString() else "";photoUri=p.imageUri;dialog=4}
    val revenue=sales.sumOf{it.total}
    val profit=sales.sumOf{it.profit}-expenses.sumOf{it.amount}
    val dayStart=remember { java.util.Calendar.getInstance().apply { set(java.util.Calendar.HOUR_OF_DAY,0);set(java.util.Calendar.MINUTE,0);set(java.util.Calendar.SECOND,0);set(java.util.Calendar.MILLISECOND,0) }.timeInMillis }
    val todaySales=sales.filter { it.time>=dayStart }
    val todayExpenses=expenses.filter { it.time>=dayStart }
    val todayRevenue=todaySales.sumOf { it.total }
    val todayProfit=todaySales.sumOf { it.profit }-todayExpenses.sumOf { it.amount }
    val totalCustomerDebt=orders.sumOf { it.debt }
    val bestSeller=todaySales.groupBy { it.name }.maxByOrNull { it.value.sumOf { sale -> sale.total } }

    val themePrimary=when(selectedTheme){"آبی اقیانوسی"->Color(0xFF1769AA);"بنفش"->Color(0xFF7040A0);"تیره"->Color(0xFF90CAF9);"نارنجی"->Color(0xFFE07824);else->green}
    val themeBackground=if(selectedTheme=="تیره")Color(0xFF171A1D) else when(selectedTheme){"آبی اقیانوسی"->Color(0xFFF1F7FC);"بنفش"->Color(0xFFF7F2FA);"نارنجی"->Color(0xFFFFF6ED);else->cream}
    MaterialTheme(colorScheme=if(selectedTheme=="تیره")darkColorScheme(primary=themePrimary,background=themeBackground,surface=Color(0xFF24282D)) else lightColorScheme(primary=themePrimary,background=themeBackground,surface=Color.White)){
        Scaffold(containerColor=themeBackground,topBar={
            CenterAlignedTopAppBar(title={Text("خرما",fontWeight=FontWeight.Bold,color=themePrimary)},navigationIcon={Icon(Icons.Default.Spa,null,tint=themePrimary)},actions={IconButton(onClick={settingsOpen=true}){Icon(Icons.Default.Settings,"تنظیمات",tint=themePrimary)}})
        },bottomBar={
            NavigationBar(containerColor=themeBackground){
                listOf("خانه","محصولات","فروش","سفارش","هزینه","گزارش").forEachIndexed{i,label->
                    NavigationBarItem(selected=tab==i,onClick={tab=i},icon={Icon(listOf(Icons.Default.Home,Icons.Default.Inventory2,Icons.Default.PointOfSale,Icons.Default.ShoppingCart,Icons.Default.Receipt,Icons.Default.Assessment)[i],null)},label={Text(label,fontSize=10.sp)})
                }
            }
        }){pad->
            Column(Modifier.fillMaxSize().background(themeBackground).padding(pad).padding(16.dp).then(if(tab==0||tab==5) Modifier.verticalScroll(rememberScrollState()) else Modifier)){
                when(tab){
                    0->{
                        Text("خوش آمدی 🌴",fontSize=24.sp,fontWeight=FontWeight.Bold,color=themePrimary);Text("خلاصه کسب‌وکار",color=Color.Gray)
                        Spacer(Modifier.height(16.dp))
                        Text("عملکرد امروز",fontWeight=FontWeight.Bold,color=green)
                        Metric("فروش امروز",todayRevenue)
                        Metric("سود امروز پس از هزینه‌ها",todayProfit)
                        Row(horizontalArrangement=Arrangement.spacedBy(8.dp),modifier=Modifier.fillMaxWidth()) {
                            Card(Modifier.weight(1f)){Column(Modifier.padding(12.dp)){Text("تعداد فروش امروز",fontSize=12.sp,color=Color.Gray);Text(todaySales.size.toString(),fontSize=21.sp,fontWeight=FontWeight.Bold)}}
                            Card(Modifier.weight(1f)){Column(Modifier.padding(12.dp)){Text("سفارش‌های باز",fontSize=12.sp,color=Color.Gray);Text(orders.count{it.status!="تحویل‌شده"}.toString(),fontSize=21.sp,fontWeight=FontWeight.Bold)}}
                        }
                        Metric("بدهی کل مشتریان",totalCustomerDebt)
                        Text("پرفروش امروز: ${bestSeller?.key ?: "هنوز فروشی ثبت نشده"}",color=green,fontWeight=FontWeight.SemiBold)
                        Spacer(Modifier.height(14.dp))
                        Text("خلاصه کل کسب‌وکار",fontWeight=FontWeight.Bold)
                        Metric("مجموع فروش",revenue);Metric("سود خالص کل",profit);Metric("تعداد محصولات",products.size.toLong(),"عدد");Metric("تعداد فروش‌ها",sales.size.toLong(),"مورد")
                        Spacer(Modifier.height(14.dp))
                        Text("فروش‌های اخیر",fontWeight=FontWeight.Bold)
                        sales.take(5).forEach { sale ->
                            Card(Modifier.fillMaxWidth().padding(vertical=3.dp)) {
                                Row(Modifier.fillMaxWidth().padding(8.dp),verticalAlignment=Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)){Text(sale.name,fontWeight=FontWeight.Bold);Text("${sale.qty} ${sale.unit} • ${sale.total.fa()} تومان",fontSize=12.sp)}
                                    IconButton(onClick={editingSale=sale;editQty=sale.qty.toString();editPrice=sale.price.toString();editCost=sale.cost.toString();dialog=6}){Icon(Icons.Default.Edit,"ویرایش")}
                                }
                            }
                        }
                        OutlinedButton(onClick={resetTarget="sales";dialog=8},modifier=Modifier.fillMaxWidth()){Text("ریست آمار فروش")}
                        Spacer(Modifier.height(14.dp));Text("ساخته شده توسط ماهان",Modifier.fillMaxWidth(),color=green,textAlign=TextAlign.Center,fontSize=12.sp)
                    }
                    1->{
                        Row(verticalAlignment=Alignment.CenterVertically){Text("محصولات",fontSize=22.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f));Button(onClick={newProduct()}){Icon(Icons.Default.Add,null);Text("افزودن")}}
                        Spacer(Modifier.height(12.dp))
                        if(products.isEmpty())Text("هنوز محصولی ثبت نکرده‌ای.")
                        LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)){
                            items(products,key={it.id}){p->
                                Card(shape=RoundedCornerShape(14.dp)){
                                    Row(Modifier.fillMaxWidth().padding(12.dp),verticalAlignment=Alignment.CenterVertically){
                                        if(p.imageUri.isNotBlank())AsyncImage(model=p.imageUri,contentDescription=p.name,modifier=Modifier.size(76.dp))
                                        else Icon(Icons.Default.Image,null,tint=green,modifier=Modifier.size(56.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)){Text(p.name,fontWeight=FontWeight.Bold);Text("کیلویی: ${p.price.fa()} تومان",fontSize=12.sp,color=Color.Gray);if(p.boxPrice>0)Text("جعبه‌ای: ${p.boxPrice.fa()} تومان",fontSize=12.sp,color=Color.Gray);if(p.itemPrice>0)Text("هر عدد: ${p.itemPrice.fa()} تومان",fontSize=12.sp,color=Color.Gray)}
                                        IconButton(onClick={editProduct(p)}){Icon(Icons.Default.Edit,"ویرایش",tint=green)}
                                        IconButton(onClick={selected=p;dialog=5}){Icon(Icons.Default.Delete,"حذف",tint=Color.Red)}
                                    }
                                }
                            }
                        }
                    }
                    2->{
                        Text("ثبت فروش",fontSize=22.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.height(12.dp))
                        if(products.isEmpty())Text("اول از بخش محصولات، یک محصول اضافه کن.")
                        else LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)){
                            items(products,key={it.id}){p->
                                Card(onClick={selected=p;qty="1";saleUnit="کیلو";dialog=2},modifier=Modifier.fillMaxWidth()){
                                    Row(Modifier.padding(14.dp),verticalAlignment=Alignment.CenterVertically){
                                        Column(Modifier.weight(1f)){Text(p.name,fontWeight=FontWeight.Bold);Text("${p.price.fa()} تومان / کیلو",color=Color.Gray);if(p.boxPrice>0)Text("${p.boxPrice.fa()} تومان / جعبه",color=Color.Gray);if(p.itemPrice>0)Text("${p.itemPrice.fa()} تومان / عدد",color=Color.Gray)}
                                        Text("ثبت فروش",color=green)
                                    }
                                }
                            }
                            item{Text("فروش‌های اخیر",fontWeight=FontWeight.Bold);sales.take(30).forEach{Text("${it.name} • ${it.qty} ${it.unit} • ${it.total.fa()} تومان",Modifier.padding(6.dp))}}
                        }
                    }
                    3->{
                        val customerGroups=orders.groupBy{it.buyer}.entries.toList()
                        LazyColumn(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(8.dp)){
                            item {
                                Row(verticalAlignment=Alignment.CenterVertically){Text("سفارش خریداران",fontSize=22.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f));Button(onClick={buyerName="";buyerPhone="";orderDeposit="0";orderNotes="";orderLines=emptyList();dialog=9}){Icon(Icons.Default.Add,null);Text("سفارش جدید")}}
                                Text("تعداد مشتری: ${orders.map{it.buyer}.distinct().size}  •  بدهی کل: ${orders.sumOf{it.debt}.fa()} تومان",color=green,fontSize=13.sp)
                                if(orders.isEmpty())Text("هنوز سفارشی ثبت نشده است.",Modifier.padding(16.dp),color=Color.Gray)
                            }
                            items(orders,key={it.id}){o->Card(shape=RoundedCornerShape(14.dp)){Column(Modifier.fillMaxWidth().padding(12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                                Row(verticalAlignment=Alignment.CenterVertically){Text(o.buyer,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f));Text(o.status,color=green,fontSize=12.sp)}
                                val lines=o.items.ifEmpty{listOf(OrderLine("",o.product,o.qty,o.unit,o.unitPrice))}
                                lines.forEach{line->Text("${line.product} • ${line.qty} ${line.unit} • ${line.total.fa()} تومان",fontSize=13.sp)}
                                Text("جمع سفارش: ${o.total.fa()} تومان",fontWeight=FontWeight.Bold,fontSize=13.sp)
                                Text("پرداختی: ${o.paid.fa()}  |  مانده: ${o.debt.fa()} تومان",fontSize=12.sp,color=if(o.debt>0)Color(0xFFB45309) else green)
                                if(o.phone.isNotBlank())Text(o.phone,fontSize=12.sp,color=Color.Gray)
                                if(o.notes.isNotBlank())Text(o.notes,fontSize=12.sp,color=Color.Gray)
                                Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                                    OutlinedButton(onClick={editingOrder=o;editBuyerName=o.buyer;editBuyerPhone=o.phone;editOrderQty=(o.items.firstOrNull()?.qty?:o.qty).toString();editOrderUnit=o.items.firstOrNull()?.unit?:o.unit;editOrderPrice=(o.items.firstOrNull()?.unitPrice?:o.unitPrice).toString();editOrderPaid=o.paid.toString();editOrderNotes=o.notes;dialog=11}){Text("ویرایش")}
                                    OutlinedButton(onClick={deletingOrder=o;dialog=12}){Text("حذف")}
                                    if(o.debt>0)OutlinedButton(onClick={paymentOrder=o;paymentAmount=o.debt.toString();dialog=10}){Text("ثبت پرداخت")}
                                    OutlinedButton(onClick={val i=orders.indexOfFirst{it.id==o.id};if(i>=0){orders[i]=o.copy(status=when(o.status){"ثبت‌شده"->"درحال آماده‌سازی";"درحال آماده‌سازی"->"آماده تحویل";"آماده تحویل"->"تحویل‌شده";else->"ثبت‌شده"});persist()}}){Text("تغییر وضعیت")}
                                }
                            }}}
                            item { Text("پرونده و دفتر بدهکاران",fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=8.dp)) }
                            items(customerGroups,key={it.key}){entry->
                                val customer=entry.key;val list=entry.value;val debt=list.sumOf{it.debt}
                                Card(Modifier.fillMaxWidth().padding(vertical=3.dp),shape=RoundedCornerShape(12.dp)){
                                    Column(Modifier.fillMaxWidth().padding(10.dp),verticalArrangement=Arrangement.spacedBy(3.dp)){
                                        Row(verticalAlignment=Alignment.CenterVertically){Text(customer,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f));Text(if(debt>0)"بدهکار" else "تسویه",color=if(debt>0)Color(0xFFB45309) else green,fontSize=12.sp)}
                                        val phone=list.firstOrNull{it.phone.isNotBlank()}?.phone.orEmpty()
                                        if(phone.isNotBlank())Text("تماس: $phone",fontSize=12.sp,color=Color.Gray)
                                        Text("${list.size} سفارش • مجموع خرید ${list.sumOf{it.total}.fa()} تومان",fontSize=12.sp)
                                        Text("مانده بدهی: ${debt.fa()} تومان",fontSize=13.sp,fontWeight=FontWeight.SemiBold,color=if(debt>0)Color(0xFFB45309) else green)
                                    }
                                }
                            }
                        }
                    }
                    4->{
                        Row(verticalAlignment=Alignment.CenterVertically){Text("هزینه‌ها",fontSize=22.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f));Button(onClick={title="";amount="";dialog=3}){Icon(Icons.Default.Add,null);Text("ثبت هزینه")}}
                        LazyColumn{items(expenses){e->
                            Row(Modifier.fillMaxWidth().padding(8.dp),verticalAlignment=Alignment.CenterVertically){
                                Text("${e.title} • ${e.amount.fa()} تومان",Modifier.weight(1f))
                                IconButton(onClick={editingExpense=e;editTitle=e.title;editAmount=e.amount.toString();dialog=7}){Icon(Icons.Default.Edit,"ویرایش")}
                            }
                        }}
                    }
                    5->{
                        Text("گزارش مالی",fontSize=22.sp,fontWeight=FontWeight.Bold);Metric("کل فروش",revenue)
                        Metric("بهای تمام‌شده",sales.sumOf{(it.qty*it.cost).toLong()})
                        Metric("هزینه‌ها",expenses.sumOf{it.amount});Metric("سود خالص",profit)
                        Text("سود خالص = فروش − بهای خرید کالا − هزینه‌ها",color=Color.Gray,fontSize=12.sp)
                        Spacer(Modifier.height(10.dp))
                        Text("سوابق فروش و هزینه",fontWeight=FontWeight.Bold)
                        Column {
                            sales.forEach { sale -> Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text("${sale.name} • ${sale.total.fa()} تومان",Modifier.weight(1f),fontSize=12.sp);IconButton(onClick={editingSale=sale;editQty=sale.qty.toString();editPrice=sale.price.toString();editCost=sale.cost.toString();dialog=6}){Icon(Icons.Default.Edit,"ویرایش")}} }
                            expenses.forEach { expense -> Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text("${expense.title} • ${expense.amount.fa()} تومان",Modifier.weight(1f),fontSize=12.sp);IconButton(onClick={editingExpense=expense;editTitle=expense.title;editAmount=expense.amount.toString();dialog=7}){Icon(Icons.Default.Edit,"ویرایش")}} }
                        }
                        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                            OutlinedButton(onClick={backupLauncher.launch("kharma-backup.json")},modifier=Modifier.weight(1f)){Text("تهیه نسخه پشتیبان")}
                            OutlinedButton(onClick={restoreLauncher.launch(arrayOf("application/json"))},modifier=Modifier.weight(1f)){Text("بازیابی پشتیبان")}
                        }
                        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                            OutlinedButton(onClick={resetTarget="sales";dialog=8},modifier=Modifier.weight(1f)){Text("ریست فروش")}
                            OutlinedButton(onClick={resetTarget="expenses";dialog=8},modifier=Modifier.weight(1f)){Text("ریست هزینه‌ها")}
                        }
                    }
                }
            }
        }
        CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr){
        if(settingsOpen)Dialog(onDismissRequest={settingsOpen=false},properties=DialogProperties(usePlatformDefaultWidth=false)){
            Box(Modifier.fillMaxSize(),contentAlignment=Alignment.CenterStart){
                Row(Modifier.fillMaxSize().background(Color.Black.copy(alpha=0.35f)),horizontalArrangement=Arrangement.Start){
                    Surface(Modifier.fillMaxHeight().width(310.dp),color=themeBackground,shape=RoundedCornerShape(topEnd=22.dp,bottomEnd=22.dp)){
                        CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl){
                            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                                Row(verticalAlignment=Alignment.CenterVertically){Text("تنظیمات",fontSize=22.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f));IconButton(onClick={settingsOpen=false}){Icon(Icons.Default.Close,"بستن")}}
                                Divider()
                                Text("شخصی‌سازی ظاهر",fontWeight=FontWeight.Bold,color=themePrimary)
                                Text("انتخاب تم برنامه",color=Color.Gray)
                                themes.forEach{theme->Row(verticalAlignment=Alignment.CenterVertically){RadioButton(selected=selectedTheme==theme,onClick={selectedTheme=theme;prefs.edit().putString("theme",theme).apply()});Text(theme)}}
                                Divider()
                                Text("سرگرمی‌ها 🎉",fontWeight=FontWeight.Bold,color=themePrimary)
                                OutlinedButton(onClick={settingsOpen=false;wheelOpen=true},modifier=Modifier.fillMaxWidth()){Text("🎰 گردونه شانس")}
                                OutlinedButton(onClick={settingsOpen=false;eggOpen=true},modifier=Modifier.fillMaxWidth()){Text("🥚 تخم‌مرغ شانسی")}
                                OutlinedButton(onClick={settingsOpen=false;snakeOpen=true},modifier=Modifier.fillMaxWidth()){Icon(Icons.Default.SportsEsports,null);Spacer(Modifier.width(8.dp));Text("بازی مار")}
                            }
                        }
                    }
                }
            }
        }
        }
        if(dateBurst) DateExplosionOverlay { dateBurst=false }
        if(snakeOpen)AlertDialog(onDismissRequest={snakeOpen=false},title={Text("بازی مار 🐍")},text={SnakeGame()},confirmButton={TextButton(onClick={snakeOpen=false}){Text("بستن بازی")}})
        if(wheelOpen)AlertDialog(onDismissRequest={wheelOpen=false},title={Text("🎰 گردونه شانس")},text={WheelOfFortune()},confirmButton={TextButton(onClick={wheelOpen=false}){Text("بستن")}})
        if(eggOpen)AlertDialog(onDismissRequest={eggOpen=false},title={Text("🥚 تخم‌مرغ شانسی")},text={LuckyEgg()},confirmButton={TextButton(onClick={eggOpen=false}){Text("بستن")}})
        if(dialog!=0)AlertDialog(
            onDismissRequest={dialog=0},
            title={Text(when(dialog){1->"افزودن محصول";2->"ثبت فروش";3->"ثبت هزینه";4->"ویرایش محصول";6->"ویرایش فروش";7->"ویرایش هزینه";8->"تأیید ریست";9->"ثبت سفارش خریدار";10->"ثبت پرداخت مشتری";11->"ویرایش سفارش";12->"حذف سفارش";else->"حذف محصول"})},
            text={
                when(dialog){
                    1,4->Column(Modifier.heightIn(max=520.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
                        if(photoUri.isNotBlank())AsyncImage(model=photoUri,contentDescription="عکس محصول",modifier=Modifier.fillMaxWidth().height(150.dp))
                        OutlinedButton(onClick={photoPicker.launch(arrayOf("image/*"))},modifier=Modifier.fillMaxWidth()){Icon(Icons.Default.AddPhotoAlternate,null);Text(if(photoUri.isBlank())"انتخاب عکس محصول" else "تغییر عکس محصول")}
                        Field("نام محصول",name){name=it}
                        Field("قیمت فروش هر کیلو (تومان)",price,KeyboardType.Number){price=it}
                        Field("قیمت خرید هر کیلو (تومان)",cost,KeyboardType.Number){cost=it}
                        Field("قیمت فروش هر جعبه (تومان)",boxPrice,KeyboardType.Number){boxPrice=it}
                        Field("قیمت خرید هر جعبه (تومان)",boxCost,KeyboardType.Number){boxCost=it}
                        Field("قیمت فروش هر عدد (تومان)",itemPrice,KeyboardType.Number){itemPrice=it}
                        Field("قیمت خرید هر عدد (تومان)",itemCost,KeyboardType.Number){itemCost=it}
                    }
                    2->Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
                        Text(selected?.name.orEmpty(),fontWeight=FontWeight.Bold)
                        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                            FilterChip(selected=saleUnit=="کیلو",onClick={saleUnit="کیلو"},label={Text("کیلویی")})
                            FilterChip(selected=saleUnit=="جعبه",onClick={saleUnit="جعبه"},label={Text("جعبه‌ای")})
                            FilterChip(selected=saleUnit=="عدد",onClick={saleUnit="عدد"},label={Text("عددی")})
                        }
                        Field("تعداد ${saleUnit}",qty,KeyboardType.Decimal){qty=it}
                        selected?.let{val v=when(saleUnit){"کیلو"->it.price;"جعبه"->it.boxPrice;else->it.itemPrice};Text("قیمت هر ${saleUnit}: ${v.fa()} تومان",color=green);if(saleUnit=="جعبه"&&v<=0)Text("قیمت جعبه را در ویرایش محصول وارد کن.",color=Color.Red,fontSize=12.sp)}
                    }
                    3->Column(verticalArrangement=Arrangement.spacedBy(8.dp)){Field("عنوان هزینه",title){title=it};Field("مبلغ (تومان)",amount,KeyboardType.Number){amount=it}}
                    9->Column(Modifier.heightIn(max=520.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
                        Field("نام خریدار",buyerName){buyerName=it};Field("شماره تماس (اختیاری)",buyerPhone,KeyboardType.Phone){buyerPhone=it}
                        Text("محصولات سفارش (می‌توانی چند مورد انتخاب کنی)",fontWeight=FontWeight.Bold)
                        products.forEach{p->
                            val line=orderLines.firstOrNull{it.productId==p.id}
                            Card(shape=RoundedCornerShape(10.dp)){
                                Column(Modifier.fillMaxWidth().padding(8.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
                                    Row(verticalAlignment=Alignment.CenterVertically){Checkbox(checked=line!=null,onCheckedChange={checked->
                                        orderLines=if(checked){val u=if(p.price>0)"کیلو" else if(p.itemPrice>0)"عدد" else "جعبه";val v=when(u){"کیلو"->p.price;"عدد"->p.itemPrice;else->p.boxPrice};orderQtyText[p.id]="0";orderLines+OrderLine(p.id,p.name,0.0,u,v)}else{orderQtyText.remove(p.id);orderLines.filterNot{it.productId==p.id}}
                                    });Text(p.name,fontWeight=FontWeight.SemiBold)}
                                    if(line!=null){
                                        Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){listOf("کیلو","جعبه","عدد").forEach{u->FilterChip(selected=line.unit==u,onClick={val v=when(u){"کیلو"->p.price;"جعبه"->p.boxPrice;else->p.itemPrice};orderLines=orderLines.map{if(it.productId==p.id)it.copy(unit=u,unitPrice=v)else it}},label={Text(when(u){"کیلو"->"کیلویی";"جعبه"->"جعبه‌ای";else->"عددی"})})}}
                                        Field("تعداد ${line.unit}",orderQtyText[p.id]?:if(line.qty==0.0)"0" else line.qty.toString(),KeyboardType.Decimal){v->orderQtyText[p.id]=v;val q=v.replace(',','.').toDoubleOrNull();if(q!=null&&q>=0)orderLines=orderLines.map{if(it.productId==p.id)it.copy(qty=q)else it}}
                                        Text("قیمت واحد: ${line.unitPrice.fa()} تومان • مبلغ: ${line.total.fa()} تومان",fontSize=12.sp,color=green)
                                    }
                                }
                            }
                        }
                        Field("بیعانه / مبلغ پرداختی",orderDeposit,KeyboardType.Number){orderDeposit=it};Field("توضیحات",orderNotes){orderNotes=it}
                        val total=orderLines.sumOf{it.total};val dep=orderDeposit.toLongOrNull()?:0L
                        Text("جمع کل: ${total.fa()} تومان • مانده: ${(total-dep).coerceAtLeast(0).fa()} تومان",fontWeight=FontWeight.Bold)
                    }
                    10->Column(verticalArrangement=Arrangement.spacedBy(8.dp)){Text(paymentOrder?.buyer.orEmpty(),fontWeight=FontWeight.Bold);Field("مبلغ پرداختی (تومان)",paymentAmount,KeyboardType.Number){paymentAmount=it}}
                    11->Column(Modifier.heightIn(max=520.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){Field("نام خریدار",editBuyerName){editBuyerName=it};Field("شماره تماس",editBuyerPhone,KeyboardType.Phone){editBuyerPhone=it};Field("مقدار",editOrderQty,KeyboardType.Decimal){editOrderQty=it};Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){FilterChip(selected=editOrderUnit=="کیلو",onClick={editOrderUnit="کیلو"},label={Text("کیلویی")});FilterChip(selected=editOrderUnit=="جعبه",onClick={editOrderUnit="جعبه"},label={Text("جعبه‌ای")})};Field("قیمت واحد (تومان)",editOrderPrice,KeyboardType.Number){editOrderPrice=it};Field("مجموع پرداخت‌شده (تومان)",editOrderPaid,KeyboardType.Number){editOrderPaid=it};Field("توضیحات",editOrderNotes){editOrderNotes=it};val q=editOrderQty.replace(',','.').toDoubleOrNull()?:0.0;val p=editOrderPrice.toLongOrNull()?:0L;val paid=editOrderPaid.toLongOrNull()?:0L;Text("کل: ${(q*p).toLong().fa()} • مانده: ${((q*p).toLong()-paid).coerceAtLeast(0).fa()} تومان",fontWeight=FontWeight.Bold)}
                    12->Text("سفارش ${deletingOrder?.buyer.orEmpty()} حذف شود؟ این کار فقط همین سفارش را حذف می‌کند.")
                    5->Text("محصول «${selected?.name.orEmpty()}» حذف شود؟ فروش‌های قبلی باقی می‌مانند.")
                    6->Column(verticalArrangement=Arrangement.spacedBy(8.dp)){Text(editingSale?.name.orEmpty(),fontWeight=FontWeight.Bold);Field("مقدار فروش",editQty,KeyboardType.Decimal){editQty=it};Field("قیمت واحد",editPrice,KeyboardType.Number){editPrice=it};Field("بهای خرید واحد",editCost,KeyboardType.Number){editCost=it}}
                    7->Column(verticalArrangement=Arrangement.spacedBy(8.dp)){Field("عنوان هزینه",editTitle){editTitle=it};Field("مبلغ هزینه",editAmount,KeyboardType.Number){editAmount=it}}
                    8->Text(if(resetTarget=="sales")"همه سوابق فروش پاک و آمار فروش صفر شود؟" else "همه هزینه‌ها پاک و آمار هزینه صفر شود؟")
                }
            },
            confirmButton={TextButton(onClick={
                when(dialog){
                    1,4->{
                        val a=price.toLongOrNull();val b=cost.toLongOrNull();val bp=boxPrice.toLongOrNull()?:0L;val bc=boxCost.toLongOrNull()?:0L;val ip=itemPrice.toLongOrNull()?:0L;val ic=itemCost.toLongOrNull()?:0L
                        if(name.isNotBlank()&&a!=null&&b!=null&&bp>=0&&bc>=0&&ip>=0&&ic>=0){
                            val old=selected;val item=Product(old?.id?:UUID.randomUUID().toString(),name.trim(),a,b,bp,bc,ip,ic,photoUri)
                            if(old==null)products.add(item) else {val index=products.indexOfFirst{it.id==old.id};if(index>=0)products[index]=item}
                            persist();dialog=0
                        }
                    }
                    2->{
                        val q=qty.replace(',','.').toDoubleOrNull();val p=selected
                        if(q!=null&&q>0&&p!=null){
                            val unitPrice=when(saleUnit){"کیلو"->p.price;"جعبه"->p.boxPrice;else->p.itemPrice}
                            val unitCost=when(saleUnit){"کیلو"->p.cost;"جعبه"->p.boxCost;else->p.itemCost}
                            if(unitPrice>0){sales.add(0,Sale(p.name,q,unitPrice,unitCost,saleUnit));persist();dialog=0}
                        }
                    }
                    3->{val a=amount.toLongOrNull();if(title.isNotBlank()&&a!=null&&a>0){expenses.add(0,Expense(title,a));persist();dialog=0}}
                    9->{val dep=orderDeposit.toLongOrNull();val total=orderLines.sumOf{it.total};val first=orderLines.firstOrNull()
                        if(buyerName.isNotBlank()&&first!=null&&orderLines.all{it.qty>0&&it.unitPrice>0}&&dep!=null&&dep>=0&&dep<=total){orders.add(0,BuyerOrder(buyer=buyerName.trim(),phone=buyerPhone.trim(),product=first.product,qty=first.qty,unit=first.unit,unitPrice=first.unitPrice,paid=dep,notes=orderNotes.trim(),items=orderLines.toList()));persist();dialog=0}
                    }
                    10->{val old=paymentOrder;val a=paymentAmount.toLongOrNull();if(old!=null&&a!=null&&a>0&&a<=old.debt){val i=orders.indexOfFirst{it.id==old.id};if(i>=0)orders[i]=old.copy(paid=old.paid+a);persist();dialog=0}}
                    11->{val old=editingOrder;val q=editOrderQty.replace(',','.').toDoubleOrNull();val p=editOrderPrice.toLongOrNull();val paid=editOrderPaid.toLongOrNull();if(old!=null&&editBuyerName.isNotBlank()&&q!=null&&q>0&&p!=null&&p>0&&paid!=null&&paid>=0&&(if(old.items.isEmpty())(q*p).toLong() else old.items.sumOf{it.total}-old.items.first().total+(q*p).toLong())>=paid){val i=orders.indexOfFirst{it.id==old.id};if(i>=0){val revised=if(old.items.isEmpty())emptyList() else old.items.mapIndexed{index,line->if(index==0)line.copy(qty=q,unit=editOrderUnit,unitPrice=p)else line};orders[i]=old.copy(buyer=editBuyerName.trim(),phone=editBuyerPhone.trim(),qty=q,unit=editOrderUnit,unitPrice=p,paid=paid,notes=editOrderNotes.trim(),items=revised)};persist();dialog=0}}
                    12->{deletingOrder?.let{target->orders.removeAll{it.id==target.id};persist()};dialog=0}
                    5->{selected?.let{p->products.removeAll{it.id==p.id};persist()};dialog=0}
                    6->{val old=editingSale;val q=editQty.replace(',','.').toDoubleOrNull();val p=editPrice.toLongOrNull();val co=editCost.toLongOrNull();if(old!=null&&q!=null&&q>0&&p!=null&&co!=null){val i=sales.indexOf(old);if(i>=0)sales[i]=old.copy(qty=q,price=p,cost=co);persist();dialog=0}}
                    7->{val old=editingExpense;val a=editAmount.toLongOrNull();if(old!=null&&editTitle.isNotBlank()&&a!=null&&a>0){val i=expenses.indexOf(old);if(i>=0)expenses[i]=old.copy(title=editTitle,amount=a);persist();dialog=0}}
                    8->{if(resetTarget=="sales")sales.clear() else expenses.clear();persist();dialog=0}
                }
            }){Text(if(dialog==5||dialog==12)"حذف کن" else "ذخیره")}},
            dismissButton={TextButton(onClick={dialog=0}){Text("انصراف")}}
        )
    }
}
@Composable private fun DateExplosionOverlay(onFinished: () -> Unit) {
    var progress by remember { mutableFloatStateOf(0f) }
    val animatedProgress by androidx.compose.animation.core.animateFloatAsState(
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 650),
        label = "dateBurst"
    )
    LaunchedEffect(Unit) {
        progress = 1f
        delay(1500)
        onFinished()
    }
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val radius = size.minDimension * 0.38f * animatedProgress
            for (i in 0 until 24) {
                val angle = (2.0 * Math.PI * i / 24.0).toFloat()
                val distance = radius * (0.55f + (i % 4) * 0.15f)
                val px = cx + kotlin.math.cos(angle) * distance
                val py = cy + kotlin.math.sin(angle) * distance
                val colors = listOf(Color(0xFFFFC857), Color(0xFF8BC34A), Color(0xFFB36B32), Color(0xFFFF7043))
                drawCircle(colors[i % colors.size], radius = 5.dp.toPx() * (1f - animatedProgress * 0.25f), center = Offset(px, py))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("🌴", fontSize = 82.sp)
            Text("انفجار خرماااا! 💥", fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF176B45))
        }
    }
}

@Composable private fun Metric(label:String,value:Long,unit:String="تومان"){
    Card(Modifier.fillMaxWidth().padding(vertical=5.dp),shape=RoundedCornerShape(16.dp)){
        Column(Modifier.padding(16.dp)){Text(label,color=Color.Gray);Text("${value.fa()} $unit",fontSize=22.sp,fontWeight=FontWeight.Bold,color=green)}
    }
}
@Composable private fun Field(label:String,value:String,keyboardType:KeyboardType=KeyboardType.Text,onChange:(String)->Unit){
    OutlinedTextField(value,onValueChange=onChange,label={Text(label)},modifier=Modifier.fillMaxWidth(),singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=keyboardType))
}


@Composable private fun SnakeGame(){
    val cols=12
    val rows=16
    var snake by remember { mutableStateOf(listOf(5 to 8,4 to 8,3 to 8)) }
    var food by remember { mutableStateOf(8 to 8) }
    var direction by remember { mutableStateOf(1 to 0) }
    var running by remember { mutableStateOf(true) }
    var gameOver by remember { mutableStateOf(false) }
    var score by remember { mutableIntStateOf(0) }
    fun restart(){
        snake=listOf(5 to 8,4 to 8,3 to 8)
        food=8 to 8
        direction=1 to 0
        score=0
        gameOver=false
        running=true
    }
    LaunchedEffect(running,direction,gameOver){
        while(running&&!gameOver){
            delay(300)
            val head=snake.first()
            val next=(head.first+direction.first) to (head.second+direction.second)
            val eating=next==food
            val body=if(eating)snake else snake.dropLast(1)
            if(next.first !in 0 until cols || next.second !in 0 until rows || next in body){
                gameOver=true
                running=false
            }else{
                snake=if(eating)listOf(next)+snake else listOf(next)+snake.dropLast(1)
                if(eating){
                    score+=1
                    var candidate:Int
                    do { candidate=(0 until cols*rows).random() } while ((candidate%cols to candidate/cols) in snake)
                    food=(candidate%cols) to (candidate/cols)
                }
            }
        }
    }
    Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)){
        Text("امتیاز: $score",fontWeight=FontWeight.Bold,color=green)
        androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().aspectRatio(0.75f).background(Color(0xFF101820))){
            val cw=size.width/cols
            val ch=size.height/rows
            for((x,y) in snake){
                drawRect(Color(0xFF55C878),topLeft=Offset(x*cw+1,y*ch+1),size=Size(cw-2,ch-2))
            }
            drawRect(Color(0xFFFF5252),topLeft=Offset(food.first*cw+1,food.second*ch+1),size=Size(cw-2,ch-2))
        }
        if(gameOver)Text("باختی! دوباره امتحان کن.",color=Color.Red,fontWeight=FontWeight.Bold)
        Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){
            IconButton(onClick={if(direction.second!=1)direction=0 to -1}){Icon(Icons.Default.KeyboardArrowUp,"بالا")}
        }
        Row(horizontalArrangement=Arrangement.spacedBy(20.dp),verticalAlignment=Alignment.CenterVertically){
            IconButton(onClick={if(direction.first!=1)direction=-1 to 0}){Icon(Icons.Default.KeyboardArrowLeft,"چپ")}
            IconButton(onClick={if(direction.first!=-1)direction=1 to 0}){Icon(Icons.Default.KeyboardArrowRight,"راست")}
        }
        Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){
            IconButton(onClick={if(direction.second!=-1)direction=0 to 1}){Icon(Icons.Default.KeyboardArrowDown,"پایین")}
        }
        Button(onClick={::restart},modifier=Modifier.fillMaxWidth()){Text("شروع دوباره")}
    }
}

@Composable private fun WheelOfFortune(){
    val prizes=listOf("🎁 جایزه ویژه! امروز شانس با توئه","🌴 یک خرمای طلایی نصیبت شد","😂 یک لبخند رایگان گرفتی","⭐ امتیاز خوش‌شانسی: ۱۰","🍀 دوباره تلاش کن، قهرمان!")
    var result by remember{mutableStateOf("برای چرخاندن گردونه دکمه را بزن!")}
    var spins by remember{mutableIntStateOf(0)}
    Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)){
        Box(Modifier.fillMaxWidth().height(150.dp),contentAlignment=Alignment.Center){
            Surface(shape=RoundedCornerShape(100.dp),color=Color(0xFFFFE6A6),modifier=Modifier.size(138.dp)){
                Box(contentAlignment=Alignment.Center){Text(if(spins==0)"🎰" else listOf("🎁","🌴","😂","⭐","🍀")[spins%5],fontSize=54.sp)}
            }
        }
        Text(result,textAlign=TextAlign.Center,fontWeight=FontWeight.Bold,color=green)
        Button(onClick={spins++;result=prizes.random()},modifier=Modifier.fillMaxWidth()){Text("بچرخون!")}
        Text("تعداد دفعات بازی: $spins",fontSize=12.sp,color=Color.Gray)
    }
}

@Composable private fun LuckyEgg(){
    val surprises=listOf("🎉 سورپرایز! امروز روز شانس توئه!","😂 یک جوک: چرا خرما هیچ‌وقت تنها نیست؟ چون همیشه هسته داره!","🌟 تو برنده‌ی لبخند امروز شدی!","🍬 یک آب‌نبات خیالی برای قهرمان!","🐣 جوجه‌ی شانس از تخم بیرون اومد!")
    var opened by remember{mutableStateOf(false)}
    var surprise by remember{mutableStateOf("")}
    Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)){
        Text(if(opened)"🐣" else "🥚",fontSize=76.sp)
        Text(if(opened)surprise else "روی تخم‌مرغ بزن و سورپرایزت رو کشف کن!",textAlign=TextAlign.Center,fontWeight=FontWeight.Bold,color=green)
        Button(onClick={opened=true;surprise=surprises.random()},modifier=Modifier.fillMaxWidth()){Text(if(opened)"یکی دیگه باز کن!" else "بازش کن!")}
    }
}
