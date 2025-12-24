package com.example.client_poc_native

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.embedding.engine.FlutterEngineCache
import io.flutter.embedding.engine.dart.DartExecutor
import io.flutter.plugin.common.MethodChannel

class FlutterScreenActivity : FlutterActivity() {
    private val TAG = "FlutterScreenActivity"

    // Existing error channel
    private val ERROR_CHANNEL = "com.example.client_poc_native/error_handler"

    // 🔗 Navigation channel for Flutter -> Android
    private val NAV_CHANNEL = "app.navigation"

    // Channel for module_poc navigation (matching module_poc pattern)
    private val MODULE_CHANNEL = "com.example.module_poc/channel"

    private val ENGINE_ID = "flutter_engine"
    private var pendingToken: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingToken = intent.getStringExtra("token")
    }

    override fun onPostResume() {
        super.onPostResume()
        val engine = flutterEngine
        if (engine != null && pendingToken != null) {
            sendTokenToFlutter(engine)
        }
    }

    override fun provideFlutterEngine(context: Context): FlutterEngine? {
        // Check if engine already exists in cache
        val cachedEngine = FlutterEngineCache.getInstance().get(ENGINE_ID)
        if (cachedEngine != null) {
            Log.d(TAG, "Using cached Flutter engine")
            return cachedEngine
        }

        // Create and cache a new Flutter engine
        Log.d(TAG, "Creating new Flutter engine")
        val newEngine = FlutterEngine(context)
        newEngine.dartExecutor.executeDartEntrypoint(
            DartExecutor.DartEntrypoint.createDefault()
        )
        FlutterEngineCache.getInstance().put(ENGINE_ID, newEngine)
        return newEngine
    }

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)
        Log.d(TAG, "Configuring Flutter engine")

        // Register all Flutter plugins (including permission_handler)
        // This is required when manually creating FlutterEngine
        // Try to find and register GeneratedPluginRegistrant using reflection
        // since it might be in different packages depending on the Flutter module
        try {
            // Try standard package first
            val standardRegistrant = try {
                Class.forName("io.flutter.plugins.GeneratedPluginRegistrant")
            } catch (e: ClassNotFoundException) {
                null
            }

            // Try Flutter module package
            val moduleRegistrant = try {
                Class.forName("com.example.module_poc.GeneratedPluginRegistrant")
            } catch (e: ClassNotFoundException) {
                null
            }

            when {
                standardRegistrant != null -> {
                    try {
                        val registerMethod =
                            standardRegistrant.getMethod("registerWith", FlutterEngine::class.java)
                        registerMethod.invoke(null, flutterEngine)
                        Log.d(TAG, "Flutter plugins registered successfully (standard package)")
                    } catch (e: java.lang.reflect.InvocationTargetException) {
                        // Handle case where some plugins are missing (e.g., fluttertoast)
                        val cause = e.cause
                        if (cause is NoClassDefFoundError || cause is ClassNotFoundException) {
                            Log.w(
                                TAG,
                                "Some Flutter plugins are missing from classpath: ${cause.message}"
                            )
                            Log.w(
                                TAG, "This is expected if not all plugin AARs are included. " +
                                        "Missing plugins will not be available, but others (like permission_handler) may still work."
                            )
                            // Try to manually register permission_handler as a fallback
                            registerPermissionHandlerManually(flutterEngine)
                        } else {
                            throw e
                        }
                    }
                }

                moduleRegistrant != null -> {
                    try {
                        val registerMethod =
                            moduleRegistrant.getMethod("registerWith", FlutterEngine::class.java)
                        registerMethod.invoke(null, flutterEngine)
                        Log.d(TAG, "Flutter plugins registered successfully (module package)")
                    } catch (e: java.lang.reflect.InvocationTargetException) {
                        // Handle case where some plugins are missing (e.g., fluttertoast)
                        val cause = e.cause
                        if (cause is NoClassDefFoundError || cause is ClassNotFoundException) {
                            Log.w(
                                TAG,
                                "Some Flutter plugins are missing from classpath: ${cause.message}"
                            )
                            Log.w(
                                TAG, "This is expected if not all plugin AARs are included. " +
                                        "Missing plugins will not be available, but others (like permission_handler) may still work."
                            )
                            // Try to manually register permission_handler as a fallback
                            registerPermissionHandlerManually(flutterEngine)
                        } else {
                            throw e
                        }
                    }
                }

                else -> {
                    Log.e(
                        TAG,
                        "GeneratedPluginRegistrant not found in standard or module packages. " +
                                "Plugins may not be registered. Check that the Flutter AAR includes GeneratedPluginRegistrant."
                    )
                    // Try to manually register permission_handler as a fallback
                    registerPermissionHandlerManually(flutterEngine)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error registering Flutter plugins: ${e.message}", e)
            // Try to manually register permission_handler as a fallback
            registerPermissionHandlerManually(flutterEngine)
        }

        // Existing error handling channel
        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, ERROR_CHANNEL)
            .setMethodCallHandler { call, result ->
                when (call.method) {
                    "logError" -> {
                        val error = call.argument<String>("error")
                        val stackTrace = call.argument<String>("stackTrace")
                        Log.e(TAG, "Flutter Error: $error")
                        if (stackTrace != null) {
                            Log.e(TAG, "Stack trace: $stackTrace")
                        }
                        result.success(null)
                    }

                    else -> result.notImplemented()
                }
            }

        // ✅ Navigation channel: Flutter asks Android to go back to native home
        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, NAV_CHANNEL)
            .setMethodCallHandler { call, result ->
                when (call.method) {
                    "goNativeHome" -> {
                        Log.d(TAG, "goNativeHome received from Flutter")
                        // Finish this activity to reveal native home (MainActivity or previous)
                        finish()
                        result.success(null)
                    }

                    else -> result.notImplemented()
                }
            }

        // ✅ Module POC channel: Handle navigateToNativeScreen with arguments
        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, MODULE_CHANNEL)
            .setMethodCallHandler { call, result ->
                when (call.method) {
                    "navigateToNativeScreen" -> {
                        val arguments = call.arguments as? Map<*, *>
                        Log.d(
                            TAG,
                            "navigateToNativeScreen received from Flutter with arguments: $arguments"
                        )
                        navigateToNativeScreen(arguments)
                        result.success(null)
                    }

                    else -> result.notImplemented()
                }
            }

    }

    /**
     * Manually register permission_handler plugin as a fallback
     * when GeneratedPluginRegistrant fails due to missing dependencies
     */
    private fun registerPermissionHandlerManually(flutterEngine: FlutterEngine) {
        try {
            // Try to find and register PermissionHandlerPlugin manually
            // For Flutter embedding v2, plugins implement FlutterPlugin interface
            val permissionHandlerClass =
                Class.forName("com.baseflow.permissionhandler.PermissionHandlerPlugin")
            val pluginInstance = permissionHandlerClass.getDeclaredConstructor().newInstance()

            // Register via FlutterEngine's plugin registry
            flutterEngine.plugins.add(pluginInstance as io.flutter.embedding.engine.plugins.FlutterPlugin)
            Log.d(TAG, "Permission handler plugin registered manually")
        } catch (e: ClassNotFoundException) {
            Log.w(
                TAG,
                "PermissionHandlerPlugin class not found. Make sure permission_handler AAR is included."
            )
        } catch (e: ClassCastException) {
            Log.w(TAG, "PermissionHandlerPlugin does not implement FlutterPlugin interface")
        } catch (e: Exception) {
            Log.w(TAG, "Failed to manually register permission handler: ${e.message}")
        }
    }

    /**
     * Send token to Flutter HomeScreen via MethodChannel
     * Following module_poc pattern
     */
    private fun sendTokenToFlutter(flutterEngine: FlutterEngine) {
        val token = pendingToken ?: intent.getStringExtra("token")

        if (token != null) {
            try {
                MethodChannel(flutterEngine.dartExecutor.binaryMessenger, MODULE_CHANNEL)
                    .invokeMethod("onTokenReceived", mapOf("token" to token))
                pendingToken = null
            } catch (e: Exception) {
                Log.e(TAG, "Error sending token to Flutter: ${e.message}", e)
            }
        }
    }

    /**
     * Navigate to native Android screen with arguments
     * Following module_poc pattern
     */
    private fun navigateToNativeScreen(arguments: Map<*, *>?) {
        val intent = Intent(this, NativeDetailsActivity::class.java).apply {
            // Pass arguments to native activity
            arguments?.let {
                putExtra("screenName", it["screenName"] as? String)
                putExtra("userId", it["userId"] as? String)
                putExtra("userName", it["userName"] as? String)
                // For nested data, serialize to JSON or use Bundle
                val dataMap = it["data"] as? Map<*, *>
                dataMap?.let { data ->
                    putExtra("data_key1", data["key1"] as? String)
                    putExtra("data_key2", data["key2"] as? String)
                }
            }
        }
        startActivity(intent)
    }

    /**
     * Physical back button behavior:
     * - First, let Flutter try to pop its own route stack.
     * - If Flutter cannot handle it (at root), finish and show native home.
     */
    override fun onBackPressed() {
        val engine = flutterEngine
        if (engine != null) {
            engine.navigationChannel.popRoute()
        } else {
            super.onBackPressed()
        }
    }

    override fun getInitialRoute(): String? {
        // Check if a specific route was passed via intent (e.g., from NativeDetailsActivity)
        val route = intent.getStringExtra("route")
        if (route != null) {
            Log.d(TAG, "Navigating to Flutter route: $route")
            return route
        }
        // Return null to use default route
        return null
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)

        val token = intent.getStringExtra("token")
        if (token != null) {
            pendingToken = token
            val engine = flutterEngine
            if (engine != null) {
                sendTokenToFlutter(engine)
            }
        }

        val route = intent.getStringExtra("route")
        if (route != null) {
            val engine = flutterEngine
            if (engine != null) {
                engine.navigationChannel.pushRoute(route)
            }
        }
    }
}
