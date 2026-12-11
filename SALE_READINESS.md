# Maze Miner Race — sale and launch readiness

## Product

Maze Miner Race is a native Kotlin/Jetpack Compose Android game with maze/mining gameplay, campaign progression, persistence, replay support, leaderboards, cloud/auth hooks, localization, billing surfaces, tests, and store assets.

- Repository: https://github.com/dextervann1-rgb/Maze-Miner-Race
- Vercel surface: static buyer/sale landing page at the repository root

## Verified commands

From the repository root:

```bash
./gradlew tasks
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

The canonical wrapper is at the repository root, matching `settings.gradle.kts`; `android/gradlew` remains as a compatibility forwarding entry point. Run signed release tasks only after injecting a newly generated private keystore through CI. Android SDK, JDK, Firebase credentials, and provider network access are external prerequisites.

## Environment and services

`.env.example` documents the optional Gemini integration. Firebase configuration, cloud/auth, leaderboards, billing, and ads require separate production projects, credentials, legal review, quotas, and end-to-end device testing. No secret belongs in the repository or in the landing page.

## Vercel landing page

The root `index.html` is a static buyer/demo page built from checked-in `store_assets/` screenshots. It describes the Android product accurately and does not pretend that Vercel hosts the native APK. `vercel.json` keeps the repository deployable as a static project. Set the Vercel Root Directory to the repository root and redeploy after pushing.

## Implemented versus external work

Implemented: native engine and app modules, tests/assets already present in the repository, reproducible wrapper, stronger secret/binary ignore rules, and a static sale landing page.

External before commercial launch: generate and protect release signing material, configure Play Console and Play App Signing, complete Firebase rules/project review, validate cloud/auth/leaderboard/billing/ad providers, complete privacy/terms/refund and age-rating review, and perform supported-device QA.

## Handoff checklist

Transfer repository and Vercel access, provider project ownership, store assets, `.env.example`, this guide, and clean-room build/test results. Keep production secrets and signing material out-of-band.
