package tm.sypayy.railwayinspector;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.net.http.SslError;
import android.os.Bundle;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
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
    private volatile boolean recording = true;
    private volatile int generation = 0;
    private boolean destroyed;
    private int seen, matched, omitted, publicPages;
    private int lastNoteSeen, lastNoteMatched, lastNotePages, lastNoteOther;
    private int assets, documents, apiOther, siteOther, otherMethods, outside;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final Runnable refreshCounters = new Runnable() {
        @Override public void run() {
            if (destroyed) return;
            updateCounters();
            String current = report();
            if (!current.contentEquals(logText.getText())) logText.setText(current);
            ui.postDelayed(this, 500);
        }
    };
    private int dp(int n) { return (int)(n * getResources().getDisplayMetrics().density + .5f); }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(17,25,37));
        TextView title = label("RAILWAY API INSPECTOR  ·  0.2.2", 17);
        title.setPadding(dp(12),dp(10),dp(12),dp(6)); root.addView(title);
        TextView hint = label("Açyk reýs gözleginiň logy aşakda. Giriş, OTP we töleg maglumatlaryny girizmäň.", 12);
        hint.setPadding(dp(12),0,dp(12),dp(8)); root.addView(hint);
        LinearLayout bar = new LinearLayout(this); root.addView(bar);
        addButton(bar,"Baş sahypa", () -> web.loadUrl(HOME));
        addButton(bar,"Yza", () -> { if (web.canGoBack()) web.goBack(); });
        addButton(bar,"Gatnaw", () -> web.loadUrl("https://railway.gov.tm/schedule"));
        addButton(bar,"Täzele", () -> web.reload());
        addButton(bar,"Log", () -> logPanel.setVisibility(logPanel.getVisibility()==View.VISIBLE ? View.GONE : View.VISIBLE));
        LinearLayout bar2 = new LinearLayout(this); root.addView(bar2);
        Button record = addButton(bar2,"Ýazgyny duruz", () -> {});
        record.setOnClickListener(v -> {
            generation++;
            recording = !recording;
            record.setText(recording ? "Ýazgyny duruz" : "Ýazga başla");
            if (recording) {
                logPanel.setVisibility(View.VISIBLE);
                page("CAPTURE START", web.getUrl());
            }
            render();
        });
        addButton(bar2,"Arassala", () -> { generation++; events.clear(); seen=matched=omitted=publicPages=assets=documents=apiOther=siteOther=otherMethods=outside=0; lastNoteSeen=lastNoteMatched=lastNotePages=lastNoteOther=0; render(); });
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
            @Override public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return !SafeRequest.allowedSite(url);
            }
            @Override public void onPageStarted(WebView view, String url, android.graphics.Bitmap icon) {
                page("PAGE LOAD", url);
            }
            @Override public void doUpdateVisitedHistory(WebView view, String url, boolean reload) {
                page(reload ? "PAGE RELOAD" : "PAGE HISTORY", url);
            }
            @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest r) {
                observe(r, "WEB");
                return null; // Never replay, alter or block the original request.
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
        if (Build.VERSION.SDK_INT >= 24) {
            ServiceWorkerController.getInstance().setServiceWorkerClient(new ServiceWorkerClient() {
                @Override public WebResourceResponse shouldInterceptRequest(WebResourceRequest r) {
                    observe(r, "SW");
                    return null;
                }
            });
        }
        root.addView(web,new LinearLayout.LayoutParams(-1,0,1));
        logPanel = new ScrollView(this); logPanel.setBackgroundColor(Color.rgb(28,39,52));
        logText = label("Ýazgy ýok.",12); logText.setTextIsSelectable(true); logText.setPadding(dp(10),dp(8),dp(10),dp(8));
        logPanel.addView(logText); root.addView(logPanel,new LinearLayout.LayoutParams(-1,0,0.75f));
        logPanel.setVisibility(View.VISIBLE);
        LinearLayout notes = new LinearLayout(this); root.addView(notes);
        addButton(notes,"Reýs tapyldy", () -> addNote("USER · Reýs tapyldy"));
        addButton(notes,"Wagon açyldy", () -> addNote("USER · Wagon açyldy"));
        addButton(notes,"Detail ýalňyş", () -> addNote("USER · Detail ýalňyş (sebäbi tassyklanmady)"));
        setContentView(root);
        append("CAPTURE START · Public timetable metadata only");
        ui.post(refreshCounters);
        web.loadUrl(HOME);
    }
    private TextView label(String text,int size) {
        TextView v = new TextView(this); v.setText(text); v.setTextSize(size); v.setTextColor(Color.WHITE); return v;
    }
    private Button addButton(LinearLayout row,String text,Runnable action) {
        Button b = new Button(this); b.setText(text); b.setTextSize(11); b.setAllCaps(false); b.setOnClickListener(v -> action.run());
        row.addView(b,new LinearLayout.LayoutParams(0,-2,1)); return b;
    }
    private void observe(WebResourceRequest r, String source) {
        if (!recording || r == null) return;
        final int g = generation;
        final String url = r.getUrl().toString();
        final String category = SafeRequest.category(r.getMethod(), url, r.isForMainFrame());
        final String safe = SafeRequest.summarize(r.getMethod(), url);
        final String publicPage = SafeRequest.publicScheduleSummary(r.getMethod(),url);
        ui.post(() -> {
            if (destroyed || !recording || generation != g) return;
            if ("OUTSIDE".equals(category)) { outside++; return; }
            seen++;
            if (safe != null) {
                matched++;
                append("API " + source + " · " + safe);
            } else if (publicPage != null) {
                publicPages++;
                append("PUBLIC PAGE " + source + " · " + publicPage);
            } else {
                // No unknown method, path, parameter or data is retained.
                omitted++;
                switch(category) {
                    case "ASSET": assets++; break;
                    case "DOCUMENT": documents++; break;
                    case "API_HOST_OTHER": apiOther++; break;
                    case "SITE_GET_OTHER": siteOther++; break;
                    case "OTHER_METHOD": otherMethods++; break;
                    default: break;
                }
            }
        });
    }
    private void page(String event, String url) {
        if (!recording) return;
        String safe = SafeRequest.pageSummary(url);
        if (safe != null) {
            String schedule = SafeRequest.publicScheduleSummary("GET",url);
            appendAsync(event + " · " + safe + (schedule == null ? "" : " · " + schedule));
        }
    }
    private void appendAsync(String line) {
        final int g = generation;
        runOnUiThread(() -> { if (!destroyed && recording && generation == g) append(line); });
    }
    private void addNote(String line) {
        if (!recording) {
            Toast.makeText(this,"Ilki ýazga başla.",Toast.LENGTH_SHORT).show();
            return;
        }
        append(line + " | Since previous mark: observed=" + (seen-lastNoteSeen)
            + ", public API=" + (matched-lastNoteMatched)
            + ", public schedule=" + (publicPages-lastNotePages)
            + ", other site GET=" + (siteOther-lastNoteOther));
        lastNoteSeen=seen; lastNoteMatched=matched; lastNotePages=publicPages; lastNoteOther=siteOther;
    }
    private void append(String line) {
        if (events.size() >= MAX_EVENTS) events.removeFirst();
        String time = new SimpleDateFormat("HH:mm:ss.SSS",Locale.ROOT).format(new Date());
        events.addLast(time + " · " + line); render();
    }
    private String report() { return "Railway API Inspector 0.2.2\nPublic GET metadata only; HTTP 2xx/body not observed. Counts are observed callbacks, not unique network requests.\nObserved: "+seen+" | Public API: "+matched+" | Public pages: "+publicPages+" | Hidden: "+omitted+"\nAssets: "+assets+" | Documents: "+documents+" | Other API host: "+apiOther+"\nOther site GET: "+siteOther+" | Other methods: "+otherMethods+" | Outside site: "+outside+"\n" + android.text.TextUtils.join("\n",events); }
    private void updateCounters() {
        count.setText("API: "+matched+" · Görlen: "+seen+" · Açyk sahypa: "+publicPages+" · Gizlenen: "+omitted+" · "+(recording?"Işjeň":"Öçük")+"\nFaýl: "+assets+" · Sahypa: "+documents+" · Beýleki API: "+apiOther+" · Beýleki GET: "+siteOther+" · Beýleki metod: "+otherMethods);
    }
    private void render() {
        updateCounters();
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
        destroyed=true; recording=false; generation++; ui.removeCallbacksAndMessages(null); events.clear();
        if (Build.VERSION.SDK_INT >= 24) ServiceWorkerController.getInstance().setServiceWorkerClient(null);
        if (web!=null) { web.stopLoading(); web.destroy(); web=null; } super.onDestroy();
    }
}
