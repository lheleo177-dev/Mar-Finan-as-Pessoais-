package br.app.mare;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import org.json.*;

public class Home extends Activity {
 private static final String SITE="https://financiaa-revista4.vercel.app";
 private WebView dashboard;
 private ValueCallback<Uri[]> selectedFiles;
 private boolean trusted(Uri uri) {
  return uri!=null && SITE.equals(uri.getScheme()+"://"+uri.getEncodedAuthority());
 }
 @Override public void onCreate(Bundle state) {
  super.onCreate(state);
  getWindow().setStatusBarColor(0xff061f23);
  getWindow().setNavigationBarColor(0xff061f23);
  LinearLayout layout=new LinearLayout(this);
  layout.setOrientation(LinearLayout.VERTICAL);
  dashboard=new WebView(this);
  layout.addView(dashboard,new LinearLayout.LayoutParams(-1,0,1));
  Button capture=new Button(this);
  capture.setText("Notificações do cartão");
  capture.setAllCaps(false);capture.setTextColor(0xff88f2d6);capture.setBackgroundColor(0xff061f23);
  capture.setOnClickListener(v->notificationMenu());
  layout.addView(capture);setContentView(layout);
  WebSettings settings=dashboard.getSettings();
  settings.setJavaScriptEnabled(true);settings.setDomStorageEnabled(true);
  settings.setAllowFileAccess(false);settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
  dashboard.setWebViewClient(new WebViewClient(){
   @Override public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest req){
    Uri uri=req.getUrl();
    if(trusted(uri))return false;
    if(req.isForMainFrame() && req.hasGesture() && "https".equals(uri.getScheme()))external(uri);
    return true;
   }
   @Override public void onReceivedError(WebView v,WebResourceRequest req,WebResourceError err){
    if(req.isForMainFrame())new AlertDialog.Builder(Home.this).setMessage("O painel precisa de conexão com a internet.").setPositiveButton("Tentar novamente",(d,w)->dashboard.loadUrl(SITE)).setNegativeButton("Fechar",null).show();
   }
  });
  dashboard.setWebChromeClient(new WebChromeClient(){
   @Override public boolean onShowFileChooser(WebView view,ValueCallback<Uri[]> cb,FileChooserParams params){
    if(selectedFiles!=null)selectedFiles.onReceiveValue(null);
    selectedFiles=cb;Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
    i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,params.getMode()==FileChooserParams.MODE_OPEN_MULTIPLE);
    try{startActivityForResult(i,11);}catch(ActivityNotFoundException ex){cb.onReceiveValue(null);selectedFiles=null;}
    return true;
   }
  });
  dashboard.setDownloadListener((url,ua,desc,mime,size)->{Uri uri=Uri.parse(url);if("https".equals(uri.getScheme()))external(uri);});
  dashboard.loadUrl(SITE);
 }
 private void external(Uri uri){try{startActivity(new Intent(Intent.ACTION_VIEW,uri));}catch(ActivityNotFoundException ignored){}}
 @Override protected void onActivityResult(int code,int result,Intent i){
  super.onActivityResult(code,result,i);
  if(code!=11 || selectedFiles==null)return;
  java.util.ArrayList<Uri> files=new java.util.ArrayList<>();
  if(result==RESULT_OK && i!=null){
   if(i.getClipData()!=null)for(int n=0;n<i.getClipData().getItemCount();n++)files.add(i.getClipData().getItemAt(n).getUri());
   else if(i.getData()!=null)files.add(i.getData());
  }
  selectedFiles.onReceiveValue(files.isEmpty()?null:files.toArray(new Uri[0]));selectedFiles=null;
 }
 private void notificationMenu(){
  SharedPreferences prefs=getSharedPreferences("mare",0);
  boolean allowed=getSystemService(NotificationManager.class).isNotificationListenerAccessGranted(new ComponentName(this,Listener.class));
  boolean active=prefs.getBoolean("enabled",false)&&allowed;
  new AlertDialog.Builder(this).setTitle("Notificações do cartão")
   .setMessage((active?"Captura do Nubank ativa.":"Captura do Nubank pausada.")+" Registros locais: "+getSharedPreferences("events",0).getAll().size())
   .setPositiveButton(active?"Pausar":"Ativar",(dialog,w)->{prefs.edit().putBoolean("enabled",!active).apply();if(!active&&!allowed)startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));})
   .setNeutralButton("Sincronizar", (dialog,w)->sync())
   .setNegativeButton("Fechar",null).show();
 }
 private void sync(){
  if(dashboard.getUrl()==null||!trusted(Uri.parse(dashboard.getUrl())))return;
  JSONArray records=new JSONArray();
  try{for(Object raw:getSharedPreferences("events",0).getAll().values())records.put(new JSONObject((String)raw));}
  catch(JSONException ex){Toast.makeText(this,"Falha ao ler os registros.",Toast.LENGTH_LONG).show();return;}
  // Only invoke the dashboard on its own origin, with user confirmation for the destination account.
  dashboard.evaluateJavascript("if(location.origin==='"+SITE+"'){(async()=>{if(typeof currentUser==='undefined'||!currentUser){alert('Entre na sua conta Maré para sincronizar.');return}const rows="+records+";if(!rows.length){alert('Nenhum registro neste aparelho.');return}if(!confirm('Enviar '+rows.length+' registros para '+currentUser.email+'?'))return;const {error}=await supabaseClient.from('card_notification_records').upsert(rows.map(r=>({...r,user_id:currentUser.id})),{onConflict:'user_id,event_id',ignoreDuplicates:true});alert(error?'Falha ao sincronizar.':'Histórico sincronizado. Consulte Minhas faturas → Registros do Android.');})().catch(()=>alert('Falha na conexão.'))}",null);
 }
 @Override public void onBackPressed(){if(dashboard.canGoBack())dashboard.goBack();else super.onBackPressed();}
}