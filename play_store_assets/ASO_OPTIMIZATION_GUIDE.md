# Google Play Store ASO (App Store Optimization) Guide — WebToApp

## 1. Play Store Listing Text (Exact Character-Safe Copy)
- **App Name (27 / 30 chars)**:
  `WebToApp - Website to APK`
  *(Places primary search phrases `WebToApp`, `Web To App`, `Website to APK` right at the front of the title — highest weight in Google Play search indexing.)*

- **Short Description (78 / 80 chars)**:
  `Convert any website, HTML, or URL into an Android app & APK right on phone.`

- **Primary Category**: `Tools` (or `Productivity`)
- **Tags (Play Console -> Store Settings -> Manage Tags)**:
  `App builder`, `Website converter`, `Web browser tools`, `Developer tools`, `HTML editor`

## 2. Why Newer 0-Download Apps Outrank Older Listings (And How to Beat Them)
1. **Freshness Boost**: Google Play gives brand-new apps a temporary discovery test burst for the first 7–14 days.
2. **Exact-Match Keyword Signal**: Competitor apps titled `"Web to App - URL to APK"` match `"web to app"` directly in Title + Short Description + URL/package keywords.
3. **First-Session Retention & No Forced Login Wall**: Users searching `"website to apk"` churn immediately if blocked by a mandatory login screen at launch. Keeping the main app builder open immediately on launch (with **Optional Login** for Cloud/Refer & Earn) lowers early uninstall rate.
4. **Android Vitals (Crash/ANR + Bug Fixes)**: Fixing the `FaviconFetcher` failure, Google Sign-In OAuth mismatch, and shipping the stable `v2.9.8` Compose UI + `targetSdk 35` Play-compliant `gplay` AAB improves conversion and vitals score.

## 3. Ready Assets in `play_store_assets/`
- App Icon (512x512): `play_store_assets/01_App_Icon_512x512.png`
- Feature Graphic (1024x500): `play_store_assets/02_Feature_Graphic_1024x500.png`
- Screenshots (10 frames): `play_store_assets/Screenshot_01_Home_Website_To_App.png` .. `Screenshot_10_Cloud_Sync_Pro.png`

## 4. Play Console Release & Data Safety Alignment
- Build variant for Play Store: `.\gradlew.bat :app:bundleGplayRelease` (removes `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`, `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`).
- Account Deletion URL (live on backend): `https://api-server-production-61044307.up.railway.app/delete-account`
- Google Sign-In Redirect URI: `https://api-server-production-61044307.up.railway.app/api/v1/auth/google/callback`
