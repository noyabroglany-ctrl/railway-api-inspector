# Railway API Inspector (0.2.2)

Unofficial Android diagnostic tool for normal, manual public timetable browsing on https://railway.gov.tm/. It does not create bookings, replay requests, intercept other applications, read passwords, extract credentials, decrypt TLS, or bypass service restrictions. No VPN, root, proxy, injected JavaScript, or extra API calls.

## Ulanylyşy

1. APK-ni aç. Diňe açyk reýs gözlegini ulan; hasaba giriş we töleg üçin resmi brauzeri ulan.
2. Ýazgy we log paneli başlangyçdan işjeň. Ugur we sene saýla, reýsi aç. “Täzele” düwmesi bilen sahypany täzeläp bolýar. “Ýazgyny duruz” ýazgyny öçürýär.
3. “Reýs tapyldy”, “Wagon açyldy” ýa-da “Detail ýalňyş” düwmeleri bilen ekrandaky netijäni belle.
4. “Log” ýazgyny görkezýär. “Paýlaş” öňünden görmäge we diňe öz islegiň bilen paýlaşmaga mümkinçilik berýär.
5. “Arassala” ýazgyny pozýar. Ýazgy diňe RAM-da saklanýar (soňky 250 setir), programma ýapylanda pozulýar.

## Scope and limitations

Only GET requests whose paths match the public station/trip/schedule/train/search allowlist are recorded. The host, path, and strictly validated public timetable fields (source, destination, date, adult, child, outbound_wagon_type_id) are logged. Unknown endpoints and non-GET requests are counted only as anonymous omitted same-site callbacks; their paths, methods, headers, query fields and bodies are not retained. Page/history events use fixed public categories without full URLs. Android 7+ service-worker callbacks are observed passively, when supported. Headers, cookies, response bodies and authentication/payment details are omitted. Android's normal HTTPS certificate validation remains enabled. No HTTP 2xx status or JSON success/error is visible from passive request observation; HTTP error callbacks may provide 4xx/5xx status. Redirects, service workers and cache may obscure requests. The web site may use different APIs from the official Android app. A missing log does not prove a request was absent. Do not enter personal data or conduct payments in this diagnostic app. Do not publish diagnostic logs to this public repository.

## Build

In **Actions → Build Android APK**, download `railway-api-inspector-apk` from the successful run. It contains the debug APK. Requires Android 6+ (API 23). CI uses JDK 17 and Android SDK 35 directly (javac, D8, aapt2, zipalign, apksigner), without Maven dependencies. Each CI run generates a temporary debug signing key; uninstall an older APK if Android rejects the update. No keys or secrets required. Local test: `bash tests/run.sh`. Local Android build requires the SDK and Gradle 8.9: `gradle :app:assembleDebug`.

Version 0.2.1 adds anonymous category counts for assets, documents, other API-host GETs, other site GETs, non-GET callbacks and outside-site callbacks. Unknown URL paths and values are not logged. These are callback counts, not proof of actual network transfers. A zero public API count may mean the web site uses different routes or server-side rendering.

Version 0.2.2 adds the verified public schedule document (https://railway.gov.tm/schedule and its publicly linked depart/arrive/type filters) as a separate PUBLIC PAGE category, not an API. Only approved numeric public filter values and type=rapid are exported. Manual result buttons now show callback count differences since the previous mark. The Gatnaw button opens the public timetable. Do not diagnose payment or account pages with this tool. Unknown endpoints and payloads remain hidden. Public schedule observations cannot establish the cause of a private ticket-service API error.
