# Project Documentation: Flutter .aar Integration

## Overview
This Android native app integrates Flutter UI via a pre-built `.aar` (Android Archive) file. The Flutter module is packaged as an `.aar` and consumed as a local file dependency.

## Recent Updates

**Token Passing:**
- `FlutterScreenActivity` receives token via Intent extra and sends to Flutter via `onTokenReceived` method
- Handled in `onCreate`, `onPostResume`, and `onNewIntent`

**Route Navigation:**
- Supports initial route via Intent extra: `putExtra("route", "/path")`
- `getInitialRoute()` returns route from Intent
- `onNewIntent()` handles route updates via `pushRoute()`

**MainActivity:**
- Button renamed to `btnSendToken`
- Sends token to Flutter via Intent

---

## Token Passing: Native → Flutter

### Overview

The token passing mechanism allows native Android code to securely pass authentication tokens (JWT, session tokens, etc.) to the Flutter layer. This is essential for scenarios where:
- User authentication happens in native code
- Token is obtained from native SDKs or services
- Token needs to be shared with Flutter for API calls
- Deep linking requires token passing

### How It Works

**Flow Diagram:**
```
Native Activity (MainActivity)
    ↓ [Intent with token]
FlutterScreenActivity.onCreate()
    ↓ [Stores in pendingToken]
FlutterScreenActivity.onPostResume()
    ↓ [Flutter Engine ready]
sendTokenToFlutter()
    ↓ [MethodChannel invokeMethod]
Flutter receives via onTokenReceived
```

### Implementation Details

**1. Native Side - Sending Token:**

**MainActivity.kt:**
```kotlin
// Create Intent with token
val intent = Intent(this, FlutterScreenActivity::class.java).apply {
    putExtra("token", "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...")
}
startActivity(intent)
```

**2. FlutterScreenActivity - Receiving Token:**

**onCreate() - Initial Token Capture:**
```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    // Extract token from Intent when activity is created
    pendingToken = intent.getStringExtra("token")
}
```

**Why `pendingToken`?**
- Flutter engine might not be ready in `onCreate()`
- Token is stored temporarily until engine is available
- Prevents token loss if engine initialization is delayed

**onPostResume() - Send Token When Engine Ready:**
```kotlin
override fun onPostResume() {
    super.onPostResume()
    val engine = flutterEngine
    // Send token only when Flutter engine is ready
    if (engine != null && pendingToken != null) {
        sendTokenToFlutter(engine)
    }
}
```

**Why `onPostResume()`?**
- Called after activity becomes visible and interactive
- Ensures Flutter engine is fully initialized
- Safe point to communicate with Flutter

**3. Sending Token to Flutter:**

**sendTokenToFlutter() Method:**
```kotlin
private fun sendTokenToFlutter(flutterEngine: FlutterEngine) {
    val token = pendingToken ?: intent.getStringExtra("token")

    if (token != null) {
        try {
            // Use Module POC channel to send token
            MethodChannel(flutterEngine.dartExecutor.binaryMessenger, MODULE_CHANNEL)
                .invokeMethod("onTokenReceived", mapOf("token" to token))
            // Clear pending token after successful send
            pendingToken = null
        } catch (e: Exception) {
            Log.e(TAG, "Error sending token to Flutter: ${e.message}", e)
        }
    }
}
```

**Key Points:**
- Uses `MODULE_CHANNEL` (`com.example.module_poc/channel`)
- Method name: `"onTokenReceived"`
- Payload: `{"token": "your_token_here"}`
- Clears `pendingToken` after successful send
- Error handling for communication failures

**4. Activity Reuse Scenario (onNewIntent):**

**Handling Token When Activity Already Exists:**
```kotlin
override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent) // Update current intent
    
    val token = intent.getStringExtra("token")
    if (token != null) {
        pendingToken = token
        val engine = flutterEngine
        // Send immediately if engine is ready
        if (engine != null) {
            sendTokenToFlutter(engine)
        }
    }
}
```

**When This Happens:**
- Activity launch mode is `singleTop` or `singleTask`
- Activity is already running and new Intent arrives
- Deep linking scenarios
- Token refresh scenarios

### Flutter Side - Receiving Token

**Complete Flutter Implementation:**

```dart
import 'package:flutter/services.dart';

class HomeScreen extends StatefulWidget {
  @override
  _HomeScreenState createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  static const platform = MethodChannel('com.example.module_poc/channel');
  String? token;

  @override
  void initState() {
    super.initState();
    _setupTokenListener();
  }

  void _setupTokenListener() {
    // Listen for token from native
    platform.setMethodCallHandler((call) async {
      if (call.method == 'onTokenReceived') {
        final receivedToken = call.arguments['token'] as String;
        setState(() {
          token = receivedToken;
        });
        // Store token securely
        await _storeToken(receivedToken);
        // Use token for API calls
        _initializeWithToken(receivedToken);
      }
    });
  }

  Future<void> _storeToken(String token) async {
    // Store in secure storage (SharedPreferences, FlutterSecureStorage, etc.)
    // Example: await storage.write(key: 'auth_token', value: token);
  }

  void _initializeWithToken(String token) {
    // Initialize API client with token
    // Make authenticated API calls
    // Update UI based on token
    print('Token received: ${token.substring(0, 20)}...');
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: Text('Home')),
      body: Column(
        children: [
          if (token != null)
            Text('Token: ${token!.substring(0, 20)}...')
          else
            Text('Waiting for token...'),
        ],
      ),
    );
  }
}
```

### Use Cases

**1. Authentication Flow:**
```kotlin
// Native handles OAuth/login
// After successful authentication:
val intent = Intent(this, FlutterScreenActivity::class.java).apply {
    putExtra("token", authToken)
}
startActivity(intent)
```

**2. Token Refresh:**
```kotlin
// When token is refreshed in native:
val intent = Intent(this, FlutterScreenActivity::class.java).apply {
    putExtra("token", newToken)
    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
}
startActivity(intent)
// onNewIntent() handles this
```

**3. Deep Linking:**
```kotlin
// Deep link with token:
val intent = Intent(this, FlutterScreenActivity::class.java).apply {
    putExtra("token", userToken)
    putExtra("route", "/profile")
}
startActivity(intent)
```

### Important Considerations

**1. Timing:**
- Token is sent in `onPostResume()` to ensure Flutter engine is ready
- If engine is cached, token is sent immediately
- If engine is being created, token waits until ready

**2. Error Handling:**
- Try-catch around `invokeMethod` prevents crashes
- Logs errors for debugging
- Token remains in `pendingToken` if send fails

**3. Security:**
- Token is passed via Intent (visible in logs)
- Consider encrypting sensitive tokens
- Clear token from memory after use
- Use secure storage in Flutter

**4. Multiple Tokens:**
- Only one token can be pending at a time
- New token overwrites previous `pendingToken`
- Last token sent wins

### Troubleshooting

**Token Not Received in Flutter:**
1. Check if `setMethodCallHandler` is set up correctly
2. Verify channel name matches: `com.example.module_poc/channel`
3. Check method name: `onTokenReceived`
4. Ensure Flutter engine is initialized before sending
5. Check Logcat for errors: `FlutterScreenActivity`

**Token Sent Multiple Times:**
- `pendingToken` is cleared after successful send
- `onNewIntent` handles activity reuse
- Check if activity is being recreated unnecessarily

**Token Lost:**
- Token is stored in `pendingToken` until engine is ready
- If activity is destroyed before `onPostResume()`, token is lost
- Consider storing token in SharedPreferences for persistence

---

## How .aar File is Used

### 1. **Local .aar File Location**
The Flutter `.aar` file is stored directly in the project:
```
app/libs/smartq_release-1.0.aar
```

### 2. **Dependency Declaration**
In `app/build.gradle.kts`, the `.aar` is loaded from the `libs` directory:
```kotlin
implementation(fileTree("libs") {
    include("*.aar")
})
```

### 3. **Repository Configuration**
The project uses `flatDir` repository in `settings.gradle.kts` to resolve local `.aar` files:
```kotlin
flatDir {
    dirs("app/libs")
}
```

### 4. **Flutter Engine Dependencies**
Explicit Flutter engine dependencies are added from Google's Flutter storage:
```kotlin
// Flutter embedding (required by .aar)
implementation("io.flutter:flutter_embedding_release:1.0.0-18818009497c581ede5d8a3b8b833b81d00cebb7")
// Native libraries for different architectures
implementation("io.flutter:armeabi_v7a_release:1.0.0-18818009497c581ede5d8a3b8b833b81d00cebb7")
implementation("io.flutter:arm64_v8a_release:1.0.0-18818009497c581ede5d8a3b8b833b81d00cebb7")
implementation("io.flutter:x86_64_release:1.0.0-18818009497c581ede5d8a3b8b833b81d00cebb7")
```

### 5. **What's Inside the .aar**
- **classes.jar** - Flutter embedding classes
- **assets/** - Flutter assets (images, fonts, compiled Dart code)
- **libs/** - Native libraries (.so files)
- **AndroidManifest.xml** - Flutter module manifest
- **res/** - Android resources

---

## Files in `app/libs/` Directory

The `app/libs/` directory contains the Flutter module artifacts and metadata files:

### 1. **smartq_release-1.0.aar** (4.8 MB)
**Use Case:** Main Android Archive file containing the compiled Flutter module
- **Primary artifact** used by Gradle during build
- Contains all Flutter code, assets, resources, and native libraries
- Loaded via `fileTree("libs") { include("*.aar") }` in `build.gradle.kts`
- **Required for build** - This is the essential file that gets merged into the APK

### 2. **smartq_release-1.0.module** (5.8 KB)
**Use Case:** Gradle module metadata file
- Contains Gradle-specific metadata about the module
- Includes:
  - Module coordinates (group, module, version)
  - Dependency information (Flutter engine, geolocator, permission_handler)
  - Variant information (API vs Runtime)
  - File checksums for integrity verification
- **Used by Gradle** to understand module structure and dependencies
- Helps Gradle resolve transitive dependencies correctly

### 3. **smartq_release-1.0.pom** (2.1 KB)
**Use Case:** Maven Project Object Model file for dependency resolution
- XML file describing the module in Maven format
- Contains:
  - Module coordinates: `com.example.module_poc:flutter_release:1.0`
  - Declared dependencies:
    - Flutter embedding and native libraries
    - `geolocator_android_release` (for location services)
    - `permission_handler_android_release` (for permissions)
- **Used by Gradle** to understand transitive dependencies
- Enables proper dependency resolution even when using local `.aar` files

### Summary Table

| File | Size | Required | Use Case |
|------|------|----------|----------|
| `smartq_release-1.0.aar` | 4.8 MB | ✅ Yes | Main Flutter module artifact |
| `smartq_release-1.0.module` | 5.8 KB | ✅ Yes* | Gradle metadata |
| `smartq_release-1.0.pom` | 2.1 KB | ✅ Yes* | Maven dependency metadata |

*Required for proper dependency resolution, but Gradle can work without them in some cases.

### Dependencies Declared in Metadata

The `.pom` and `.module` files reveal that the Flutter module depends on:
- **Flutter Engine**: `flutter_embedding_release` + architecture-specific native libs
- **Geolocator Plugin**: For location/GPS functionality (declared in .aar metadata, but commented out in `build.gradle.kts`)
- **Permission Handler Plugin**: For Android runtime permissions (declared in .aar metadata, but commented out in `build.gradle.kts`)

**Note**: The geolocator and permission_handler dependencies are declared in the `.aar` metadata but are currently commented out in `app/build.gradle.kts`. If these features are needed, uncomment those lines.

---

## How Flutter is Used

### 1. **Flutter Activity**
`FlutterScreenActivity` extends `FlutterActivity` to host Flutter UI:
- Located: `app/src/main/java/com/example/client_poc_native/FlutterScreenActivity.kt`
- Registered in `AndroidManifest.xml` as a non-exported activity

### 2. **Flutter Engine Management**
The app implements **engine caching** for performance:
- Uses `FlutterEngineCache` to reuse Flutter engines
- Engine ID: `"flutter_engine"`
- Creates engine on first use, reuses on subsequent launches

### 3. **Navigation Flow**
```
MainActivity (Native Android)
    ↓ [Button Click]
FlutterScreenActivity (Flutter UI)
    ↓ [navigateToNativeScreen with arguments]
NativeDetailsActivity (Native Android)
    ↓ [Back Button / Result]
FlutterScreenActivity (Flutter UI receives result)
    ↓ [goNativeHome]
MainActivity (Native Android)
```

### 4. **Native-Flutter Communication**
**MethodChannel** setup for bidirectional communication:

**Error Handler Channel:**
- Channel: `"com.example.client_poc_native/error_handler"`
- Handles `logError` method calls from Flutter
- Logs errors to Android Logcat

**Navigation Channel:**
- Channel: `"app.navigation"`
- Handles `goNativeHome` method calls from Flutter
- Finishes `FlutterScreenActivity` to return to `MainActivity`

**Module POC Channel:**
- Channel: `"com.example.module_poc/channel"`
- **Flutter → Native**: `navigateToNativeScreen` method
- **Native → Flutter**: `onTokenReceived` method (sends token to Flutter)
- One-way navigation: Flutter → Native with arguments

### 5. **Key Components**

**MainActivity:**
- Entry point with `btnSendToken` button
- Sends token to Flutter via Intent: `putExtra("token", "...")`

**FlutterScreenActivity:**
- Extends `FlutterActivity`
- Engine caching for performance
- Three MethodChannels: Error handler, Navigation, Module POC
- **Token passing**: `onCreate`/`onPostResume`/`onNewIntent` → sends via `onTokenReceived`
- **Route support**: `getInitialRoute()` and `onNewIntent()` handle route navigation

**NativeDetailsActivity:**
- Native Android activity that Flutter can navigate to
- Receives arguments from Flutter (screenName, userId, userName, data)
- Displays received data in the UI
- Simplified implementation: finishes activity on back button press
- Returns to previous screen (FlutterScreenActivity) when finished

### 6. **New Features**

**Token Passing:**
```kotlin
// Native: MainActivity
val intent = Intent(this, FlutterScreenActivity::class.java).apply {
    putExtra("token", "your_token")
}
startActivity(intent)

// Flutter receives via: onTokenReceived method on Module POC channel
```

**Route Navigation:**
```kotlin
// Native: Set initial route
val intent = Intent(this, FlutterScreenActivity::class.java).apply {
    putExtra("route", "/details")
}
startActivity(intent)
```

### 7. **Current Navigation Pattern (Simplified)**

**Current Implementation - One-Way Navigation:**

**Flutter → Native (with arguments):**
1. Flutter calls `navigateToNativeScreen` via Module POC channel
2. Passes arguments: `screenName`, `userId`, `userName`, `data` (nested map)
3. `FlutterScreenActivity` receives the call and extracts arguments
4. Launches `NativeDetailsActivity` with arguments via Intent extras using `startActivity`
5. Returns success immediately to Flutter
6. `NativeDetailsActivity` displays the received data
7. When user presses back, `NativeDetailsActivity` finishes and returns to `FlutterScreenActivity`

**Data Structure (Flutter → Native):**
```dart
// Flutter sends:
{
  'screenName': 'Details',
  'userId': '123',
  'userName': 'John',
  'data': {'key1': 'value1', 'key2': 'value2'}
}
```

**Note**: `NativeDetailsActivity` prepares result data via `setResult()` but it's not currently processed by `FlutterScreenActivity`. The implementation uses a simplified one-way navigation pattern.

### 8. **Previous Bidirectional Data Flow Pattern (Reference)**

**Previous Implementation - Full Bidirectional Communication:**

The previous implementation supported complete bidirectional data flow:

**Flutter → Native (with arguments):**
1. Flutter calls `navigateToNativeScreen` via Module POC channel
2. Passes arguments: `screenName`, `userId`, `userName`, `data` (nested map)
3. `FlutterScreenActivity` receives the call and extracts arguments
4. Launches `NativeDetailsActivity` with arguments via Intent extras using `startActivityForResult`
5. Stores result callback for later use

**Native → Flutter (with result):**
1. User interacts with `NativeDetailsActivity` and presses back button
2. `NativeDetailsActivity` prepares result data in Intent
3. Returns result via `setResult(RESULT_OK, resultIntent)`
4. `FlutterScreenActivity.onActivityResult()` receives the result
5. Extracts all result data and sends to Flutter via MethodChannel callback
6. Flutter receives the result data in the original `navigateToNativeScreen` call

**Previous Data Structure Example (Bidirectional):**
```kotlin
// Flutter sends:
{
  "screenName": "Details",
  "userId": "123",
  "userName": "John",
  "data": {
    "key1": "value1",
    "key2": "value2"
  }
}

// Native returns (previous implementation):
{
  "success": true,
  "message": "Data returned from Native Details Screen",
  "data": "User interacted with native screen and returned",
  "timestamp": 1234567890,
  "originalScreenName": "Details",
  "originalUserId": "123",
  "originalUserName": "John",
  "originalDataKey1": "value1",
  "originalDataKey2": "value2"
}
```

**To restore bidirectional communication**, modify `FlutterScreenActivity` to:
- Use `startActivityForResult` instead of `startActivity`
- Implement `onActivityResult` to handle results
- Store and use the result callback to send data back to Flutter

---

## Code Examples

**Token Passing (See detailed explanation above):**
```kotlin
// Native → Flutter
val intent = Intent(this, FlutterScreenActivity::class.java).apply {
    putExtra("token", "your_token")
}
startActivity(intent)
```

**Flutter receives token:**
```dart
MethodChannel('com.example.module_poc/channel')
  .setMethodCallHandler((call) async {
    if (call.method == 'onTokenReceived') {
      final token = call.arguments['token'];
    }
  });
```

**For complete token passing implementation, see "Token Passing: Native → Flutter" section above.**

---

## Architecture Summary

```
┌─────────────────┐
│  MainActivity   │ (Native Android - Entry Point)
│  (Native UI)    │
└────────┬────────┘
         │ Intent
         ↓
┌─────────────────────────┐
│FlutterScreenActivity    │ (Flutter UI)
│  ┌───────────────────┐  │
│  │  FlutterEngine    │  │ ← .aar from app/libs/
│  │  (Cached)        │  │
│  └───────────────────┘  │
│  ┌───────────────────┐  │
│  │ MethodChannels:   │  │
│  │ • Error Handler   │  │
│  │ • Navigation       │  │ (goNativeHome)
│  │ • Module POC      │  │ (navigateToNativeScreen)
│  └───────────────────┘  │
│  Back Button Handling   │
└────────┬────────────────┘
         │ navigateToNativeScreen(args)
         ↓
┌─────────────────────────┐
│NativeDetailsActivity    │ (Native Android)
│  • Receives arguments    │
│  • Displays data         │
│  • Prepares result*      │
└────────┬────────────────┘
         │ finish() / Back
         ↓
┌─────────────────────────┐
│FlutterScreenActivity    │ (Returns to Flutter)
│  • User continues in     │
│    Flutter UI            │
└────────┬────────────────┘
         │ goNativeHome
         ↓
┌─────────────────┐
│  MainActivity   │ (Returns to native home)
└─────────────────┘

*Result data is prepared but not currently processed
```

---

## Build Process

1. Flutter module is built as `.aar` file (e.g., `smartq_release-1.0.aar`)
2. `.aar` file is placed in `app/libs/` directory
3. Gradle resolves `.aar` from local `libs` directory via `fileTree`
4. Flutter engine dependencies are downloaded from Google's Flutter storage
5. Gradle merges `.aar` contents and engine libraries into final APK

---

## Notes

- **Engine Caching**: Improves performance by reusing Flutter engines across activity launches
- **Local .aar File**: `.aar` file must be placed in `app/libs/` directory before building
- **MethodChannels**: 
  - Error handler channel for logging Flutter errors
  - Navigation channel for Flutter to request returning to native home screen
  - Module POC channel for Flutter to navigate to native screens with arguments and receive results
- **Navigation Pattern**: 
  - **Current**: One-way navigation (Flutter → Native) using `startActivity`
  - Flutter can navigate to native screens (`NativeDetailsActivity`) with arguments
  - Supports complex data structures (nested maps, multiple parameters)
  - Native screen returns to Flutter when finished
- **Token & Route Support**:
  - Native can pass tokens to Flutter via Intent extras
  - Supports custom initial routes and dynamic route navigation
  - Handles activity reuse scenarios via `onNewIntent`
- **Back Button Handling**: Custom implementation delegates to Flutter navigation first, then falls back to finishing activity
- **Flutter Assets**: All Flutter assets are bundled within the `.aar` file
- **Architecture Support**: Includes native libraries for ARM (32/64-bit) and x86_64 architectures

