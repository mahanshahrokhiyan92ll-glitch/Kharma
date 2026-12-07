package com.kharma.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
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
private data class Product(val id:String=UUID.randomUUID().toString(),val name:String,val price:Long,val cost:Long,val boxPrice:Long=0,val boxCost:Long=0,val imageUri:String="")
private data class Sale(val name:String,val qty:Double,val price:Long,val cost:Long,val unit:String="کیلو",val time:Long=System.currentTimeMillis(),val customer:String="") {
    val total=(qty*price).toLong()
    val profit=total-(qty*cost).toLong()
}
private data class Expense(val title:String,val amount:Long,val time:Long=System.currentTimeMillis())

class MainActivity:ComponentActivity(){
    override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent{Kharma(this)}}
}
private fun Long.fa()=NumberFormat.getNumberInstance(Locale("fa","IR")).format(this)

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun Kharma(activity:ComponentActivity){
    val prefs=activity.getSharedPreferences("kharma",0)
    val products=remember{mutableStateListOf<Product>().apply{
        try{val a=JSONArray(prefs.getString("p","[]"));for(i in 0 until a.length()){
            val o=a.getJSONObject(i)
            add(Product(o.getString("id"),o.getString("name"),o.getLong("price"),o.getLong("cost"),o.optLong("boxPrice",0),o.optLong("boxCost",0),o.optString("imageUri","")))
        }}catch(_:Exception){}
    }}
    val sales=remember{mutableStateListOf<Sale>().apply{
        try{val a=JSONArray(prefs.getString("s","[]"));for(i in 0 until a.length()){
            val o=a.getJSONObject(i);add(Sale(o.getString("name"),o.getDouble("qty"),o.getLong("price"),o.getLong("cost"),o.optString("unit","کیلو"),o.getLong("time"),o.optString("customer","")))
        }}catch(_:Exception){}
    }}
    val expenses=remember{mutableStateListOf<Expense>().apply{
        try{val a=JSONArray(prefs.getString("e","[]"));for(i in 0 until a.length()){
            val o=a.getJSONObject(i);add(Expense(o.getString("title"),o.getLong("amount"),o.getLong("time")))
        }}catch(_:Exception){}
    }}
    fun persist(){
        val p=JSONArray();products.forEach{p.put(JSONObject().put("id",it.id).put("name",it.name).put("price",it.price).put("cost",it.cost).put("boxPrice",it.boxPrice).put("boxCost",it.boxCost).put("imageUri",it.imageUri))}
        val s=JSONArray();sales.forEach{s.put(JSONObject().put("name",it.name).put("qty",it.qty).put("price",it.price).put("cost",it.cost).put("unit",it.unit).put("time",it.time).put("customer",it.customer))}
        val e=JSONArray();expenses.forEach{e.put(JSONObject().put("title",it.title).put("amount",it.amount).put("time",it.time))}
        prefs.edit().putString("p",p.toString()).putString("s",s.toString()).putString("e",e.toString()).apply()
    }
    var tab by remember{mutableIntStateOf(0)}
    var dialog by remember{mutableIntStateOf(0)}
    var name by remember{mutableStateOf("")};var price by remember{mutableStateOf("")};var cost by remember{mutableStateOf("")}
    var boxPrice by remember{mutableStateOf("")};var boxCost by remember{mutableStateOf("")};var photoUri by remember{mutableStateOf("")}
    var qty by remember{mutableStateOf("1")};var saleUnit by remember{mutableStateOf("کیلو")}
    var customer by remember{mutableStateOf("")}
    data class OrderDraft(val productId:String,val qty:String="1",val unit:String="کیلو")
    val orderLines=remember{mutableStateListOf<OrderDraft>()}
    fun startOrder(){customer="";orderLines.clear();products.firstOrNull()?.let{orderLines.add(OrderDraft(it.id))};dialog=2}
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
    val photoPicker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri:Uri?->
        if(uri!=null){try{activity.contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)}catch(_:Exception){};photoUri=uri.toString()}
    }
    fun newProduct(){selected=null;name="";price="";cost="";boxPrice="";boxCost="";photoUri="";dialog=1}
    fun editProduct(p:Product){selected=p;name=p.name;price=p.price.toString();cost=p.cost.toString();boxPrice=if(p.boxPrice>0)p.boxPrice.toString() else "";boxCost=if(p.boxCost>0)p.boxCost.toString() else "";photoUri=p.imageUri;dialog=4}
    val revenue=sales.sumOf{it.total}
    val profit=sales.sumOf{it.profit}-expenses.sumOf{it.amount}

    MaterialTheme(colorScheme=lightColorScheme(primary=green,background=cream,surface=Color.White)){
        Scaffold(containerColor=cream,topBar={
            CenterAlignedTopAppBar(title={Text("خرما",fontWeight=FontWeight.Bold,color=green)},navigationIcon={Icon(Icons.Default.Spa,null,tint=green)})
        },bottomBar={
            NavigationBar(containerColor=Color.White){
                listOf("خانه","محصولات","سفارش‌ها","هزینه","گزارش").forEachIndexed{i,label->
                    NavigationBarItem(selected=tab==i,onClick={tab=i},icon={Icon(listOf(Icons.Default.Home,Icons.Default.Inventory2,Icons.Default.PointOfSale,Icons.Default.Receipt,Icons.Default.Assessment)[i],null)},label={Text(label,fontSize=10.sp)})
                }
            }
        }){pad->
            Column(Modifier.fillMaxSize().padding(pad).padding(16.dp)){
                when(tab){
                    0->{
                        Text("خوش آمدی 🌴",fontSize=24.sp,fontWeight=FontWeight.Bold);Text("خلاصه کسب‌وکار",color=Color.Gray)
                        Spacer(Modifier.height(16.dp));Metric("مجموع فروش",revenue);Metric("سود خالص",profit);Metric("تعداد محصولات",products.size.toLong());Metric("تعداد فروش‌ها",sales.size.toLong())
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
                                        Column(Modifier.weight(1f)){Text(p.name,fontWeight=FontWeight.Bold);Text("کیلویی: ${p.price.fa()} تومان",fontSize=12.sp,color=Color.Gray);if(p.boxPrice>0)Text("جعبه‌ای: ${p.boxPrice.fa()} تومان",fontSize=12.sp,color=Color.Gray)}
                                        IconButton(onClick={editProduct(p)}){Icon(Icons.Default.Edit,"ویرایش",tint=green)}
                                        IconButton(onClick={selected=p;dialog=5}){Icon(Icons.Default.Delete,"حذف",tint=Color.Red)}
                                    }
                                }
                            }
                        }
                    }
                    2->{
                        Row(verticalAlignment=Alignment.CenterVertically){Text("سفارش‌ها",fontSize=22.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f));Button(onClick={startOrder()},enabled=products.isNotEmpty()){Icon(Icons.Default.Add,null);Text("ثبت سفارش")}}
                        Spacer(Modifier.height(10.dp))
                        if(products.isEmpty())Text("اول از بخش محصولات، یک محصول اضافه کن.")
                        else if(sales.isEmpty())Text("هنوز سفارشی ثبت نشده است.")
                        else LazyColumn(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(9.dp)){
                            val groups=sales.groupBy{it.time to it.customer}.entries.sortedByDescending{it.key.first}
                            items(groups,key={it.key.first.toString()+it.key.second}){entry->
                                Card(shape=RoundedCornerShape(16.dp)){
                                    Column(Modifier.fillMaxWidth().padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                                        Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(entry.key.second.ifBlank{"مشتری بدون نام"},fontWeight=FontWeight.Bold,fontSize=16.sp);Text("سفارش • ${entry.value.size} قلم",fontSize=11.sp,color=Color.Gray)};Text("${entry.value.sumOf{it.total}.fa()} تومان",fontWeight=FontWeight.Bold,color=green)}
                                        entry.value.forEach{line->
                                            Row(verticalAlignment=Alignment.CenterVertically){Text(line.name,Modifier.weight(1f),fontSize=13.sp);Text("${line.qty} ${line.unit}  •  ${line.total.fa()} تومان",fontSize=12.sp)}
                                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End){TextButton(onClick={editingSale=line;editQty=line.qty.toString();editPrice=line.price.toString();editCost=line.cost.toString();dialog=6}){Icon(Icons.Default.Edit,null);Text("ویرایش قلم")}}
                                        }
                                    }
                                }
                            }
                        }
                    }
                    3->{
                        Row(verticalAlignment=Alignment.CenterVertically){Text("هزینه‌ها",fontSize=22.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f));Button(onClick={title="";amount="";dialog=3}){Icon(Icons.Default.Add,null);Text("ثبت هزینه")}}
                        LazyColumn{items(expenses){e->
                            Row(Modifier.fillMaxWidth().padding(8.dp),verticalAlignment=Alignment.CenterVertically){
                                Text("${e.title} • ${e.amount.fa()} تومان",Modifier.weight(1f))
                                IconButton(onClick={editingExpense=e;editTitle=e.title;editAmount=e.amount.toString();dialog=7}){Icon(Icons.Default.Edit,"ویرایش")}
                            }
                        }}
                    }
                    4->{
                        Text("گزارش مالی",fontSize=22.sp,fontWeight=FontWeight.Bold);Metric("کل فروش",revenue)
                        Metric("بهای تمام‌شده",sales.sumOf{(it.qty*it.cost).toLong()})
                        Metric("هزینه‌ها",expenses.sumOf{it.amount});Metric("سود خالص",profit)
                        Text("سود خالص = فروش − بهای خرید کالا − هزینه‌ها",color=Color.Gray,fontSize=12.sp)
                        Spacer(Modifier.height(10.dp))
                        Text("سوابق فروش و هزینه",fontWeight=FontWeight.Bold)
                        LazyColumn(Modifier.weight(1f,fill=false)){
                            items(sales){sale->Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text("${sale.name} • ${sale.total.fa()} تومان",Modifier.weight(1f),fontSize=12.sp);IconButton(onClick={editingSale=sale;editQty=sale.qty.toString();editPrice=sale.price.toString();editCost=sale.cost.toString();dialog=6}){Icon(Icons.Default.Edit,"ویرایش")}}}
                            items(expenses){expense->Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text("${expense.title} • ${expense.amount.fa()} تومان",Modifier.weight(1f),fontSize=12.sp);IconButton(onClick={editingExpense=expense;editTitle=expense.title;editAmount=expense.amount.toString();dialog=7}){Icon(Icons.Default.Edit,"ویرایش")}}}
                        }
                        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                            OutlinedButton(onClick={resetTarget="sales";dialog=8},modifier=Modifier.weight(1f)){Text("ریست فروش")}
                            OutlinedButton(onClick={resetTarget="expenses";dialog=8},modifier=Modifier.weight(1f)){Text("ریست هزینه‌ها")}
                        }
                    }
                }
            }
        }
        if(dialog!=0)AlertDialog(
            onDismissRequest={dialog=0},
            title={Text(when(dialog){1->"افزودن محصول";2->"ثبت سفارش";3->"ثبت هزینه";4->"ویرایش محصول";6->"ویرایش فروش";7->"ویرایش هزینه";8->"تأیید ریست";else->"حذف محصول"})},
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
                    }
                    2->Column(Modifier.heightIn(max=560.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(9.dp)){
                        Field("نام مشتری",customer){customer=it}
                        Text("اقلام سفارش",fontWeight=FontWeight.Bold)
                        orderLines.forEachIndexed{index,line->
                            val product=products.firstOrNull{it.id==line.productId}
                            Card(shape=RoundedCornerShape(12.dp)){
                                Column(Modifier.fillMaxWidth().padding(9.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
                                    var menuOpen by remember(index){mutableStateOf(false)}
                                    Row(verticalAlignment=Alignment.CenterVertically){Box(Modifier.weight(1f)){
                                        OutlinedButton(onClick={menuOpen=true},modifier=Modifier.fillMaxWidth()) {Text(product?.name?: "انتخاب نوع خرما")}
                                        DropdownMenu(expanded=menuOpen,onDismissRequest={menuOpen=false}){products.forEach{p->DropdownMenuItem(text={Text(p.name)},onClick={orderLines[index]=line.copy(productId=p.id);menuOpen=false})}}
                                    };IconButton(onClick={if(orderLines.size>1)orderLines.removeAt(index)}){Icon(Icons.Default.Delete,"حذف قلم",tint=Color.Red)}}
                                    Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){
                                        FilterChip(selected=line.unit=="کیلو",onClick={orderLines[index]=line.copy(unit="کیلو")},label={Text("کیلویی")})
                                        FilterChip(selected=line.unit=="جعبه",onClick={orderLines[index]=line.copy(unit="جعبه")},label={Text("جعبه‌ای")})
                                    }
                                    Field("مقدار (${line.unit})",line.qty,KeyboardType.Decimal){v->orderLines[index]=line.copy(qty=v)}
                                    product?.let{p->val unitPrice=if(line.unit=="کیلو")p.price else p.boxPrice;Text("قیمت واحد: ${unitPrice.fa()} تومان",fontSize=12.sp,color=green);if(unitPrice<=0)Text("قیمت این نوع فروش را در بخش محصولات تعیین کن.",fontSize=11.sp,color=Color.Red)}
                                }
                            }
                        }
                        OutlinedButton(onClick={products.firstOrNull()?.let{orderLines.add(OrderDraft(it.id))}},modifier=Modifier.fillMaxWidth()){Icon(Icons.Default.Add,null);Text("افزودن نوع خرمای دیگر")}
                        val draftTotal=orderLines.sumOf{d->val p=products.firstOrNull{it.id==d.productId};val q=d.qty.replace(',','.').toDoubleOrNull()?:0.0;((if(d.unit=="کیلو")p?.price else p?.boxPrice)?:0L).let{(it*q).toLong()}}
                        Text("جمع کل سفارش: ${draftTotal.fa()} تومان",fontWeight=FontWeight.Bold,color=green)
                    }
                    3->Column(verticalArrangement=Arrangement.spacedBy(8.dp)){Field("عنوان هزینه",title){title=it};Field("مبلغ (تومان)",amount,KeyboardType.Number){amount=it}}
                    5->Text("محصول «${selected?.name.orEmpty()}» حذف شود؟ فروش‌های قبلی باقی می‌مانند.")
                    6->Column(verticalArrangement=Arrangement.spacedBy(8.dp)){Text(editingSale?.name.orEmpty(),fontWeight=FontWeight.Bold);Field("مقدار فروش",editQty,KeyboardType.Decimal){editQty=it};Field("قیمت واحد",editPrice,KeyboardType.Number){editPrice=it};Field("بهای خرید واحد",editCost,KeyboardType.Number){editCost=it}}
                    7->Column(verticalArrangement=Arrangement.spacedBy(8.dp)){Field("عنوان هزینه",editTitle){editTitle=it};Field("مبلغ هزینه",editAmount,KeyboardType.Number){editAmount=it}}
                    8->Text(if(resetTarget=="sales")"همه سوابق فروش پاک و آمار فروش صفر شود؟" else "همه هزینه‌ها پاک و آمار هزینه صفر شود؟")
                }
            },
            confirmButton={TextButton(onClick={
                when(dialog){
                    1,4->{
                        val a=price.toLongOrNull();val b=cost.toLongOrNull();val bp=boxPrice.toLongOrNull()?:0L;val bc=boxCost.toLongOrNull()?:0L
                        if(name.isNotBlank()&&a!=null&&b!=null&&bp>=0&&bc>=0){
                            val old=selected;val item=Product(old?.id?:UUID.randomUUID().toString(),name.trim(),a,b,bp,bc,photoUri)
                            if(old==null)products.add(item) else {val index=products.indexOfFirst{it.id==old.id};if(index>=0)products[index]=item}
                            persist();dialog=0
                        }
                    }
                    2->{
                        val now=System.currentTimeMillis()
                        val valid=orderLines.mapNotNull{d->val p=products.firstOrNull{it.id==d.productId};val q=d.qty.replace(',','.').toDoubleOrNull();if(p==null||q==null||q<=0)null else{val unitPrice=if(d.unit=="کیلو")p.price else p.boxPrice;val unitCost=if(d.unit=="کیلو")p.cost else p.boxCost;if(unitPrice<=0)null else Sale(p.name,q,unitPrice,unitCost,d.unit,now,customer.trim())}}
                        if(customer.isNotBlank()&&valid.isNotEmpty()&&valid.size==orderLines.size){sales.addAll(0,valid);persist();dialog=0}
                    }
                    3->{val a=amount.toLongOrNull();if(title.isNotBlank()&&a!=null&&a>0){expenses.add(0,Expense(title,a));persist();dialog=0}}
                    5->{selected?.let{p->products.removeAll{it.id==p.id};persist()};dialog=0}
                    6->{val old=editingSale;val q=editQty.replace(',','.').toDoubleOrNull();val p=editPrice.toLongOrNull();val co=editCost.toLongOrNull();if(old!=null&&q!=null&&q>0&&p!=null&&co!=null){val i=sales.indexOf(old);if(i>=0)sales[i]=old.copy(qty=q,price=p,cost=co);persist();dialog=0}}
                    7->{val old=editingExpense;val a=editAmount.toLongOrNull();if(old!=null&&editTitle.isNotBlank()&&a!=null&&a>0){val i=expenses.indexOf(old);if(i>=0)expenses[i]=old.copy(title=editTitle,amount=a);persist();dialog=0}}
                    8->{if(resetTarget=="sales")sales.clear() else expenses.clear();persist();dialog=0}
                }
            }){Text(if(dialog==5)"حذف کن" else "ذخیره")}},
            dismissButton={TextButton(onClick={dialog=0}){Text("انصراف")}}
        )
    }
}
@Composable private fun Metric(label:String,value:Long){
    Card(Modifier.fillMaxWidth().padding(vertical=5.dp),shape=RoundedCornerShape(16.dp)){
        Column(Modifier.padding(16.dp)){Text(label,color=Color.Gray);Text("${value.fa()} تومان",fontSize=22.sp,fontWeight=FontWeight.Bold,color=green)}
    }
}
@Composable private fun Field(label:String,value:String,keyboardType:KeyboardType=KeyboardType.Text,onChange:(String)->Unit){
    OutlinedTextField(value,onValueChange=onChange,label={Text(label)},modifier=Modifier.fillMaxWidth(),singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=keyboardType))
}
