# How to Inspect the Flutter .aar File

## Location of the .aar File

The Flutter .aar file is located at:
```
/Users/Vignesh.Prakash/Downloads/work/projects/module_poc/build/host/outputs/repo/com/example/module_poc/flutter_release/1.0/flutter_release-1.0.aar
```

## What is an .aar File?

An `.aar` (Android Archive) file is essentially a ZIP file containing:
- **classes.jar** - Compiled Java/Kotlin classes
- **AndroidManifest.xml** - Android manifest
- **res/** - Resources (layouts, drawables, values, etc.)
- **R.txt** - Resource IDs
- **assets/** - Asset files (including Flutter assets)
- **libs/** - Native libraries (.so files)
- **proguard.txt** - ProGuard rules

## Methods to Inspect the .aar File

### Method 1: Extract and Browse (Recommended)

```bash
# Navigate to the .aar location
cd /Users/Vignesh.Prakash/Downloads/work/projects/module_poc/build/host/outputs/repo/com/example/module_poc/flutter_release/1.0/

# Create a directory to extract
mkdir -p flutter_release_extracted

# Extract the .aar file (it's a ZIP file)
unzip flutter_release-1.0.aar -d flutter_release_extracted

# Browse the extracted contents
cd flutter_release_extracted
ls -la
```

### Method 2: Use Android Studio

1. In Android Studio, go to **File → Project Structure → Dependencies**
2. Find `flutter_release` dependency
3. Right-click → **Show in Explorer** (or **Reveal in Finder** on Mac)
4. The .aar will be in the Gradle cache

### Method 3: Check Gradle Cache

After building, Gradle caches the .aar file. Find it at:
```bash
~/.gradle/caches/modules-2/files-2.1/com.example.module_poc/flutter_release/1.0/
```

### Method 4: List Contents Without Extracting

```bash
# View contents of .aar without extracting
unzip -l /Users/Vignesh.Prakash/Downloads/work/projects/module_poc/build/host/outputs/repo/com/example/module_poc/flutter_release/1.0/flutter_release-1.0.aar
```

## What to Look For

### 1. Flutter Assets
```bash
# Check Flutter assets
unzip -l flutter_release-1.0.aar | grep "flutter_assets"
```

### 2. AndroidManifest.xml
```bash
# Extract and view manifest
unzip -p flutter_release-1.0.aar AndroidManifest.xml | xmllint --format -
```

### 3. Classes (decompile if needed)
```bash
# Extract classes.jar
unzip -j flutter_release-1.0.aar classes.jar -d extracted_classes/

# Use jadx or other decompiler to view Java/Kotlin code
# jadx extracted_classes/classes.jar
```

### 4. Native Libraries
```bash
# Check for .so files
unzip -l flutter_release-1.0.aar | grep "\.so$"
```

## Quick Inspection Script

Create a script to quickly inspect:

```bash
#!/bin/bash
AAR_FILE="/Users/Vignesh.Prakash/Downloads/work/projects/module_poc/build/host/outputs/repo/com/example/module_poc/flutter_release/1.0/flutter_release-1.0.aar"
EXTRACT_DIR="./aar_inspection"

echo "Extracting .aar file..."
unzip -q "$AAR_FILE" -d "$EXTRACT_DIR"

echo "\n=== Contents ==="
ls -la "$EXTRACT_DIR"

echo "\n=== AndroidManifest.xml ==="
if [ -f "$EXTRACT_DIR/AndroidManifest.xml" ]; then
    cat "$EXTRACT_DIR/AndroidManifest.xml"
fi

echo "\n=== Flutter Assets ==="
find "$EXTRACT_DIR" -name "flutter_assets" -type d

echo "\n=== Native Libraries ==="
find "$EXTRACT_DIR" -name "*.so"
```

## Important Notes

1. **.aar is a ZIP file** - You can rename it to `.zip` and extract with any archive tool
2. **Flutter code is compiled** - The Dart code is compiled to native code, not readable as source
3. **Assets are readable** - Flutter assets (images, fonts, etc.) are in readable format
4. **Manifest is readable** - AndroidManifest.xml can be viewed (may be binary XML, use `aapt` to decode)

## Tools for Decompilation

If you need to see the actual code:
- **jadx** - Java/Kotlin decompiler: `jadx classes.jar`
- **apktool** - Android APK/AAR tool: `apktool d flutter_release-1.0.aar`
- **dex2jar** - Convert DEX to JAR for decompilation





