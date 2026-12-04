package br.app.mare;
import android.app.*;
import android.os.*;
import android.content.*;
import android.provider.Settings;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.text.NumberFormat;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import androidx.core.view.*;
import androidx.core.graphics.Insets;

public class Home extends Activity {
 static final int BG=0xff081e23,PANEL=0xff123239,WHITE=0xffecfaf4,MINT=0xff72e5c4,MUTED=0xffacc8c4;
 static final String[] TABS={"Resumo","Faturas","Receitas","Patrimônio"};
 final Locale br=new Locale("pt","BR");
 final java.util.concurrent.ExecutorService worker=java.util.concurrent.Executors.newSingleThreadExecutor();
 Cloud cloud; JSONObject data=new JSONObject(); boolean demo,busy; int tab=0; YearMonth month=YearMonth.now();
 LinearLayout root,body; ScrollView scroll;
 interface Task{void run() throws Exception;}
 @Override public void onCreate(Bundle b){super.onCreate(b);login();try{cloud=new Cloud(this);if(cloud.prefs.contains("refresh"))job(()->{cloud.refresh();data=cloud.load();},this::draw);}catch(Exception e){notice("Não foi possível abrir a sessão segura.");}}
 void notice(String msg){Toast.makeText(this,msg,Toast.LENGTH_LONG).show();}
 void job(Task task,Runnable done){if(busy)return;busy=true;ProgressBar bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setIndeterminate(true);root.addView(bar,0);worker.execute(()->{try{task.run();runOnUiThread(()->{busy=false;if(bar.getParent()!=null)((ViewGroup)bar.getParent()).removeView(bar);done.run();});}catch(Exception ex){runOnUiThread(()->{busy=false;if(bar.getParent()!=null)((ViewGroup)bar.getParent()).removeView(bar);new AlertDialog.Builder(this).setTitle("Não foi possível concluir").setMessage(ex.getMessage()).setPositiveButton("Fechar",null).show();});}});}
 int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 LinearLayout box(boolean horizontal){LinearLayout l=new LinearLayout(this);l.setOrientation(horizontal?0:1);return l;}
 void pad(View v,int n){v.setPadding(dp(n),dp(n),dp(n),dp(n));}
 void surface(View v,int c,int radius){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(radius));v.setBackground(d);}
 TextView text(LinearLayout parent,String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextColor(color);t.setTextSize(size);if(bold)t.setTypeface(Typeface.create("sans-serif-medium",0));parent.addView(t);return t;}
 void gap(LinearLayout p,int size){p.addView(new View(this),1,dp(size));}
 Button button(LinearLayout p,String s,Runnable action,boolean accent){Button b=new Button(this);b.setAllCaps(false);b.setText(s);b.setTextColor(accent?BG:MINT);surface(b,accent?MINT:PANEL,14);b.setOnClickListener(v->{if(!busy)action.run();});p.addView(b);return b;}
 LinearLayout card(LinearLayout p){gap(p,10);LinearLayout c=box(false);pad(c,18);surface(c,PANEL,20);p.addView(c);return c;}
 void page(){root=box(false);root.setBackgroundColor(BG);setContentView(root);ViewCompat.setOnApplyWindowInsetsListener(root,(v,i)->{Insets a=i.getInsets(WindowInsetsCompat.Type.systemBars()|WindowInsetsCompat.Type.ime());v.setPadding(a.left,a.top,a.right,a.bottom);return i;});scroll=new ScrollView(this);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));body=box(false);pad(body,20);scroll.addView(body);}
 void brand(){LinearLayout r=box(true);r.setGravity(Gravity.CENTER_VERTICAL);body.addView(r);ImageView icon=new ImageView(this);icon.setImageResource(R.drawable.mare);r.addView(icon,dp(46),dp(46));text(r,"  maré.",28,WHITE,true);}
 EditText field(LinearLayout p,String hint,String value,int type){EditText e=new EditText(this);e.setSingleLine(true);e.setInputType(type);e.setHint(hint);e.setText(value);e.setTextColor(WHITE);e.setHintTextColor(MUTED);p.addView(e);return e;}
 void login(){page();gap(body,36);brand();gap(body,36);text(body,"Acessar minha conta",32,WHITE,true);gap(body,8);text(body,"Use o mesmo e-mail e senha do site.",16,MUTED,false);LinearLayout c=card(body);EditText mail=field(c,"E-mail","",33),pass=field(c,"Senha","",129);gap(c,18);
 button(c,"Entrar",()->{String m=mail.getText().toString().trim(),p=pass.getText().toString();job(()->{cloud.auth("password",new JSONObject().put("email",m).put("password",p));data=cloud.load();demo=false;},this::draw);},true);gap(body,14);button(body,"Explorar demonstração",()->{demo=true;month=YearMonth.now();data=new JSONObject();try{data.put("bills",new JSONArray().put(new JSONObject().put("id","sample").put("name","Cartão de exemplo").put("category","Cartão").put("due",month+"-15").put("amount",320).put("paid",false)));}catch(Exception ignored){}draw();},false);}
 JSONArray list(String key){JSONArray a=data.optJSONArray(key);return a==null?new JSONArray():a;}
 String money(double v){return NumberFormat.getCurrencyInstance(br).format(v);}
 boolean reserve(JSONObject a){return Arrays.asList("reserve","crypto").contains(a.optString("type"))||a.optString("name").toLowerCase(br).contains("caixinha");}
 List<JSONObject> items(String key){List<JSONObject> result=new ArrayList<>();JSONArray a=list(key);for(int i=0;i<a.length();i++){JSONObject e=a.optJSONObject(i);if(e!=null&&(key.equals("assets")||e.optString(key.equals("income")?"date":"due").startsWith(month.toString())))result.add(e);}result.sort(Comparator.comparing(e->e.optString("due",e.optString("date"))));return result;}
 String date(String iso){try{return LocalDate.parse(iso).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));}catch(Exception e){return iso;}}

 void divide(LinearLayout column){
  View line=new View(this);line.setBackgroundColor(0x337ba9a2);column.addView(line,-1,dp(1));
 }
 void weight(View view){view.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));}
 void toolsMenu(){
  String[] labels={"Notificações do cartão","Atualizar painel",demo?"Sair da demonstração":"Sair da conta"};
  new AlertDialog.Builder(this).setTitle("Minha conta").setItems(labels,(d,index)->{
   if(index==0)alerts();else if(index==1)reload();else{if(!demo)cloud.logout();demo=false;data=new JSONObject();tab=0;login();}
  }).show();
 }
 void period(){
  new DatePickerDialog(this,(v,y,m,d)->{month=YearMonth.of(y,m+1);draw();},month.getYear(),month.getMonthValue()-1,1).show();
 }
 void balanceCard(double cash,double reserve){
  FrameLayout frame=new FrameLayout(this);
  surface(frame,0xffc5eee0,22);frame.setClipToOutline(true);body.addView(frame);
  View engraving=new View(this){
   final android.graphics.Paint pen=new android.graphics.Paint(1);
   protected void onDraw(android.graphics.Canvas canvas){
    pen.setColor(0x30588976);pen.setStyle(android.graphics.Paint.Style.STROKE);pen.setStrokeWidth(dp(1));
    for(int i=0;i<18;i++){
     android.graphics.Path wave=new android.graphics.Path();float x=getWidth()-dp(99)+dp(i*4);
     wave.moveTo(x,-dp(30));wave.cubicTo(x+dp(60),dp(55),x-dp(66),dp(105),x+dp(20),getHeight()+dp(18));canvas.drawPath(wave,pen);
    }
   }
  };frame.addView(engraving,new FrameLayout.LayoutParams(-1,-1));
  LinearLayout content=box(false);pad(content,22);frame.addView(content);
  text(content,"Saldo disponível",15,0xff24584e,true);
  TextView amount=text(content,money(cash),36,0xff103f38,true);amount.setLetterSpacing(-0.04f);
  gap(content,20);divide(content);gap(content,12);
  text(content,"Em reserva",13,0xff24584e,false);text(content,money(reserve),21,0xff103f38,true);
 }
 void meter(double paid,double due){
  LinearLayout c=card(body);text(c,"Faturas do mês",19,WHITE,true);gap(c,14);
  LinearLayout pair=box(true);c.addView(pair);
  for(int i=0;i<2;i++){LinearLayout group=box(false);pair.addView(group);weight(group);
   text(group,i==0?"A pagar":"Pago",14,MUTED,false);text(group,money(i==0?due:paid),20,i==0?0xffffd299:MINT,true);}
  gap(c,16);ProgressBar bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
  bar.setMax(1000);bar.setProgress(paid+due>0?(int)Math.round(1000*paid/(paid+due)):0);
  bar.setProgressTintList(android.content.res.ColorStateList.valueOf(MINT));bar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff45605c));
  bar.setContentDescription("Proporção paga das faturas do mês");c.addView(bar,-1,dp(8));
 }
 void entryRow(LinearLayout group,String key,JSONObject e){
  boolean bill=key.equals("bills"),asset=key.equals("assets"),paid=e.optBoolean("paid");
  LinearLayout row=box(true);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(0,dp(15),0,dp(15));group.addView(row);
  LinearLayout copy=box(false);row.addView(copy);weight(copy);
  text(copy,e.optString("name"),16,WHITE,true);
  String detail=bill?(paid?"Paga":"Pendente")+" · "+date(e.optString("due")):asset?(reserve(e)?"Reserva":"Disponível"):date(e.optString("date"));
  text(copy,detail,13,bill&&!paid?0xffebc99a:MUTED,false);
  TextView value=text(row,money(e.optDouble(asset?"value":"amount",0)),17,asset||!bill?MINT:WHITE,true);value.setPadding(dp(8),0,0,0);
  View.OnClickListener open=v->{if(!busy)details(key,e);};row.setOnClickListener(open);copy.setOnClickListener(open);
 }
 void draw(){
  page();LinearLayout header=box(true);header.setGravity(Gravity.CENTER_VERTICAL);body.addView(header);
  LinearLayout logo=box(true);header.addView(logo);weight(logo);logo.setGravity(Gravity.CENTER_VERTICAL);
  ImageView mark=new ImageView(this);mark.setImageResource(R.drawable.mare);logo.addView(mark,dp(38),dp(38));text(logo,"  maré.",24,WHITE,true);
  button(header,"Conta",this::toolsMenu,false);gap(body,22);
  text(body,demo?"Demonstração · "+month.format(DateTimeFormatter.ofPattern("MMMM yyyy",br)):month.format(DateTimeFormatter.ofPattern("MMMM yyyy",br)),14,MINT,true);
  TextView heading=text(body,TABS[tab],34,WHITE,true);heading.setLetterSpacing(-0.035f);gap(body,16);
  if(tab==0){
   double cash=0,res=0,due=0,paid=0;
   for(JSONObject item:items("assets")){if(reserve(item))res+=item.optDouble("value",0);else cash+=item.optDouble("value",0);}
   List<JSONObject> pending=new ArrayList<>();
   for(JSONObject item:items("bills")){if(item.optBoolean("paid"))paid+=item.optDouble("amount",0);else{due+=item.optDouble("amount",0);pending.add(item);}}
   balanceCard(cash,res);meter(paid,due);gap(body,22);text(body,"Vencimentos pendentes",20,WHITE,true);
   LinearLayout list=card(body);if(pending.isEmpty())text(list,"Nenhuma fatura pendente neste mês.",15,MUTED,false);
   for(int i=0;i<Math.min(3,pending.size());i++){if(i>0)divide(list);entryRow(list,"bills",pending.get(i));}
  }else{
   String key=tab==1?"bills":tab==2?"income":"assets";List<JSONObject> entries=items(key);double sum=0;
   for(JSONObject item:entries)sum+=item.optDouble(tab==3?"value":"amount",0);
   LinearLayout summary=card(body);text(summary,tab==3?"Patrimônio total":tab==2?"Receitas do mês":"Total das faturas",14,MUTED,false);text(summary,money(sum),30,WHITE,true);
   gap(body,14);LinearLayout actions=box(true);body.addView(actions);Button add=button(actions,tab==1?"+ Nova fatura":tab==2?"+ Receita":"+ Saldo",()->edit(key,null),true);weight(add);
   if(tab<3){actions.addView(new View(this),dp(8),1);button(actions,"Alterar mês",this::period,false);}
   gap(body,20);text(body,tab==3?"Saldos cadastrados":"Lançamentos",20,WHITE,true);LinearLayout ledger=card(body);
   if(entries.isEmpty())text(ledger,"Nenhum registro neste período.",16,MUTED,false);
   for(int i=0;i<entries.size();i++){if(i>0)divide(ledger);entryRow(ledger,key,entries.get(i));}
  }
 BottomNavigationView nav=new BottomNavigationView(this);nav.setBackgroundColor(PANEL);int[] icons={R.drawable.nav_summary,R.drawable.nav_bills,R.drawable.nav_income,R.drawable.nav_assets};for(int i=0;i<4;i++)nav.getMenu().add(0,i+1,i,TABS[i]).setIcon(icons[i]);nav.setLabelVisibilityMode(1);android.content.res.ColorStateList tint=new android.content.res.ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{MINT,MUTED});nav.setItemIconTintList(tint);nav.setItemTextColor(tint);nav.setSelectedItemId(tab+1);nav.setOnItemSelectedListener(item->{if(!busy){tab=item.getItemId()-1;draw();}return true;});root.addView(nav);}
 void reload(){if(!demo)job(()->{cloud.refresh();data=cloud.load();},this::draw);else draw();}
 void details(String key,JSONObject e){StringBuilder msg=new StringBuilder(money(e.optDouble(key.equals("assets")?"value":"amount",0)));
 JSONObject info=e.optJSONObject("invoiceDetails");JSONArray tx=info==null?null:info.optJSONArray("transactions");if(tx!=null)for(int i=0;i<tx.length();i++){JSONObject t=tx.optJSONObject(i);if(t!=null)msg.append("\n").append(t.optString("date")).append(" · ").append(t.optString("description")).append(" · ").append(money(t.optDouble("amount",0)));}
 LinearLayout sheet=box(false);pad(sheet,16);sheet.setBackgroundColor(PANEL);text(sheet,msg.toString(),16,WHITE,false);if(key.equals("bills")&&!demo){button(sheet,"Comprovantes",()->documents(e),false);} ScrollView viewport=new ScrollView(this);viewport.addView(sheet); AlertDialog.Builder d=new AlertDialog.Builder(this).setTitle(e.optString("name")).setView(viewport).setNegativeButton("Fechar",null).setNeutralButton("Editar",(a,b)->edit(key,e));
 if(key.equals("bills")&&!e.optBoolean("paid"))d.setPositiveButton("Fatura paga",(a,b)->{try{JSONObject v=new JSONObject(e.toString()).put("paid",true);write(key,v);}catch(Exception ignored){}});d.show();}
 String attachId;
 void documents(JSONObject bill){
 String id=bill.optString("id");JSONObject docs=data.optJSONObject("documents");JSONArray a=docs==null?null:docs.optJSONArray(id);ArrayList<String> names=new ArrayList<>();if(a!=null)for(int i=0;i<a.length();i++)names.add(a.optJSONObject(i).optString("name","Documento"));
 new AlertDialog.Builder(this).setTitle("Comprovantes").setItems(names.toArray(new String[0]),(d,i)->{String path=a.optJSONObject(i).optString("path");if(path.isEmpty()){notice("Anexo disponível apenas no dispositivo original.");return;}String[] link={""};job(()->{cloud.refresh();String signed=new JSONObject(cloud.request("POST","/storage/v1/object/sign/finance-documents/"+android.net.Uri.encode(path,"/"),"{\"expiresIn\":120}",null)).getString("signedURL");link[0]=Cloud.ROOT+"/storage/v1"+signed;},()->startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(link[0]))));}).setPositiveButton("Anexar",(d,w)->{attachId=id;startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),41);}).setNegativeButton("Fechar",null).show();}
 @Override protected void onActivityResult(int code,int result,Intent intent){super.onActivityResult(code,result,intent);if(code!=41||result!=RESULT_OK||intent==null||attachId==null)return;final String id=attachId;android.net.Uri uri=intent.getData();if(uri==null)return;job(()->{cloud.refresh();String name="Documento";try(android.database.Cursor c=getContentResolver().query(uri,new String[]{android.provider.OpenableColumns.DISPLAY_NAME},null,null,null)){if(c!=null&&c.moveToFirst())name=c.getString(0);}String mime=getContentResolver().getType(uri);if(mime==null)mime="application/octet-stream";String path=cloud.uid+"/"+id+"/"+UUID.randomUUID()+"-"+name.replaceAll("[^a-zA-Z0-9._-]","_");byte[] bytes;try(java.io.InputStream in=getContentResolver().openInputStream(uri);java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream()){byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1){if(out.size()+n>8388608)throw new java.io.IOException("Cada anexo pode ter até 8 MB.");out.write(buf,0,n);}bytes=out.toByteArray();}cloud.upload(path,mime,bytes);JSONObject copy=cloud.load(),docs=copy.optJSONObject("documents");if(docs==null){docs=new JSONObject();copy.put("documents",docs);}JSONArray list=docs.optJSONArray(id);if(list==null){list=new JSONArray();docs.put(id,list);}list.put(new JSONObject().put("path",path).put("name",name).put("size",bytes.length).put("type",mime));cloud.save(copy);data=cloud.load();},()->{draw();notice("Comprovante anexado.");});}
 void edit(String key,JSONObject original){boolean asset=key.equals("assets"),bill=key.equals("bills");LinearLayout form=box(false);pad(form,18);form.setBackgroundColor(PANEL);
 EditText name=field(form,"Nome",original==null?"":original.optString("name"),1),value=field(form,"Valor em reais",original==null?"":original.optString(asset?"value":"amount"),8194);
 String dateKey=bill?"due":"date";Button day=new Button(this);String initial=original==null?month.atDay(Math.min(LocalDate.now().getDayOfMonth(),month.lengthOfMonth())).toString():original.optString(dateKey);day.setText(initial);if(!asset){form.addView(day);day.setOnClickListener(v->{LocalDate d=LocalDate.parse(day.getText());new DatePickerDialog(this,(p,y,m,n)->day.setText(LocalDate.of(y,m+1,n).toString()),d.getYear(),d.getMonthValue()-1,d.getDayOfMonth()).show();});}
 Spinner repeat=new Spinner(this);if(bill&&original==null){repeat.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"Somente esta fatura","Mensal","Anual"}));form.addView(repeat);}
 String[] types=asset?new String[]{"Conta","Reserva","Investimento","Bitcoin"}:bill?new String[]{"Cartão","Casa","Serviços","Saúde","Transporte","Outros"}:new String[]{"Salário","Freelance","Investimentos","Outros"};String[] codes=asset?new String[]{"cash","reserve","investment","crypto"}:types;Spinner spin=new Spinner(this);spin.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,types));form.addView(spin);if(original!=null)spin.setSelection(Math.max(0,Arrays.asList(codes).indexOf(original.optString(asset?"type":bill?"category":"kind"))));EditText quantity=asset?field(form,"Quantidade de BTC (se aplicável)",original==null?"":original.optString("quantity",""),8194):null;
 AlertDialog d=new AlertDialog.Builder(this).setTitle(original==null?"Novo registro":"Editar registro").setView(form).setNegativeButton("Cancelar",null).setPositiveButton("Salvar",null).create();d.show();d.getButton(-1).setOnClickListener(b->{try{JSONObject v=original==null?new JSONObject().put("id",UUID.randomUUID().toString()):new JSONObject(original.toString());double amount=Double.parseDouble(value.getText().toString().replace(',','.'));String title=name.getText().toString().trim();if(title.isEmpty()||amount<0||(!asset&&amount==0))throw new Exception();v.put("name",title).put(asset?"value":"amount",amount).put(asset?"type":bill?"category":"kind",codes[spin.getSelectedItemPosition()]);if(!asset)v.put(dateKey,day.getText().toString());if(asset&&v.optString("type").equals("crypto"))v.put("quantity",Double.parseDouble(quantity.getText().toString().replace(',','.')));if(bill&&original==null)v.put("paid",false).put("recurrence",new String[]{"once","monthly","yearly"}[repeat.getSelectedItemPosition()]).put("recurrenceGroup",v.getString("id"));d.dismiss();write(key,v);}catch(Exception ex){notice("Confira o nome, o valor e a quantidade informada.");}});}
 void write(String key,JSONObject entry){try{JSONObject copy=new JSONObject(data.toString());JSONArray a=copy.optJSONArray(key);if(a==null){a=new JSONArray();copy.put(key,a);}int i=0;while(i<a.length()&&!entry.optString("id").equals(a.getJSONObject(i).optString("id")))i++;boolean fresh=i==a.length();a.put(i,entry);if(fresh&&key.equals("bills")){String rec=entry.optString("recurrence");int count=rec.equals("monthly")?11:rec.equals("yearly")?1:0;for(int n=1;n<=count;n++){LocalDate base=LocalDate.parse(entry.getString("due"));a.put(new JSONObject(entry.toString()).put("id",UUID.randomUUID().toString()).put("due",(rec.equals("monthly")?base.plusMonths(n):base.plusYears(n)).toString()));}}if(demo){data=copy;draw();return;}job(()->{cloud.refresh();cloud.save(copy);data=cloud.load();},this::draw);}catch(Exception ex){notice("Falha ao preparar o registro.");}}
 void alerts(){if(demo){notice("Entre na conta para usar a captura.");return;}SharedPreferences prefs=getSharedPreferences("mare",0),events=getSharedPreferences("events",0);boolean allowed=getSystemService(NotificationManager.class).isNotificationListenerAccessGranted(new ComponentName(this,Listener.class)),active=prefs.getBoolean("enabled",false)&&allowed;
 new AlertDialog.Builder(this).setTitle("Notificações Nubank").setMessage((active?"Captura ativa":"Captura pausada")+" · "+events.getAll().size()+" registros no aparelho").setPositiveButton(active?"Pausar":"Ativar",(d,w)->{prefs.edit().putBoolean("enabled",!active).apply();if(!active&&!allowed)startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));}).setNeutralButton("Sincronizar",(d,w)->job(()->{cloud.refresh();JSONArray rows=new JSONArray();for(Object o:events.getAll().values())rows.put(new JSONObject((String)o).put("user_id",cloud.uid));if(rows.length()>0)cloud.request("POST","/rest/v1/card_notification_records?on_conflict=user_id,event_id",rows.toString(),"resolution=ignore-duplicates");},()->notice("Registros sincronizados."))).setNegativeButton("Fechar",null).show();}
}