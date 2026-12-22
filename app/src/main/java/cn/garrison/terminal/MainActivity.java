package cn.garrison.terminal;

import android.Manifest;
import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.webkit.*;
import android.widget.Toast;
import android.widget.FrameLayout;
import org.json.*;

public class MainActivity extends Activity {
    private WebView web;
    private boolean pendingOverlay;
    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        if (saved != null) pendingOverlay = saved.getBoolean("pendingOverlay");
        web = new WebView(this);
        web.setBackgroundColor(Color.rgb(11,16,19));
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setAllowFileAccess(false);
        web.getSettings().setAllowContentAccess(false);
        web.getSettings().setBlockNetworkLoads(true);
        web.getSettings().setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        web.addJavascriptInterface(new Bridge(), "Native");
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) { return true; }
        });
        FrameLayout container = new FrameLayout(this);
        container.addView(web,new FrameLayout.LayoutParams(-1,-1));
        setContentView(container);
        container.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(), insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets.consumeSystemWindowInsets();
        });
        web.loadUrl("file:///android_asset/index.html");
    }
    @Override protected void onSaveInstanceState(Bundle out) { out.putBoolean("pendingOverlay", pendingOverlay); super.onSaveInstanceState(out); }
    @Override protected void onResume() {
        super.onResume();
        if (pendingOverlay) { pendingOverlay = false; if (Settings.canDrawOverlays(this)) showOverlay(); }
        if (!Settings.canDrawOverlays(this) && OverlayService.visible) stopService(new Intent(this, OverlayService.class));
    }
    private void showOverlay() {
        try { startForegroundService(new Intent(this, OverlayService.class).setAction("show")); }
        catch (Exception e) { Toast.makeText(this,"悬浮面板启动失败，请检查系统权限后重试",Toast.LENGTH_LONG).show(); }
    }
    private void requestOverlay() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                && !getSharedPreferences("terminal",0).getBoolean("notificationAsked",false)) {
            getSharedPreferences("terminal",0).edit().putBoolean("notificationAsked",true).apply();
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 10);
            return;
        }
        requestOverlaySettings();
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results) {
        super.onRequestPermissionsResult(code,permissions,results);
        if (code == 10) requestOverlaySettings();
    }
    private void requestOverlaySettings() {
        if (Settings.canDrawOverlays(this)) { showOverlay(); return; }
        pendingOverlay = true;
        try { startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()))); }
        catch (Exception e) { pendingOverlay = false; Toast.makeText(this,"请在系统设置中允许卫戍终端显示悬浮窗",Toast.LENGTH_LONG).show(); }
    }
    @Override public void onBackPressed() { web.evaluateJavascript("window.handleBack && window.handleBack()", result -> { if (!"true".equals(result)) moveTaskToBack(true); }); }
    @Override protected void onDestroy() { if (web != null) { web.removeJavascriptInterface("Native"); web.destroy(); } super.onDestroy(); }
    public class Bridge {
        @JavascriptInterface public String load() { return getSharedPreferences("terminal",0).getString("data", ""); }
        @JavascriptInterface public boolean save(String raw) {
            try {
                if (raw.length()>500000) return false;
                JSONObject doc = new JSONObject(raw);
                if (doc.getInt("version") != 1 || doc.getJSONArray("plans").length() == 0) return false;
                return getSharedPreferences("terminal",0).edit().putString("data",doc.toString()).commit();
            } catch(Exception e) { return false; }
        }
        @JavascriptInterface public String status() {
            JSONObject o = new JSONObject();
            try {
                o.put("permission",Settings.canDrawOverlays(MainActivity.this));
                o.put("visible",OverlayService.visible);
                o.put("state",OverlayService.session.state().name().toLowerCase());
                o.put("elapsed",OverlayService.session.elapsed(SystemClock.elapsedRealtime()));
                o.put("ready",Build.VERSION.SDK_INT>=30 && TapService.instance!=null);o.put("note",TapService.note);
            } catch(JSONException ignored) {}
            return o.toString();
        }
        @JavascriptInterface public void access(){runOnUiThread(()->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));}
        @JavascriptInterface public void overlay() { runOnUiThread(() -> requestOverlay()); }
        @JavascriptInterface public void control(String action) {
            if (!action.equals("start") && !action.equals("pause") && !action.equals("stop") && !action.equals("close")) return;
            runOnUiThread(() -> {
                if (!OverlayService.visible) { Toast.makeText(MainActivity.this,"请先开启悬浮面板",Toast.LENGTH_SHORT).show(); return; }
                startService(new Intent(MainActivity.this,OverlayService.class).setAction(action));
            });
        }
    }
}
