package br.app.mare;
import android.app.*;
import android.os.Bundle;
import android.content.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.net.*;
import java.io.*;
import java.util.*;
import java.text.NumberFormat;
public class Home extends Activity implements SharedPreferences.OnSharedPreferenceChangeListener {
 LinearLayout panel; boolean busy;
 SharedPreferences events(){return getSharedPreferences("events",0);}
 void label(String s,int size){TextView v=new TextView(this);v.setTextSize(size);v.setPadding(0,12,0,12);v.setText(s);panel.addView(v);}
 void button(String s,Runnable click){Button v=new Button(this);v.setText(s);v.setOnClickListener(w->click.run());panel.addView(v);}
 protected void onCreate(Bundle b){super.onCreate(b);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);}
 protected void onResume(){super.onResume();events().registerOnSharedPreferenceChangeListener(this);draw();}
 protected void onPause(){events().unregisterOnSharedPreferenceChangeListener(this);super.onPause();}
 public void onSharedPreferenceChanged(SharedPreferences p,String key){draw();}
 void draw(){
 ScrollView page=new ScrollView(this);panel=new LinearLayout(this);panel.setOrientation(1);panel.setPadding(36,48,36,32);page.addView(panel);setContentView(page);
 label("Maré",32);label("Notificações do cartão",22);
 SharedPreferences prefs=getSharedPreferences("mare",0);boolean active=prefs.getBoolean("enabled",false);
 boolean allowed=getSystemService(NotificationManager.class).isNotificationListenerAccessGranted(new ComponentName(this,Listener.class));
 label(active&&allowed?"Captura Nubank ativada":"Captura desativada",16);
 label("O Maré registra o valor e o horário de novos avisos de compra e fatura do Nubank neste aparelho.",16);
 button(active&&allowed?"Pausar captura":"Ativar captura Nubank",()->{prefs.edit().putBoolean("enabled",!(active&&allowed)).apply();if(!allowed)startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));else draw();});
 button("Sincronizar registros com minha conta",()->{if(!busy)login();});
 ArrayList<String> list=new ArrayList<>();for(Object o:events().getAll().values())list.add((String)o);
 Collections.sort(list,(x,y)-> stamp(y).compareTo(stamp(x)));label("Histórico · "+list.size(),21);
 for(String s:list)try{JSONObject e=new JSONObject(s);label(e.getString("kind")+" · "+NumberFormat.getCurrencyInstance(new Locale("pt","BR")).format(e.getLong("amount_cents")/100d)+"\n"+java.text.DateFormat.getDateTimeInstance().format(Date.from(java.time.Instant.parse(stamp(s)))),16);}catch(Exception ignored){}
 }
 String stamp(String s){try{return new JSONObject(s).getString("observed_at");}catch(Exception e){return "";}}
 void login(){LinearLayout form=new LinearLayout(this);form.setOrientation(1);EditText email=new EditText(this),pass=new EditText(this);email.setHint("E-mail do Maré");email.setInputType(33);pass.setHint("Senha");pass.setInputType(129);form.addView(email);form.addView(pass);
 new AlertDialog.Builder(this).setTitle("Enviar histórico deste aparelho para sua conta Maré").setView(form).setNegativeButton("Cancelar",null).setPositiveButton("Sincronizar",(d,w)->sync(email.getText().toString().trim(),pass.getText().toString())).show();}
 void sync(String email,String password){busy=true;new Thread(()->{String status;try{String token=new JSONObject(post("/auth/v1/token?grant_type=password",new JSONObject().put("email",email).put("password",password).toString(),null)).getString("access_token");
 JSONArray rows=new JSONArray();for(Object o:events().getAll().values())rows.put(new JSONObject((String)o));if(rows.length()>0)post("/rest/v1/card_notification_records?on_conflict=user_id,event_id",rows.toString(),token);status="Histórico sincronizado.";}catch(Exception e){status="Falha ao sincronizar. Confira sua conta e a conexão.";}final String msg=status;runOnUiThread(()->{busy=false;Toast.makeText(this,msg,Toast.LENGTH_LONG).show();});}).start();}
 String post(String path,String json,String token)throws Exception{HttpURLConnection c=(HttpURLConnection)new URL("https://xsxyyoziteyyxerfkcjv.supabase.co"+path).openConnection();try{c.setConnectTimeout(15000);c.setReadTimeout(20000);c.setRequestMethod("POST");c.setRequestProperty("apikey","sb_publishable_oH0Rp4Mzi8pKfNHZ02eusg__9qZAckx");c.setRequestProperty("Content-Type","application/json");if(token!=null){c.setRequestProperty("Authorization","Bearer "+token);c.setRequestProperty("Prefer","resolution=ignore-duplicates,return=minimal");}c.setDoOutput(true);try(OutputStream out=c.getOutputStream()){out.write(json.getBytes("UTF-8"));}if(c.getResponseCode()/100!=2)throw new IOException();try(Scanner sc=new Scanner(c.getInputStream(),"UTF-8").useDelimiter("\\A")){return sc.hasNext()?sc.next():"";}}finally{c.disconnect();}}
}