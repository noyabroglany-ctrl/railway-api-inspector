import tm.sypayy.railwayinspector.SafeRequest;
public class SafeRequestTest {
    private static int tests;
    static void check(boolean x) { tests++; if(!x) throw new AssertionError("Test " + tests); }
    static String s(String method,String url) { return SafeRequest.summarize(method,url); }
    public static void main(String[] args) {
        String base="https://api.railway.gov.tm";
        check(s("GET",base+"/v2/stations").equals("GET api.railway.gov.tm/v2/stations"));
        check(s("GET",base+"/v2/trips?source=27&destination=17&date=2026-12-29&adult=1&child=0").endsWith("source=27&destination=17&date=2026-12-29&adult=1&child=0"));
        check(s("GET",base+"/v2/trips/9101660?outbound_wagon_type_id=2&adult=1&child=0").contains("9101660?outbound_wagon_type_id=2"));
        check(s("GET",base+"/v2/trips?token=SECRET&phone=123456789&source=27#secret").endsWith("?source=27"));
        check(s("GET",base+"/v2/trips?date=2026-02-30&adult=secret").endsWith("/v2/trips"));
        check(s("GET",base+"/v2/trips?source=abc&date=2028-02-29").endsWith("?date=2028-02-29"));
        check(s("POST",base+"/v2/trips")==null);
        check(s("GET",base+"/users/123456789")==null);
        check(s("GET",base+"/auth/token")==null);
        check(s("GET",base+"/v2/bookings/12345")==null);
        check(s("GET","https://api.railway.gov.tm.evil.test/v2/trips")==null);
        check(s("GET","http://api.railway.gov.tm/v2/trips")==null);
        check(s("GET","https://name:secret@api.railway.gov.tm/v2/trips")==null);
        check(s("GET","https://api.railway.gov.tm:444/v2/trips")==null);
        check(s("GET",base+"/v2/trips/%32%33")==null);
        check(s("GET","https://railway.gov.tm/search")==null);
        check(s("GET","https://railway.gov.tm/api/v2/trips?source=17").endsWith("?source=17"));
        check(s("GET",base+"/v2/trips?adult=%0Asecret").endsWith("/v2/trips"));
        check(s("GET",base+"/v2/trips?source=1234567890").endsWith("/v2/trips"));
        check(s("GET",base+"/v2/trips?date=2026-12-29&email=someone%40test.com").endsWith("?date=2026-12-29"));
        check("Baş sahypa".equals(SafeRequest.pageSummary("https://railway.gov.tm/?token=SECRET")));
        check("Açyk reýs sahypasy".equals(SafeRequest.pageSummary("https://railway.gov.tm/tm/trips/9101660")));
        check("Açyk reýs sahypasy".equals(SafeRequest.pageSummary("https://railway.gov.tm/#/search?token=SECRET")));
        check("Beýleki sahypa (salgy gizlenen)".equals(SafeRequest.pageSummary("https://railway.gov.tm/users/SECRET")));
        check(SafeRequest.pageSummary("https://external.test/search")==null);
        check(SafeRequest.pageSummary("http://railway.gov.tm/")==null);
        check(SafeRequest.pageSummary("https://railway.gov.tm/#/users/SECRET").equals("Beýleki sahypa (salgy gizlenen)"));
        check("PUBLIC_API".equals(SafeRequest.category("GET",base+"/v2/stations",false)));
        check("API_HOST_OTHER".equals(SafeRequest.category("GET",base+"/users/SECRET",false)));
        check("ASSET".equals(SafeRequest.category("GET","https://railway.gov.tm/static/main.js?token=SECRET",false)));
        check("DOCUMENT".equals(SafeRequest.category("GET","https://railway.gov.tm/passengers",true)));
        check("SITE_GET_OTHER".equals(SafeRequest.category("GET","https://railway.gov.tm/unknown/SECRET",false)));
        check("OTHER_METHOD".equals(SafeRequest.category("POST",base+"/auth/token",false)));
        check("OUTSIDE".equals(SafeRequest.category("GET","https://external.test/SECRET",false)));
        check("Ýolagçy gatnawy".equals(SafeRequest.pageSummary("https://railway.gov.tm/passengers")));
        check("Gatnaw tertibi".equals(SafeRequest.pageSummary("https://railway.gov.tm/schedule")));
        String web="https://railway.gov.tm";
        check("GET railway.gov.tm/schedule?arrive=2&depart=1&type=rapid".equals(SafeRequest.publicScheduleSummary("GET",web+"/schedule?arrive=2&depart=1&type=rapid")));
        check("GET railway.gov.tm/schedule?depart=1".equals(SafeRequest.publicScheduleSummary("GET",web+"/schedule?depart=1&token=SECRET&phone=123456789")));
        check("GET railway.gov.tm/schedule".equals(SafeRequest.publicScheduleSummary("GET",web+"/schedule?arrive=SECRET&type=SECRET")));
        check("GET www.railway.gov.tm/ru/schedule".equals(SafeRequest.publicScheduleSummary("GET","https://www.railway.gov.tm/ru/schedule")));
        check(SafeRequest.publicScheduleSummary("POST",web+"/schedule")==null);
        check(SafeRequest.publicScheduleSummary("GET",web+"/payment/schedule")==null);
        check(SafeRequest.publicScheduleSummary("GET",base+"/schedule")==null);
        check(SafeRequest.publicScheduleSummary("GET","https://external.test/schedule")==null);
        check(SafeRequest.publicScheduleSummary("GET",web+"/schedule/SECRET")==null);
        check("PUBLIC_PAGE".equals(SafeRequest.category("GET",web+"/schedule?depart=1",true)));
        check(s("GET",web+"/schedule")==null);
        System.out.println(tests+"/"+tests+" public metadata and privacy checks passed");
    }
}
