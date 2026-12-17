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
            if (p.matches("^/passengers/?$")) return "Ýolagçy gatnawy";
            if (p.matches("^/schedule/?$")) return "Gatnaw tertibi";
            if (p.matches("^/(?:trips|search|schedule|schedules|timetable|trains|stations|routes)(?:/[0-9]{1,10})?/?$"))
                return "Açyk reýs sahypasy";
            return "Beýleki sahypa (salgy gizlenen)";
        } catch (Exception e) { return null; }
    }

    /** Public timetable document only; this is not a private API or JSON response.
     * Confirmed public page: railway.gov.tm/schedule?arrive=2&depart=1&type=rapid.
     * Never return arbitrary paths, query keys, headers, fragments or other values.
     */
    public static String publicScheduleSummary(String method, String url) {
        if (!"GET".equals(method) || !allowedSite(url)) return null;
        try {
            URI u = new URI(url);
            String host = u.getHost().toLowerCase(Locale.ROOT);
            if (!host.equals("railway.gov.tm") && !host.equals("www.railway.gov.tm")) return null;
            String path = u.getRawPath();
            if (path == null || !path.matches("^/(?:tm/|tk/|ru/|en/)?schedule/?$")) return null;
            StringBuilder result = new StringBuilder("GET ").append(host).append(path);
            Map<String,String> fields = new LinkedHashMap<>();
            String raw = u.getRawQuery();
            if (raw != null && raw.length() <= 4096) {
                for (String item : raw.split("&")) {
                    String[] pair = item.split("=",2);
                    if (pair.length != 2) continue;
                    String k = pair[0];
                    if (!k.equals("depart") && !k.equals("arrive") && !k.equals("type")) continue;
                    String value = URLDecoder.decode(pair[1],StandardCharsets.UTF_8.name());
                    if ((k.equals("type") && value.equals("rapid"))
                            || (!k.equals("type") && value.matches("[1-9][0-9]{0,5}"))) {
                        fields.put(k,value);
                    }
                }
            }
            boolean first = true;
            for (Map.Entry<String,String> field : fields.entrySet()) {
                result.append(first ? '?' : '&').append(field.getKey()).append('=').append(field.getValue());
                first = false;
            }
            return result.toString();
        } catch (Exception e) { return null; }
    }

    /** Fixed categories only: no unrecognized path, header, query or body is emitted. */
    public static String category(String method, String url, boolean mainFrame) {
        if (!allowedSite(url)) return "OUTSIDE";
        if (summarize(method,url) != null) return "PUBLIC_API";
        if (publicScheduleSummary(method,url) != null) return "PUBLIC_PAGE";
        if (!"GET".equals(method)) return "OTHER_METHOD";
        try {
            URI u = new URI(url);
            if ("api.railway.gov.tm".equalsIgnoreCase(u.getHost())) return "API_HOST_OTHER";
            if (mainFrame) return "DOCUMENT";
            String path = u.getRawPath();
            if (path != null && path.toLowerCase(Locale.ROOT).matches(".*\\.(?:js|css|png|jpg|jpeg|svg|webp|gif|ico|woff2?|ttf|map|avif)$"))
                return "ASSET";
            return "SITE_GET_OTHER";
        } catch (Exception e) { return "OUTSIDE"; }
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
