# Railway API Inspector (0.1.0)

Unofficial Android diagnostic tool for normal, manual public timetable browsing on https://railway.gov.tm/. It does not create bookings, replay requests, intercept other applications, read passwords, extract credentials, decrypt TLS, or bypass service restrictions. No VPN, root, proxy, injected JavaScript, or extra API calls.

## Ulanylyşy

1. APK-ni aç. Diňe açyk reýs gözlegini ulan; hasaba giriş we töleg üçin resmi brauzeri ulan.
2. “Ýazga başla” düwmesine bas. Ugur we sene saýla, reýsi aç.
3. “Reýs tapyldy”, “Wagon açyldy” ýa-da “Detail ýalňyş” düwmeleri bilen ekrandaky netijäni belle.
4. “Log” ýazgyny görkezýär. “Paýlaş” öňünden görmäge we diňe öz islegiň bilen paýlaşmaga mümkinçilik berýär.
5. “Arassala” ýazgyny pozýar. Ýazgy diňe RAM-da saklanýar (soňky 250 setir), programma ýapylanda pozulýar.

## Scope and limitations

Only GET requests whose paths match the public station/trip/schedule/train/search allowlist are recorded. The host, path, and strictly validated public timetable fields (source, destination, date, adult, child, outbound_wagon_type_id) are logged. Unknown endpoints, all POSTs, other query fields, headers, cookies, response bodies and authentication/payment requests are omitted. Android's normal HTTPS certificate validation remains enabled. No HTTP 2xx status or JSON success/error is visible from passive request observation; HTTP error callbacks may provide 4xx/5xx status. Redirects, service workers and cache may obscure requests. The web site may use different APIs from the official Android app. A missing log does not prove a request was absent. Do not enter personal data or conduct payments in this diagnostic app. Do not publish diagnostic logs to this public repository.

## Build

In **Actions → Build Android APK**, download `railway-api-inspector-apk` from the successful run. It contains the debug APK. Requires Android 6+ (API 23). CI uses JDK 17, Gradle 8.9, AGP 8.7.3, compileSdk 35. No keys or secrets required. Local test: `bash tests/run.sh`. Local Android build requires the SDK and Gradle 8.9: `gradle :app:assembleDebug`.
