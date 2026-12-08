# QuickMart Rider

Android delivery partner application for QuickMart (`com.sparkflow.quickmart.rider`).

## Features

- **Onboarding & Authentication**: Phone number login, OTP verification, rider registration (NIC & driving license upload), pending approval flow, and sensor-based tilt human verification.
- **Dashboard & Online Status**: Toggle online/offline availability, view active deliveries, available deliveries, and daily summary.
- **Delivery Management**: Accept and track deliveries through pickup, out-for-delivery, and delivered states, with Cash-on-Delivery (COD) confirmation.
- **Maps & Navigation**: Google Maps integration with live rider location tracking (foreground service) and route directions.
- **Earnings & Analytics**: View earnings breakdown, charts, and request withdrawals.
- **Notifications & Connectivity**: Firebase Cloud Messaging (FCM) push notifications and offline/no-internet detection.

## Screenshots

| Onboarding | Rider Dashboard | Delivery Details |
| :---: | :---: | :---: |
| <img src="docs/screenshots/onboarding.png" width="220" alt="Onboarding" /> | <img src="docs/screenshots/dashboard.png" width="220" alt="Rider Dashboard" /> | <img src="docs/screenshots/delivery_details.png" width="220" alt="Delivery Details" /> |

| Live Navigation | Delivery History | Earnings Overview |
| :---: | :---: | :---: |
| <img src="docs/screenshots/navigation.png" width="260" alt="Live Navigation" /> | <img src="docs/screenshots/deliveries.png" width="220" alt="Delivery History" /> | <img src="docs/screenshots/earnings.png" width="220" alt="Earnings Overview" /> |

## Tech Stack

- **Language**: Java 17
- **Android SDK**: `minSdk 28`, `targetSdk 35`, `compileSdk 35`
- **UI**: AndroidX, Material Components, ViewBinding, Navigation Component, ViewPager2, MPAndroidChart, Lottie, Glide
- **Networking**: Retrofit 2, OkHttp 3, Gson
- **Backend & Services**: Firebase (Authentication, Realtime Database, Cloud Messaging), Google Maps SDK, Places SDK, Fused Location Provider, WorkManager

## Setup

1. **Clone the repository:**
   ```bash
   git clone https://github.com/Amiru-dev/quickmart-rider-app.git
   cd quickmart-rider-app
   ```

2. **Configure `local.properties`:**
   Copy `local.properties.example` to `local.properties` (do not commit `local.properties`) and fill in your values:
   ```properties
   sdk.dir=YOUR_ANDROID_SDK_PATH
   MAPS_API_KEY=YOUR_GOOGLE_MAPS_API_KEY
   BASE_URL=http://10.0.2.2:8080/api/
   ```
   > **Note:** `10.0.2.2` points to `localhost` on the host machine when running on the Android Emulator. For a physical device, use your backend server URL.

3. **Configure Firebase (`google-services.json`):**
   Copy `app/google-services.example.json` to `app/google-services.json` and replace it with the `google-services.json` downloaded from your Firebase Console for package `com.sparkflow.quickmart.rider`.

4. **Build the app:**
   Open the project in Android Studio and sync Gradle, or build from the command line:
   ```bash
   ./gradlew assembleDebug
   ```
