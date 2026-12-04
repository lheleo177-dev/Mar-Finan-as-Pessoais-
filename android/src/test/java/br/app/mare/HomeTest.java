package br.app.mare;
import android.widget.*;import android.view.*;import org.junit.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.Config;import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=32) public class HomeTest {
 View find(View v,String s){if(v instanceof TextView && s.contentEquals(((TextView)v).getText()))return v;if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){View x=find(g.getChildAt(i),s);if(x!=null)return x;}}return null;}
 @Test public void demoInvoicePayment()throws Exception{Home h=Robolectric.buildActivity(Home.class).setup().get();find(h.root,"Explorar demonstração").performClick();
 org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
assertTrue("Demo opened",h.demo);((com.google.android.material.bottomnavigation.BottomNavigationView)h.root.getChildAt(h.root.getChildCount()-1)).setSelectedItemId(2);View name=find(h.body,"Cartão de exemplo");assertNotNull("Invoice visible",name);((View)name.getParent()).performClick();
 org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog().getButton(-1).performClick();
 org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
assertTrue("Payment persisted",h.list("bills").getJSONObject(0).getBoolean("paid"));}}
