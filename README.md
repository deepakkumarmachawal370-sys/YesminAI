# YESMIN AI

Personal Android AI assistant (Kotlin, Jetpack Compose, Gemini).

## Final APK kaise banayein

1. Termux mein signing key banayein (sirf ek baar):
       keytool -genkeypair -v -keystore ~/yesmin-release.jks -alias yesmin -keyalg RSA -keysize 2048 -validity 10000
2. GitHub repo → Settings → Secrets and variables → Actions mein ye secrets banayein:
   - KEYSTORE_B64: `base64 -w 0 ~/yesmin-release.jks` ka output
   - KEYSTORE_PASSWORD, KEY_PASSWORD: jo password aapne diya
   - KEY_ALIAS: yesmin
3. Push karein. Actions mein "Build APK" run se `yesmin-release-apk` download karein.

**Important:** `yesmin-release.jks` file aur password ka backup rakhein. Ye kho gaya to app ke future updates install nahi honge.

## Update kaise karein
Har naye version se pehle `app/build.gradle.kts` mein `versionCode` ek se badhayein.
