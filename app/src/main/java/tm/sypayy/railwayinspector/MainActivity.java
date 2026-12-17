package tm.sypayy.railwayinspector;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.net.http.SslError;
import android.os.Bundle;
import android.view.View;
import android.webkit.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Locale;

/** Passive public-search diagnostics. No additional network requests or JavaScript injection. */
public final class MainActivity extends Activity {
    private static final String HOME = "https://railway.gov.tm/";
    private static final int MAX_EVENTS = 250;
    private final ArrayDeque<String> events = new ArrayDeque<>();
    private WebView web;
    private TextView count, logText;
    private ScrollView logPanel;
    private volatile boolean recording = false;
    private boolean destroyed;
    private int dp(int n) { return (int)(n * getResources().getDisplayMetrics().density + .5f); }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(17,25,37));
        TextView title = label("RAILWAY API INSPECTOR  ·  0.1.0", 17);
        title.setPadding(dp(12),dp(10),dp(12),dp(6)); root.addView(title);
        TextView hint = label("Diňe açyk reýs gözlegi. Giriş, OTP, şahsy maglumat we töleg ýazga alynmaýar.", 12);
        hint.setPadding(dp(12),0,dp(12),dp(8)); root.addView(hint);
        LinearLayout bar = new LinearLayout(this); root.addView(bar);
        addButton(bar,"Baş sahypa", () -> web.loadUrl(HOME));
        addButton(bar,"Yza", () -> { if (web.canGoBack()) web.goBack(); });
        addButton(bar,"Log", () -> logPanel.setVisibility(logPanel.getVisibility()==View.VISIBLE ? View.GONE : View.VISIBLE));
        LinearLayout bar2 = new LinearLayout(this); root.addView(bar2);
        Button record = addButton(bar2,"Ýazga başla", () -> {});
        record.setOnClickListener(v -> {
            recording = !recording;
            record.setText(recording ? "Ýazgyny duruz" : "Ýazga başla");
            render();
        });
        addButton(bar2,"Arassala", () -> { events.clear(); render(); });
        addButton(bar2,"Paýlaş", this::share);
        count = label("0 ýazgy · ýazgy öçük",12); count.setPadding(dp(12),dp(4),dp(12),dp(4)); root.addView(count);
        web = new WebView(this);
        WebView.setWebContentsDebuggingEnabled(false);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false); s.setAllowContentAccess(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest r) {
                return r.isForMainFrame() && !SafeRequest.allowedSite(r.getUrl().toString());
            }
            @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest r) {
                if (recording) {
                    String safe = SafeRequest.summarize(r.getMethod(),r.getUrl().toString());
                    if (safe != null) appendAsync("REQUEST · " + safe);
                }
                return null; // Normal WebView TLS and original request handling.
            }
            @Override public void onReceivedHttpError(WebView view, WebResourceRequest r, WebResourceResponse response) {
                if (recording) {
                    String safe = SafeRequest.summarize(r.getMethod(),r.getUrl().toString());
                    if (safe != null) appendAsync("HTTP " + response.getStatusCode() + " · " + safe);
                }
            }
            @Override public void onReceivedError(WebView view, WebResourceRequest r, WebResourceError error) {
                if (recording) {
                    String safe = SafeRequest.summarize(r.getMethod(),r.getUrl().toString());
                    if (safe != null) appendAsync("NETWORK ERROR " + error.getErrorCode() + " · " + safe);
                }
            }
            @Override public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
                handler.cancel();
                if (recording) appendAsync("TLS ERROR · Connection cancelled");
            }
        });
        root.addView(web,new LinearLayout.LayoutParams(-1,0,1));
        logPanel = new ScrollView(this); logPanel.setBackgroundColor(Color.rgb(28,39,52));
        logText = label("Ýazgy ýok.",12); logText.setTextIsSelectable(true); logText.setPadding(dp(10),dp(8),dp(10),dp(8));
        logPanel.addView(logText); root.addView(logPanel,new LinearLayout.LayoutParams(-1,dp(165)));
        logPanel.setVisibility(View.GONE);
        LinearLayout notes = new LinearLayout(this); root.addView(notes);
        addButton(notes,"Reýs tapyldy", () -> addNote("USER · Reýs tapyldy"));
        addButton(notes,"Wagon açyldy", () -> addNote("USER · Wagon açyldy"));
        addButton(notes,"Detail ýalňyş", () -> addNote("USER · Detail ýalňyş (sebäbi tassyklanmady)"));
        setContentView(root); web.loadUrl(HOME);
    }
    private TextView label(String text,int size) {
        TextView v = new TextView(this); v.setText(text); v.setTextSize(size); v.setTextColor(Color.WHITE); return v;
    }
    private Button addButton(LinearLayout row,String text,Runnable action) {
        Button b = new Button(this); b.setText(text); b.setTextSize(11); b.setAllCaps(false); b.setOnClickListener(v -> action.run());
        row.addView(b,new LinearLayout.LayoutParams(0,-2,1)); return b;
    }
    private void appendAsync(String line) {
        runOnUiThread(() -> { if (!destroyed && recording) append(line); });
    }
    private void addNote(String line) {
        if (recording) append(line); else Toast.makeText(this,"Ilki ýazga başla.",Toast.LENGTH_SHORT).show();
    }
    private void append(String line) {
        if (events.size() >= MAX_EVENTS) events.removeFirst();
        String time = new SimpleDateFormat("HH:mm:ss.SSS",Locale.ROOT).format(new Date());
        events.addLast(time + " · " + line); render();
    }
    private String report() { return "Railway API Inspector 0.1.0\nPublic GET metadata only; HTTP 2xx/body not observed.\n" + android.text.TextUtils.join("\n",events); }
    private void render() {
        count.setText(events.size()+" ýazgy · "+(recording?"ýazgy işjeň":"ýazgy öçük"));
        logText.setText(events.isEmpty()?"Ýazgy ýok.":report());
        if (logPanel.getVisibility()==View.VISIBLE) logPanel.post(() -> logPanel.fullScroll(View.FOCUS_DOWN));
    }
    private void share() {
        if (events.isEmpty()) { Toast.makeText(this,"Ýazgy ýok.",Toast.LENGTH_SHORT).show(); return; }
        String snapshot = report();
        new AlertDialog.Builder(this).setTitle("Paýlaşmazdan öň barla")
            .setMessage(snapshot).setNegativeButton("Ýatyr",null)
            .setPositiveButton("Paýlaş",(d,w) -> {
                Intent i = new Intent(Intent.ACTION_SEND); i.setType("text/plain");
                i.putExtra(Intent.EXTRA_TEXT,snapshot); startActivity(Intent.createChooser(i,"Diagnostika logy"));
            }).show();
    }
    @Override public void onBackPressed() { if (web!=null && web.canGoBack()) web.goBack(); else super.onBackPressed(); }
    @Override protected void onDestroy() {
        destroyed=true; recording=false; events.clear();
        if (web!=null) { web.stopLoading(); web.destroy(); web=null; } super.onDestroy();
    }
}
