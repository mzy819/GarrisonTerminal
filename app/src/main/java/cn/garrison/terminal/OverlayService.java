package cn.garrison.terminal;

import android.app.*;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import org.json.*;

public class OverlayService extends Service {
    public static final Session session = new Session();
    public static volatile boolean visible;
    private WindowManager wm;
    private WindowManager.LayoutParams params;
    private LinearLayout panel;
    private TextView status, toggle, hint;
    private boolean auto;
    private Session.State last;
    private boolean collapsed;
    private String planName = "未选择干员";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() { public void run() {
        if (!Settings.canDrawOverlays(OverlayService.this)) { stopSelf(); return; }
        if(last!=session.state()){last=session.state();changed();} refresh(); handler.postDelayed(this,1000);
    }};
    private final int mint=Color.rgb(185,245,212), muted=Color.rgb(154,175,175), bg=Color.rgb(15,25,28);
    @Override public IBinder onBind(Intent i) { return null; }
    @Override public void onCreate() {
        super.onCreate(); wm = (WindowManager)getSystemService(WINDOW_SERVICE);
        NotificationChannel c = new NotificationChannel("controls","悬浮控制",NotificationManager.IMPORTANCE_LOW);
        c.setDescription("显示控制演示状态，可随时暂停或关闭面板");
        getSystemService(NotificationManager.class).createNotificationChannel(c);
    }
    private Notification notification() {
        boolean running=session.state()==Session.State.RUNNING;
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent pause=PendingIntent.getService(this,1,new Intent(this,OverlayService.class).setAction(running?"pause":"start"),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent close=PendingIntent.getService(this,2,new Intent(this,OverlayService.class).setAction("close"),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        return new Notification.Builder(this,"controls").setSmallIcon(cn.garrison.terminal.R.drawable.ic_notification)
            .setContentTitle("卫戍终端 · " + stateName()).setContentText(auto?"商店自动控制 · "+TapService.note:"演示计时")
            .setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true)
            .addAction(new Notification.Action.Builder(null,running?"暂停":"开始",pause).build())
            .addAction(new Notification.Action.Builder(null,"关闭面板",close).build()).build();
    }
    @Override public int onStartCommand(Intent intent,int flags,int id) {
        if (intent == null || !Settings.canDrawOverlays(this)) { stopSelf(); return START_NOT_STICKY; }
        String action=intent.getAction();
        if ("close".equals(action)) { stopSelf(); return START_NOT_STICKY; }
        startForeground(7,notification());
        if (panel == null) { show(); handler.post(tick); }
        if ("start".equals(action)) startDemo();
        else if ("pause".equals(action)) pauseRun();
        else if ("stop".equals(action)) stopRun();
        refresh(); getSystemService(NotificationManager.class).notify(7,notification());
        return START_NOT_STICKY;
    }
    private void pauseRun(){session.pause(SystemClock.elapsedRealtime());if(auto&&TapService.instance!=null)TapService.instance.halt("已手动暂停");}
    private void stopRun(){session.stop();if(TapService.instance!=null)TapService.instance.reset();auto=false;TapService.note="";}
    private void startDemo() {
        if(session.state()==Session.State.RUNNING)return;
        if (session.state()==Session.State.STOPPED && !readPlan()) {
            Toast.makeText(this,"请先在应用内选择至少一名目标干员",Toast.LENGTH_LONG).show(); return;
        }
        try{
            JSONObject d=new JSONObject(getSharedPreferences("terminal",0).getString("data","{}"));
            auto=d.optBoolean("auto",false);
            if(auto){
                JSONArray ps=d.getJSONArray("plans");JSONObject plan=null;
                for(int i=0;i<ps.length();i++)if(ps.getJSONObject(i).getString("id").equals(d.getString("active")))plan=ps.getJSONObject(i);
                if(TapService.instance==null||!TapService.instance.begin(d,plan)){
                    Toast.makeText(this,TapService.note.isEmpty()?"请在设置中开启商店控制":TapService.note,Toast.LENGTH_LONG).show();return;
                }
            }
            session.start(SystemClock.elapsedRealtime());
        }catch(Exception e){Toast.makeText(this,"读取方案失败",Toast.LENGTH_LONG).show();}
    }
    private boolean readPlan() {
        try {
            JSONObject d=new JSONObject(getSharedPreferences("terminal",0).getString("data","{}"));
            JSONArray plans=d.getJSONArray("plans");
            for(int i=0;i<plans.length();i++) {
                JSONObject p=plans.getJSONObject(i);
                if (p.getString("id").equals(d.getString("active"))) {
                    JSONArray targets=p.getJSONArray("targets");
                    if(targets.length()==0) return false;
                    planName=p.getString("name")+" · "+targets.length()+" 名目标"; return true;
                }
            }
        } catch(Exception ignored) {}
        return false;
    }
    private int dp(float n) { return (int)(n*getResources().getDisplayMetrics().density+0.5f); }
    private GradientDrawable shape(int color,float radius) {
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));d.setStroke(dp(1),Color.rgb(48,70,69));return d;
    }
    private TextView text(String label,int size,int color) {
        TextView t=new TextView(this);t.setText(label);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);return t;
    }
    private TextView button(String label,boolean primary) {
        TextView t=text(label,13,primary?bg:mint);t.setGravity(Gravity.CENTER);t.setTypeface(null,Typeface.BOLD);t.setMinHeight(dp(46));
        t.setBackground(shape(primary?mint:Color.rgb(28,43,45),12));t.setContentDescription(label);return t;
    }
    private void show() {
        params=new WindowManager.LayoutParams(dp(244),WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);
        params.gravity=Gravity.TOP|Gravity.LEFT;
        params.x=getSharedPreferences("terminal",0).getInt("overlayX",dp(12));
        params.y=getSharedPreferences("terminal",0).getInt("overlayY",dp(120));
        render();
        try { wm.addView(panel,params); visible=true; panel.post(() -> clamp()); }
        catch(Exception e) { visible=false; stopSelf(); Toast.makeText(this,"无法显示悬浮窗，请检查系统权限",Toast.LENGTH_LONG).show(); }
    }
    private void render() {
        if(panel==null) panel=new LinearLayout(this); else panel.removeAllViews();
        panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(dp(12),dp(10),dp(12),dp(12));panel.setBackground(shape(bg,18));panel.setElevation(dp(8));
        if(collapsed) {
            TextView bubble=text(session.state()==Session.State.RUNNING?"Ⅱ":"G",22,mint);bubble.setGravity(Gravity.CENTER);bubble.setTypeface(null,Typeface.BOLD);
            bubble.setContentDescription("卫戍终端，拖动移动，轻点展开");
            panel.addView(bubble,new LinearLayout.LayoutParams(-1,dp(38)));drag(bubble,true);status=null;toggle=null;return;
        }
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title=text("◈  卫戍终端",14,mint);title.setTypeface(null,Typeface.BOLD);header.addView(title,new LinearLayout.LayoutParams(0,dp(44),1));drag(title,false);
        TextView fold=text("−",24,muted);fold.setGravity(Gravity.CENTER);fold.setContentDescription("收起悬浮面板");header.addView(fold,new LinearLayout.LayoutParams(dp(44),dp(44)));fold.setOnClickListener(v->collapse());
        TextView close=text("×",24,muted);close.setGravity(Gravity.CENTER);close.setContentDescription("关闭悬浮面板并停止");header.addView(close,new LinearLayout.LayoutParams(dp(44),dp(44)));close.setOnClickListener(v->stopSelf());panel.addView(header);
        status=text("",12,muted);status.setPadding(0,dp(6),0,dp(10));panel.addView(status);
        hint=text("请先选择模式",11,Color.rgb(225,190,131));panel.addView(hint);
        LinearLayout actions=new LinearLayout(this);actions.setPadding(0,dp(12),0,0);
        toggle=button("开始",true);LinearLayout.LayoutParams flex=new LinearLayout.LayoutParams(0,dp(46),1);flex.rightMargin=dp(8);actions.addView(toggle,flex);
        toggle.setOnClickListener(v->{if(session.state()==Session.State.RUNNING)pauseRun();else startDemo();changed();});
        TextView stop=button("停止",false);actions.addView(stop,new LinearLayout.LayoutParams(dp(64),dp(46)));stop.setOnClickListener(v->{stopRun();changed();});panel.addView(actions);refresh();
    }
    private void changed() { refresh();getSystemService(NotificationManager.class).notify(7,notification()); }
    private void collapse() { collapsed=!collapsed;params.width=dp(collapsed?64:244);render();clamp(); }
    private void drag(View handle,boolean tapExpand) {
        handle.setOnTouchListener(new View.OnTouchListener(){float sx,sy;int x,y;boolean moved;
            public boolean onTouch(View v,MotionEvent e) {
                if(e.getAction()==MotionEvent.ACTION_DOWN){sx=e.getRawX();sy=e.getRawY();x=params.x;y=params.y;moved=false;return true;}
                if(e.getAction()==MotionEvent.ACTION_MOVE){float dx=e.getRawX()-sx,dy=e.getRawY()-sy;if(Math.abs(dx)+Math.abs(dy)>dp(6)) moved=true;if(moved){params.x=x+(int)dx;params.y=y+(int)dy;clamp();}return true;}
                if(e.getAction()==MotionEvent.ACTION_UP){if(!moved&&tapExpand)collapse();else getSharedPreferences("terminal",0).edit().putInt("overlayX",params.x).putInt("overlayY",params.y).apply();v.performClick();return true;}return true;
            }
        });
    }
    private void clamp() {
        if(panel==null||!visible)return;
        android.util.DisplayMetrics m=new android.util.DisplayMetrics();wm.getDefaultDisplay().getMetrics(m);
        int height=panel.getHeight()>0?panel.getHeight():dp(collapsed?60:210);
        params.x=Math.max(0,Math.min(params.x,Math.max(0,m.widthPixels-params.width)));
        params.y=Math.max(0,Math.min(params.y,Math.max(0,m.heightPixels-height-dp(24))));
        try{wm.updateViewLayout(panel,params);}catch(Exception e){stopSelf();}
    }
    private String stateName(){return session.state()==Session.State.RUNNING?(auto?"自动抓牌中":"演示运行中"):session.state()==Session.State.PAUSED?"已暂停":"待命";}
    private void refresh(){
        if(hint!=null){
            boolean mode=auto;
            if(session.state()==Session.State.STOPPED)try{mode=new JSONObject(getSharedPreferences("terminal",0).getString("data","{}")).optBoolean("auto");}catch(Exception ignored){}
            hint.setText(mode?"自动 · "+(TapService.note.isEmpty()?"将在游戏内点击":TapService.note):"演示 · 仅计时");
        }
        if(status!=null){long seconds=session.elapsed(SystemClock.elapsedRealtime())/1000;status.setText(stateName()+"  ·  "+String.format(java.util.Locale.ROOT,"%02d:%02d",seconds/60,seconds%60)+"\n"+planName);}
        if(toggle!=null)toggle.setText(session.state()==Session.State.RUNNING?"Ⅱ  暂停":session.state()==Session.State.PAUSED?"▷  继续":"▷  开始");
        if(collapsed&&panel!=null&&panel.getChildCount()>0)((TextView)panel.getChildAt(0)).setText(session.state()==Session.State.RUNNING?"Ⅱ":"G");
    }
    @Override public void onConfigurationChanged(Configuration c){super.onConfigurationChanged(c);if(panel!=null)panel.post(()->clamp());}
    @Override public void onDestroy(){handler.removeCallbacks(tick);stopRun();visible=false;if(panel!=null){try{wm.removeView(panel);}catch(Exception ignored){}panel=null;}stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy();}
}
