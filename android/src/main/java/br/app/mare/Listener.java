package br.app.mare;
import android.service.notification.*;
import android.app.Notification;
import android.os.Bundle;
import android.content.*;
import java.util.*;
import java.util.regex.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import org.json.*;

public class Listener extends NotificationListenerService {
 static final Pattern currency=Pattern.compile("R\\$\\s*([\\d.]+,\\d{2})(?!\\d)");
 public void onNotificationPosted(StatusBarNotification item) {
  if(!"com.nu.production".equals(item.getPackageName()) || !getSharedPreferences("mare",0).getBoolean("enabled",false)) return;
  Notification n=item.getNotification();
  if((n.flags & Notification.FLAG_GROUP_SUMMARY)!=0) return;
  Bundle b=n.extras; if(b==null)return;
  CharSequence body=b.getCharSequence(Notification.EXTRA_BIG_TEXT);
  if(body==null)body=b.getCharSequence(Notification.EXTRA_TEXT);
  String msg=(b.getCharSequence(Notification.EXTRA_TITLE,"")+" "+(body==null?"":body)).toLowerCase(new Locale("pt","BR"));
  if(msg.matches("(?s).*(senha|código|token|negad|recusad|cancelad|estorn|tentativa|não reconhece|limite disponível|compra não).*"))return;
  String kind=msg.contains("compra")?"Compra":msg.contains("fatura")?"Fatura":null;
  if(kind==null)return;
  Matcher m=currency.matcher(msg);if(!m.find())return;String amount=m.group(1);if(m.find())return;
  try {
   long cents=new BigDecimal(amount.replace(".","").replace(",",".")).movePointRight(2).longValueExact();if(cents<=0)return;
   long time=n.when>0?n.when:item.getPostTime();
   String id=UUID.nameUUIDFromBytes((item.getKey()+"|"+time+"|"+msg).getBytes(StandardCharsets.UTF_8)).toString();
   JSONObject record=new JSONObject().put("event_id",id).put("bank","Nubank").put("kind",kind).put("amount_cents",cents).put("observed_at",java.time.Instant.ofEpochMilli(time).toString());
   getSharedPreferences("events",0).edit().putString(id,record.toString()).apply();
  } catch(Exception ignored){}
 }
}