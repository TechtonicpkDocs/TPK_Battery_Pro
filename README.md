# Phone Free — TECHTONICPK

**Phone Free** — Lock karte hi baqi apps band. Sirf 1 ya 2 apps ko
chalne ki ijazat. Clock kabhi band nahi hoti.

- Package: `pk.techtonic.phonefree`
- Version: v1.0.1 (versionCode 2) — debug build
  (v1.0.1 fix: Shizuku API 13.x mein `Shizuku.newProcess` private hai —
  process service binder + `ShizukuRemoteProcess.CREATOR` se chalaya jata hai.)
- minSdk 24 (Android 7.0), targetSdk 34
- Build: GitHub Actions only (is repo mein kabhi local build nahi)

## Tareeqa (spec)

1. **Allowlist — sirf 1 ya 2 apps.** List mein se woh apps chunein
   jo chalti rehni chahiye (masalan bayan wali app). Teesri app
   chunte hi toast aata hai: "Sirf 2 apps chalne ki ijazat hai".
2. **Lock par auto-freeze.** Power button dabate hi (screen off)
   foreground service foran freeze pass chalata hai: `pm list
   packages -3` se tamam third-party apps, allowlist aur
   protected list ke ilawa sab par `am force-stop`.
3. **Clock kabhi band nahi hoti.** Protected list mein Clock
   (AOSP/Google/Vivo/Samsung), System UI, Phone, Settings,
   Shizuku aur ye app khud — ye kabhi freeze nahi hote.
4. **Abhi Freeze Karo — pehle poochta hai.** Button dabane par
   dialog aata hai: "Do you want to force stop?" + kitni apps
   band hon gi. "Haan, band karo" par hi freeze hota hai.
5. **Restart par guard wapas.** BootReceiver restart ke baad
   guard service dobara start karta hai (agar auto-freeze ON ho).

## Zaroori shart — Shizuku

Ye app **Shizuku** se `am force-stop` chalati hai. Shizuku ke
baghair ye kuch band nahi kar sakti — aur aisa dikhawa bhi
nahi karti.

- Pehle Shizuku app mein Start karein (Wireless debugging ON).
- Phone Free khol kar "Shizuku Check Karein" dabayein aur
  ijazat dein.
- Shizuku band ho ya ijazat na ho to app saaf bata deti hai
  ("Shizuku: BAND hai") — khamoshi se fail nahi hoti.

## Had (limits — seedhi baat)

- Sirf **third-party apps** freeze hoti hain. System apps
  (Vivo browser waghera) v1.0.0 mein freeze nahi hote.
- Force-stop mustaqil nahi: koi app dobara khul sakti hai
  (notification ya kisi trigger se). Lock par dobara freeze
  ho jayegi.
- Freeze hone wali app ki notifications nahi aayengi jab tak
  app kholain na. WhatsApp freeze ho to messages nahi aayenge.
- Battery ka asal masla (purani battery) is se theek nahi
  hota — ye RAM aur background load halka karta hai.
- **Licensing v1.0.0 mein NAHI hai** — ye personal tool hai.
  Agar bechna ho to fleet TPK1 licensing add karni hogi.

## Build (CI)

Push karte hi `.github/workflows/build-debug.yml` chalta hai:
JDK 17 + `./gradlew assembleDebug` — APK artifact
`phonefree-v1.0.0-debug` ke naam se milta hai.
