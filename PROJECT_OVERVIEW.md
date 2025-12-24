# Project Overview

## Project Description
This Android native app integrates Flutter UI screens using a pre-built `.aar` (Android Archive) file. Flutter screens are packaged as an `.aar` and consumed as a local dependency.

---

## Complete Application Flow

### Step-by-Step Flow

```
1. App Launch
   ↓
2. Native MainActivity (Entry Point)
   ↓ [User clicks button]
3. Send Token → FlutterScreenActivity
   ↓ [MethodChannel: onTokenReceived]
4. FlutterScreenActivity → Flutter HomeScreen
   ↓ [Flutter receives token via MethodChannel]
5. Flutter decodes token data and displays
   ↓ [Inner Flutter navigation]
6. Flutter DetailsScreen (Inner navigation)
   ↓ [MethodChannel: navigateToNativeScreen]
7. Flutter sends data → NativeDetailsActivity
   ↓ [MethodChannel with data]
8. NativeDetailsActivity displays received data
```

### Detailed Flow Explanation

**Step 1-2: App Launch & MainActivity**
- App starts with native `MainActivity`
- User sees native Android UI with button

**Step 3: Token Passing (Native → Flutter)**
- `MainActivity` sends token to `FlutterScreenActivity` via Intent
- `FlutterScreenActivity` receives token in `onCreate()`
- Token stored in `pendingToken` variable
- When Flutter engine is ready, token sent via MethodChannel `onTokenReceived`

**Step 4-5: Flutter Receives & Decodes Token**
- Flutter receives token via MethodChannel: `com.example.module_poc/channel`
- Method: `onTokenReceived`
- Flutter decodes JWT token data
- Displays decoded data in Flutter HomeScreen

**Step 6: Inner Flutter Navigation**
- User navigates between Flutter screens internally
- Standard Flutter `Navigator.push()` used
- All navigation happens within Flutter layer

**Step 7-8: Data Passing (Flutter → Native)**
- From Flutter screen, user triggers navigation to native
- Flutter calls MethodChannel: `com.example.module_poc/channel`
- Method: `navigateToNativeScreen`
- Passes data: `screenName`, `userId`, `userName`, `data` (nested map)
- `FlutterScreenActivity` receives call, extracts arguments
- Launches `NativeDetailsActivity` with Intent extras
- `NativeDetailsActivity` displays received data in UI

---

## Key Components

### 1. MainActivity (Native)
- **Purpose:** Entry point of the application
- **Action:** Sends token to Flutter via Intent
- **Code:**
```kotlin
val intent = Intent(this, FlutterScreenActivity::class.java).apply {
    putExtra("token", "your_jwt_token")
}
startActivity(intent)
```

### 2. FlutterScreenActivity (Flutter Host)
- **Purpose:** Hosts Flutter UI, manages communication
- **Key Features:**
  - Receives token from MainActivity
  - Sends token to Flutter via MethodChannel
  - Handles Flutter → Native navigation requests
  - Manages 3 MethodChannels:
    - Error handler: `com.example.client_poc_native/error_handler`
    - Navigation: `app.navigation` (goNativeHome)
    - Module POC: `com.example.module_poc/channel` (token & navigation)

**Token Handling:**
```kotlin
// Receive token
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    pendingToken = intent.getStringExtra("token")
}

// Send token when engine ready
override fun onPostResume() {
    super.onPostResume()
    val engine = flutterEngine
    if (engine != null && pendingToken != null) {
        sendTokenToFlutter(engine)
    }
}

// Send via MethodChannel
private fun sendTokenToFlutter(flutterEngine: FlutterEngine) {
    MethodChannel(flutterEngine.dartExecutor.binaryMessenger, MODULE_CHANNEL)
        .invokeMethod("onTokenReceived", mapOf("token" to token))
}
```

**Handle Flutter → Native Navigation:**
```kotlin
MethodChannel(flutterEngine.dartExecutor.binaryMessenger, MODULE_CHANNEL)
    .setMethodCallHandler { call, result ->
        when (call.method) {
            "navigateToNativeScreen" -> {
                val arguments = call.arguments as? Map<*, *>
                navigateToNativeScreen(arguments)
                result.success(null)
            }
        }
    }

private fun navigateToNativeScreen(arguments: Map<*, *>?) {
    val intent = Intent(this, NativeDetailsActivity::class.java).apply {
        arguments?.let {
            putExtra("screenName", it["screenName"] as? String)
            putExtra("userId", it["userId"] as? String)
            putExtra("userName", it["userName"] as? String)
        }
    }
    startActivity(intent)
}
```

### 3. Flutter Screens
- **HomeScreen:** Receives token via MethodChannel, decodes JWT, displays data
- **DetailsScreen:** Inner Flutter navigation, can trigger native navigation

### 4. NativeDetailsActivity (Native)
- **Purpose:** Receives and displays data from Flutter
- **Action:** Receives data via Intent extras, displays in UI
- **Code:**
```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.activity_native_details)
    
    // Receive data from Flutter
    val screenName = intent.getStringExtra("screenName")
    val userId = intent.getStringExtra("userId")
    val userName = intent.getStringExtra("userName")
    
    // Display in UI
    findViewById<TextView>(R.id.tvScreenName).text = "Screen: ${screenName ?: "N/A"}"
    findViewById<TextView>(R.id.tvUserId).text = "User ID: ${userId ?: "N/A"}"
    findViewById<TextView>(R.id.tvUserName).text = "User Name: ${userName ?: "N/A"}"
}
```

---

## MethodChannels Used

| Channel | Method | Direction | Purpose |
|---------|--------|-----------|---------|
| `com.example.module_poc/channel` | `onTokenReceived` | Native → Flutter | Send token to Flutter |
| `com.example.module_poc/channel` | `navigateToNativeScreen` | Flutter → Native | Navigate to NativeDetailsActivity with data |
| `app.navigation` | `goNativeHome` | Flutter → Native | Return to MainActivity |
| `com.example.client_poc_native/error_handler` | `logError` | Flutter → Native | Log errors to Android Logcat |

---

## How .aar File is Used

### Location
- **Folder:** `app/libs/`
- **File:** `flutter_release-1.0.aar` (4.8 MB)

### Integration
- Gradle loads `.aar` via `fileTree("libs") { include("*.aar") }`
- `settings.gradle.kts` configures `flatDir` repository pointing to `app/libs`
- Build process merges `.aar` contents into final APK

### Dependencies in `app/build.gradle.kts`
```kotlin
dependencies {
    // Load Flutter .aar from libs folder
    implementation(fileTree("libs") {
        include("*.aar")
    })
    
    // Flutter engine dependencies
    implementation("io.flutter:flutter_embedding_release:1.0.0-...")
    implementation("io.flutter:armeabi_v7a_release:1.0.0-...")
    implementation("io.flutter:arm64_v8a_release:1.0.0-...")
    implementation("io.flutter:x86_64_release:1.0.0-...")
}
```

---

## Key Points

✅ **Token Flow:** Native MainActivity → FlutterScreenActivity → Flutter (via MethodChannel)  
✅ **Token Decoding:** Flutter decodes JWT token and displays data  
✅ **Inner Navigation:** Flutter screens navigate internally using standard Flutter navigation  
✅ **Data Passing:** Flutter → Native via MethodChannel with arguments  
✅ **.aar Integration:** Flutter module packaged as `.aar` in `app/libs/` folder  
✅ **MethodChannels:** 4 channels for bidirectional communication  

---

**End of Overview**

