package tm.sypayy.railwayinspector;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/** Only allowlisted, non-personal schedule metadata leaves this class. */
public final class SafeRequest {
    private SafeRequest() {}
    private static final Pattern PUBLIC_PATH = Pattern.compile(
        "^/(?:api/)?(?:v[0-9]{1,2}/)?(?:stations|trips(?:/[0-9]{1,10})?|schedules?|trains?|search)/?$");

    public static boolean allowedSite(String url) {
        try {
            URI u = new URI(url);
            String h = u.getHost();
            return "https".equalsIgnoreCase(u.getScheme()) && u.getRawUserInfo() == null
                && (u.getPort() == -1 || u.getPort() == 443) && h != null
                && (h.equalsIgnoreCase("railway.gov.tm") || h.equalsIgnoreCase("www.railway.gov.tm")
                    || h.equalsIgnoreCase("api.railway.gov.tm"));
        } catch (Exception e) { return false; }
    }

    /** Navigation labels contain only fixed categories, never raw page URL or fragment. */
    public static String pageSummary(String url) {
        if (!allowedSite(url)) return null;
        try {
            URI u = new URI(url);
            String p = u.getRawPath();
            if (p == null) p = "";
            String fragment = u.getRawFragment();
            // Some single-page websites use hash navigation. Only classify fixed names.
            if (fragment != null && fragment.startsWith("/")) p = fragment.split("\\?", 2)[0];
            p = p.replaceFirst("^/(?:tm|tk|ru|en)(?=/|$)", "");
            if (p.isEmpty() || p.equals("/")) return "Baş sahypa";
            if (p.matches("^/(?:trips|search|schedule|schedules|timetable|trains|stations|routes)(?:/[0-9]{1,10})?/?$"))
                return "Açyk reýs sahypasy";
            return "Beýleki sahypa (salgy gizlenen)";
        } catch (Exception e) { return null; }
    }

    public static String summarize(String method, String url) {
        if (!"GET".equals(method) || !allowedSite(url)) return null;
        try {
            URI u = new URI(url);
            String host = u.getHost().toLowerCase(Locale.ROOT);
            String path = u.getRawPath();
            if (path == null || !PUBLIC_PATH.matcher(path).matches()) return null;
            // Do not mistake a normal website page for an API request.
            if (!host.equals("api.railway.gov.tm") && !path.startsWith("/api/")
                    && !path.matches("^/v[0-9]{1,2}/.*")) return null;
            StringBuilder out = new StringBuilder("GET ").append(host).append(path);
            Map<String,String> safe = new LinkedHashMap<>();
            String raw = u.getRawQuery();
            if (raw != null && raw.length() <= 4096) {
                for (String part : raw.split("&")) {
                    String[] kv = part.split("=", 2);
                    if (kv.length != 2) continue;
                    String k = kv[0];
                    // Only static, known keys and bounded public travel values are exported.
                    if (!k.matches("source|destination|adult|child|date|outbound_wagon_type_id")) continue;
                    String v = URLDecoder.decode(kv[1], StandardCharsets.UTF_8.name());
                    if (valid(k,v)) safe.put(k,v);
                }
            }
            if (!safe.isEmpty()) {
                out.append('?');
                boolean first = true;
                for (Map.Entry<String,String> e : safe.entrySet()) {
                    if (!first) out.append('&');
                    out.append(e.getKey()).append('=').append(e.getValue());
                    first = false;
                }
            }
            return out.toString();
        } catch (Exception e) { return null; }
    }

    private static boolean valid(String k, String v) {
        if (k.equals("date")) {
            // Date validation without java.time, for compatibility with Android API 23.
            if (!v.matches("20[0-9]{2}-[0-9]{2}-[0-9]{2}")) return false;
            java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
            f.setLenient(false);
            try { return f.parse(v) != null; } catch (Exception e) { return false; }
        }
        if (k.equals("adult") || k.equals("child")) return v.matches("[0-9]");
        return v.matches("[1-9][0-9]{0,5}");
    }
}
