package br.app.mare;
import org.json.*;
import android.content.*;
import android.net.Uri;
import androidx.security.crypto.*;
import java.io.*;
import java.net.*;
import java.util.*;

final class Cloud {
 static final String ROOT="https://xsxyyoziteyyxerfkcjv.supabase.co";
 static final String KEY="sb_publishable_oH0Rp4Mzi8pKfNHZ02eusg__9qZAckx";
 final SharedPreferences prefs; String token="",uid="";
 Cloud(Context ctx)throws Exception{
 MasterKey mk=new MasterKey.Builder(ctx).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build();
 prefs=EncryptedSharedPreferences.create(ctx,"session_v1",mk,EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM);}
 String request(String method,String path,String body,String prefer)throws Exception{
 HttpURLConnection c=(HttpURLConnection)new URL(ROOT+path).openConnection();
 try{c.setRequestMethod(method);c.setConnectTimeout(12000);c.setReadTimeout(20000);
 c.setRequestProperty("apikey",KEY);if(!token.isEmpty())c.setRequestProperty("Authorization","Bearer "+token);
 if(prefer!=null)c.setRequestProperty("Prefer",prefer);
 if(body!=null){c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");try(OutputStream out=c.getOutputStream()){out.write(body.getBytes("UTF-8"));}}
 int status=c.getResponseCode();if(status>=300)throw new IOException(status==400||status==401?"Confira o login ou entre novamente.":status==409?"Os dados mudaram. Atualize o painel.":"Falha na operação ("+status+").");
 try(Scanner scan=new Scanner(c.getInputStream(),"UTF-8").useDelimiter("\\A")){return scan.hasNext()?scan.next():"";}}finally{c.disconnect();}}
 void auth(String grant,JSONObject credentials)throws Exception{JSONObject r=new JSONObject(request("POST","/auth/v1/token?grant_type="+grant,credentials.toString(),null));token=r.getString("access_token");uid=r.getJSONObject("user").getString("id");prefs.edit().putString("refresh",r.getString("refresh_token")).commit();}
 void refresh()throws Exception{auth("refresh_token",new JSONObject().put("refresh_token",prefs.getString("refresh","")));}
 void logout(){token="";uid="";prefs.edit().clear().commit();}
 JSONObject load()throws Exception{JSONArray rows=new JSONArray(request("GET","/rest/v1/personal_finance?user_id=eq."+uid+"&select=data",null,null));return rows.length()==0?new JSONObject():rows.getJSONObject(0).getJSONObject("data");}
 void upload(String path,String mime,byte[] bytes)throws Exception{HttpURLConnection c=(HttpURLConnection)new URL(ROOT+"/storage/v1/object/finance-documents/"+Uri.encode(path,"/")).openConnection();try{c.setConnectTimeout(15000);c.setReadTimeout(30000);c.setRequestMethod("POST");c.setRequestProperty("apikey",KEY);c.setRequestProperty("Authorization","Bearer "+token);c.setRequestProperty("Content-Type",mime);c.setDoOutput(true);c.setFixedLengthStreamingMode(bytes.length);try(OutputStream out=c.getOutputStream()){out.write(bytes);}if(c.getResponseCode()/100!=2)throw new IOException("Falha no envio do comprovante.");}finally{c.disconnect();}}
 void save(JSONObject data)throws Exception{request("POST","/rest/v1/personal_finance?on_conflict=user_id",new JSONObject().put("user_id",uid).put("data",data).toString(),"resolution=merge-duplicates");}
}