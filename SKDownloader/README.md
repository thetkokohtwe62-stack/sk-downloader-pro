# SK Downloader Pro — Android source (resolver update)

This project contains a real Android `DownloadManager` client with URL resolution for supported public links.

## Implemented
- Google Drive public shared-file URLs: extracts the file ID, follows Google's response, and handles the public confirmation-token page when Google returns one.
- Dropbox shared URLs: rewrites the share URL to `dl=1` while preserving other query parameters.
- MediaFire public download pages: fetches the page and extracts its download-button target.
- Direct HTTP/HTTPS file URLs: accepts obvious file URLs.
- Android `DownloadManager` performs the actual transfer and writes to `Downloads/SK_Downloads/`.

## Important limitations
- This is not a universal downloader. Private files, expired links, account-only shares, CAPTCHA, rate limits, DRM, and website changes can prevent resolution or downloading.
- Google Drive native Docs/Sheets export links are not guaranteed; this resolver targets shared file downloads.
- MediaFire can change its page markup, which may require updating its adapter.
- The app does not bypass login, access controls, or DRM.
- Network requests are made on a background coroutine. A URL is added only after the resolver returns a usable target.

## Build
Open the `SKDownloader` folder in Android Studio (recent stable version), allow Gradle sync, then choose **Build > Build Bundle(s) / APK(s) > Build APK(s)**. The debug APK is normally written to:
`app/build/outputs/apk/debug/app-debug.apk`

Required environment: Android SDK platform 35 and a compatible JDK (Android Studio manages these).

## Test checklist on a real Android phone
1. Test a public Google Drive file share link.
2. Test a public Dropbox shared link.
3. Test a public MediaFire download page.
4. Test a direct HTTPS file URL.
5. Confirm the downloaded file appears under `Downloads/SK_Downloads/`.
6. Test an expired/private link and confirm it reports failure rather than claiming success.

## Optional GitHub Actions build
The included `.github/workflows/build-apk.yml` builds a debug APK on pushes to `main` or when manually started from the repository's Actions tab. Download the `SK-Downloader-Pro-debug-apk` artifact from the completed workflow run. This CI build is not signed for Play Store release.
