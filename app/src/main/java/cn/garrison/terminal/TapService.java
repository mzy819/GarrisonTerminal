package cn.garrison.terminal;
import android.accessibilityservice.*;
import android.view.accessibility.*;
import android.graphics.*;
import android.os.*;
import android.view.Display;
import java.util.*;
import org.json.*;
public class TapService extends AccessibilityService {
 static TapService instance;
 static String note="";
 final Handler h=new Handler(Looper.getMainLooper());
 Buyer buyer; Shop shop; int generation;
 public void onAccessibilityEvent(AccessibilityEvent e){}
 protected void onServiceConnected(){instance=this;}
 public void onInterrupt(){halt("服务被中断");}
 public void onDestroy(){if(instance==this){halt("服务已关闭");instance=null;}super.onDestroy();}
 boolean game(){
  AccessibilityNodeInfo root=getRootInActiveWindow();
  if(root==null)return false;
  String pkg=String.valueOf(root.getPackageName());root.recycle();
  return pkg.equals("com.hypergryph.arknights")||pkg.equals("com.hypergryph.arknights.bilibili");
 }
 void halt(String why){
  generation++;h.removeCallbacksAndMessages(null);
  if(buyer!=null){note=why;OverlayService.session.pause(SystemClock.elapsedRealtime());}
 }
 void reset(){generation++;h.removeCallbacksAndMessages(null);buyer=null;note="";}
 boolean begin(JSONObject d,JSONObject p)throws Exception{
  if(Build.VERSION.SDK_INT<30)return false;
  if(buyer==null){
   shop=new Shop(getAssets().open("shop.bin"));
   Buyer b=new Buyer();b.reserve=p.getInt("reserve");b.limit=p.getBoolean("refresh")?p.getInt("maxRefresh"):0;
   JSONArray ops=d.getJSONArray("operators"),ts=p.getJSONArray("targets");
   for(int priority=1;priority<=3;priority++)for(int i=0;i<ts.length();i++){
    JSONObject t=ts.getJSONObject(i);if(t.getInt("priority")!=priority)continue;
    for(int j=0;j<ops.length();j++){
     JSONObject op=ops.getJSONObject(j);
     if(!t.getString("id").equals(op.getString("id")))continue;
     String n=op.getString("name");
     if(!Arrays.asList(Shop.names).contains(n)){note="暂不支持 "+n;return false;}
     b.wanted.put(n,t.getInt("quantity"));
    }
   }
   if(b.wanted.isEmpty())return false;
   buyer=b;
  }
  buyer.wait=0;buyer.previous="";note="正在检查商店";
  int g=++generation;h.postDelayed(()->capture(g),600);return true;
 }
 boolean live(int g){return generation==g&&buyer!=null&&OverlayService.session.state()==Session.State.RUNNING;}
 void capture(int g){
  if(!live(g))return;
  if(!game()){halt("请在明日方舟商店继续");return;}
  try{
   takeScreenshot(Display.DEFAULT_DISPLAY,getMainExecutor(),new TakeScreenshotCallback(){
    public void onFailure(int error){if(live(g))halt("截屏失败 "+error);}
    public void onSuccess(ScreenshotResult r){
     try(android.hardware.HardwareBuffer buf=r.getHardwareBuffer()){
      if(!live(g))return;
      int w=buf.getWidth(),height=buf.getHeight();
      if(Math.abs(w*576.0/height-1280)>3){halt("需 20∶9 横屏全屏商店");return;}
      Bitmap raw=Bitmap.wrapHardwareBuffer(buf,r.getColorSpace());
      Bitmap small=Bitmap.createScaledBitmap(raw,1280,576,true);
      Bitmap soft=small.copy(Bitmap.Config.ARGB_8888,false);
      int[] pixels=new int[1280*576];soft.getPixels(pixels,0,1280,0,0,1280,576);
      soft.recycle();if(small!=raw)small.recycle();raw.recycle();
      Shop.Screen t=shop.scan(pixels);
      int a=buyer.next(t);
      if(a==-2){halt(buyer.reason);return;}
      note=t.valid?(t.reward?"免费三选一":"资金 "+t.cash+" · 已刷新 "+buyer.refreshes):"等待商店画面";
      if(a>=0){
       if(!game()||!live(g)){halt("已离开游戏");return;}
       Path path=new Path();path.moveTo((a==3?1218:808+130*a)*w/1280f,(a==3?367:513)*height/576f);
       GestureDescription gesture=new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(path,0,55)).build();
       if(!dispatchGesture(gesture,null,null)){halt("点击失败");return;}
      }
      h.postDelayed(()->capture(g),a<0?480:buyer.phase==2?1650:800);
     }catch(Exception ex){if(live(g))halt("画面分析失败");}
    }
   });
  }catch(Exception e){halt("请检查无障碍权限");}
 }
}
