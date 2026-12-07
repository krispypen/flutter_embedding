# Flutter Embedding CLI

A command-line tool for generating modules that allow embedding Flutter into native iOS, Android, React Native, Web (React), and Web (Angular) applications.

## Screenshot

![Screenshot 1](https://raw.githubusercontent.com/krispypen/flutter_embedding/main/assets/counter_embedding.png)

![Screenshot 2](https://raw.githubusercontent.com/krispypen/flutter_embedding/main/assets/demo.gif)

## Live Demo

[Live Demo](https://krispypen.github.io/flutter_embedding/#demo)

## Why Flutter Embedding CLI?

Flutter's official "add-to-app" approach is notoriously complex and painful to set up. It requires manual configuration of build systems, managing framework dependencies across platforms, and writing boilerplate communication code — all of which is error-prone and time-consuming.

**Flutter Embedding CLI eliminates this pain.** With a single command, it generates production-ready modules for any target platform, complete with:

- ✅ Pre-configured build setup and dependency management
- ✅ Type-safe communication between Flutter and host using Protocol Buffers
- ✅ Ready-to-use example apps for immediate testing
- ✅ Proper packaging (CocoaPods and/or Swift Package Manager for iOS, AAR for Android, npm packages for web)

Stop wrestling with build configurations. Start shipping features.

## Why Protocol Buffers Instead of Pigeon?

Flutter's official [Pigeon](https://pub.dev/packages/pigeon) package is great for type-safe communication, but it only supports generating code for native Android and iOS platforms. This is a significant limitation when you want to embed Flutter in **web applications** or **React Native**.

**Flutter Embedding CLI uses Protocol Buffers** because:

- **Universal platform support** — Proto files generate Dart code plus native code for *all* requested host platforms: iOS (Swift), Android (Java), React Native (TypeScript), React Web (TypeScript), and Angular Web (TypeScript). One definition, all platforms.

- **Built on gRPC foundations** — The communication layer hooks into the gRPC serialization system. Messages are converted to bytes and sent over the platform channel (iOS/Android), the embedding channel (React Native), or JS interop (Web). This proven approach handles complex data types reliably.

- **Excellent backward compatibility** — Protocol Buffers have well-established rules for evolving message schemas. You can add new fields, deprecate old ones, and maintain compatibility between different versions of your Flutter module and host apps.

## Overview

This CLI tool helps developers create the module and example applications for integrating Flutter modules into existing native mobile and web applications. It supports the following platforms:

- **iOS** - Native iOS framework with CocoaPods and/or Swift Package Manager integration
- **Android** - Android Archive (AAR) module
- **React Native** - Cross-platform React Native module
- **Web (React)** - React web component module
- **Web (Angular)** - Angular web component module

The tool uses **Protocol Buffers (proto files)** to define type-safe communication between the host platform and Flutter, enabling seamless handover of data and method calls.

## Installation

Add this to your package's `pubspec.yaml` file:

```yaml
dependencies:
  flutter_embedding: ^0.0.1-beta.2

dev_dependencies:
  flutter_embedding_cli: ^0.0.1-beta.2
```

## Configuration

### pubspec.yaml Requirements

Your Flutter module's `pubspec.yaml` must include the `flutter_embedding` configuration section and the standard Flutter module configuration:

```yaml
flutter_embedding:
  # Required: Unique identifier for your module
  package_name: com.example.counter_module
  
  # Required: Display name for the embedding (used in generated code)
  name: CounterEmbedding
  
  # Optional: Module name (defaults to {project_name}_module)
  module_name: counter_embedding
  
  # Proto handovers configuration - defines communication between Flutter and host
  handovers:
    # Proto files defining services that Flutter can call on the host
    to_host:
      - handovers_to_host_service.proto
    # Proto files defining services that the host can call on Flutter
    to_flutter:
      - handovers_to_flutter_service.proto
    # Message type used to pass initial parameters when launching Flutter
    start_params: StartParams
  
  # Platform-specific configuration (all optional)
  ios:
    # Optional: dependency manager to generate iOS SDK packaging (and example
    # app) for. Defaults to cocoapods. Supported values:
    # - cocoapods: per-configuration Frameworks.zip files with podspecs and a
    #   podhelper (Debug frameworks in Debug builds, Release in Release builds)
    # - swift_package_manager: a local Swift package with hybrid xcframeworks
    #   (Release slice on devices, Debug slice on simulators)
    package_manager: cocoapods
    example:
      bundle_identifier: com.example.ios.app
      display_name: My iOS App
      brick_patch: embedding/example_patch_bricks/ios
  
  android:
    example:
      package_name: com.example.android.app
      brick_patch: embedding/example_patch_bricks/android
  
  react_native:
    # Optional: defaults to {module_name}-react-native
    package_name: my-react-native-module
    example:
      brick_patch: embedding/example_patch_bricks/react-native
  
  web_react:
    # Optional: defaults to {module_name}-react
    package_name: my-react-module
    example:
      brick_patch: embedding/example_patch_bricks/web-react
  
  web_angular:
    # Optional: defaults to {module_name}-angular
    package_name: my-angular-module
    example:
      brick_patch: embedding/example_patch_bricks/web-angular

flutter:
  module:
    androidX: true
    androidPackage: com.example.flutter_module
    iosBundleIdentifier: com.example.flutterModule
```

### Proto Files for Handover Communication

Proto files define the communication contract between your Flutter module and the host platform. Place your proto files in `embedding/protos/`.

- **`handovers_to_host_service.proto`** - Define services that Flutter can call on the host (e.g., get host info, request exit)
- **`handovers_to_flutter_service.proto`** - Define services that the host can call on Flutter (e.g., change language, change theme), plus the `StartParams` message for initial parameters

See [`packages/example_module/embedding/protos/`](../example_module/embedding/protos/) for complete examples.

The CLI automatically generates platform-specific code from these proto files using `protoc`.

## Usage

The CLI provides a single command with multiple subcommands:

```bash
dart run flutter_embedding_cli:generate [options] <command> [arguments]
```

### Commands

#### iOS Module Generation

Generate iOS Flutter module and optionally create an example app:

```bash
dart run flutter_embedding_cli:generate ios [--example] [--verbose] [--zip] [--zip-password <password>] [--codesign-identity <identity>]
```

**Options:**
- `--example`, `-e`: Generate an example iOS app alongside the module
- `--verbose`, `-v`: Show verbose output
- `--zip`: Create a distributable `ios_sdk.zip` archive (see [SDK Zip Archives](#sdk-zip-archives))
- `--zip-password`: Password-protect the zip archive (requires `--zip`)
- `--codesign-identity`: Code signing identity (certificate name such as `"Apple Distribution: Company (TEAMID)"`, or its SHA-1) to sign the generated xcframeworks with. App Store Connect rejects apps that embed commonly used third-party SDKs (Flutter, `connectivity_plus`, `share_plus`, ...) from unsigned xcframeworks (ITMS-91065), so pass this for any SDK that ends up in an App Store or TestFlight build. The identity must be available in the keychain.

**What it does:**
1. Generates a Flutter module plugin with Swift handover services from proto files
2. Builds the Flutter iOS frameworks (xcframeworks per build configuration)
3. If `--codesign-identity` is specified, signs the xcframeworks that are not signed yet (Flutter.xcframework keeps Google's signature, except for the hybrid one in the Swift package, which is recombined and therefore re-signed)
4. With `ios.package_manager: cocoapods` (the default): zips the frameworks per configuration and generates Podspec files and a Pod helper, so the host app links the Debug frameworks in Debug builds and the Release frameworks in Release builds
5. With `ios.package_manager: swift_package_manager`: generates a local Swift package in `embedding/ios/sdk/FlutterEmbeddingModule/` containing hybrid xcframeworks (Release slice for physical devices, Debug slice for simulators, since SPM cannot switch frameworks per build configuration) and a `Package.swift` exposing them as a single `FlutterEmbeddingModule` library product
6. If `--example` is specified, creates a complete example iOS app matching the configured package manager: a Podfile-based app (run `pod install` and open the `.xcworkspace`), or an app whose Xcode project references the local Swift package directly (just open the `.xcodeproj`)
7. If `--zip` is specified, creates `embedding/ios/ios_sdk.zip`

#### Android Module Generation

Generate Android Flutter module and optionally create an example app:

```bash
dart run flutter_embedding_cli:generate android [--example] [--verbose] [--zip] [--zip-password <password>]
```

**Options:**
- `--example`, `-e`: Generate an example Android app alongside the module
- `--verbose`, `-v`: Show verbose output
- `--zip`: Create a distributable `android_sdk.zip` archive (see [SDK Zip Archives](#sdk-zip-archives))
- `--zip-password`: Password-protect the zip archive (requires `--zip`)

**What it does:**
1. Generates a Flutter module plugin with Java handover services from proto files
2. Builds the Flutter Android Archive (AAR)
3. If `--example` is specified, creates a complete example Android app
4. If `--zip` is specified, creates `embedding/android/android_sdk.zip`

#### React Native Module Generation

Generate React Native Flutter module and optionally create an example app:

```bash
dart run flutter_embedding_cli:generate react-native [--example] [--verbose] [--zip] [--zip-password <password>]
```

**Options:**
- `--example`, `-e`: Generate an example React Native app alongside the module
- `--verbose`, `-v`: Show verbose output
- `--zip`: Create a distributable `react-native_sdk.zip` archive (see [SDK Zip Archives](#sdk-zip-archives))
- `--zip-password`: Password-protect the zip archive (requires `--zip`)

**What it does:**
1. Generates the React Native module structure with TypeScript handover services
2. Builds both Android AAR and iOS framework
3. Copies Flutter artifacts to the appropriate platform directories
4. Generates ZIP files and Podspecs for iOS
5. Runs npm install, ci, and pack commands (packaging the module)
6. If `--example` is specified, creates a complete example React Native app
7. If `--zip` is specified, creates `embedding/react-native/react-native_sdk.zip`

#### Web React Module Generation

Generate a React web module and optionally create an example app:

```bash
dart run flutter_embedding_cli:generate web-react [--example] [--verbose] [--zip] [--zip-password <password>]
```

**Options:**
- `--example`, `-e`: Generate an example React web app alongside the module
- `--verbose`, `-v`: Show verbose output
- `--zip`: Create a distributable `web-react_sdk.zip` archive (see [SDK Zip Archives](#sdk-zip-archives))
- `--zip-password`: Password-protect the zip archive (requires `--zip`)

**What it does:**
1. Generates the React web module structure with TypeScript handover services
2. Builds Flutter for web with source maps
3. Runs npm install, ci, build, and pack commands
4. If `--example` is specified, creates a complete example React web app
5. If `--zip` is specified, creates `embedding/web-react/web-react_sdk.zip`

#### Web Angular Module Generation

Generate an Angular web module and optionally create an example app:

```bash
dart run flutter_embedding_cli:generate web-angular [--example] [--verbose] [--zip] [--zip-password <password>]
```

**Options:**
- `--example`, `-e`: Generate an example Angular web app alongside the module
- `--verbose`, `-v`: Show verbose output
- `--zip`: Create a distributable `web-angular_sdk.zip` archive (see [SDK Zip Archives](#sdk-zip-archives))
- `--zip-password`: Password-protect the zip archive (requires `--zip`)

**What it does:**
1. Generates the Angular web module structure with TypeScript handover services
2. Builds Flutter for web with source maps
3. Runs npm install, build, and pack commands
4. If `--example` is specified, creates a complete example Angular web app
5. If `--zip` is specified, creates `embedding/web-angular/web-angular_sdk.zip`

### SDK Zip Archives

Every command supports `--zip` to bundle the generated artifacts into a single distributable archive, created in the platform's `embedding/<platform>/` directory. The archive contains the module/sdk artifacts plus the example app (when present), while regenerable dependency and build directories are excluded:

| Command | Archive | Contents | Excluded |
|---|---|---|---|
| `ios` | `ios_sdk.zip` | `example/`, `sdk/` | `example/Pods/` |
| `android` | `android_sdk.zip` | `example/`, `sdk/` | `example/.gradle/`, `example/.kotlin/`, `example/build/`, `example/app/build/` |
| `react-native` | `react-native_sdk.zip` | `example/`, `module/<package>-<version>.tgz` | `example/node_modules/`, `example/ios/Pods/`, `example/android/{.gradle,build,app/build}/` |
| `web-react` | `web-react_sdk.zip` | `example/`, `module/<package>-<version>.tgz` | `example/node_modules/`, `example/build/`, `example/dist/` |
| `web-angular` | `web-angular_sdk.zip` | `example/`, `module/<package>-<version>.tgz` | `example/node_modules/`, `example/.angular/`, `example/dist/` |

The unzipped layout preserves the relative paths the example apps rely on (e.g. the React Native example installs the module from `../module/<package>-<version>.tgz`, the Android example resolves the Maven repo at `../sdk/host/outputs/repo`), so a recipient can unzip and build the example right away after restoring the excluded dependencies (`pod install`, `npm install`, ...).

With `--zip-password <password>` the archive is protected using zip's classic password protection (`zip -P`). Note that this is ZipCrypto encryption: good enough to keep casual eyes out of a customer deliverable, but not strong cryptography. Any existing archive is replaced on each run.

### Multiple Views (Web Only)

Web platforms (React and Angular) support **multiple Flutter views** within the same application. This allows you to:

- Dynamically add and remove Flutter views at runtime
- Run multiple independent Flutter instances side by side
- Each view has its own handover service client for independent communication

The Flutter engine is initialized once with `multiViewEnabled: true`, and each `FlutterEmbeddingView` component manages its own view instance. Views can be added and removed dynamically while sharing the same Flutter engine.

## Output Structure

All generated artifacts are placed in the `embedding/` directory:

### Flutter Module Plugin

- `embedding/{module_name}/` - Generated Flutter plugin with handover services

### iOS

- `embedding/ios/sdk/` - iOS framework and CocoaPods files
- `embedding/ios/sdk/FlutterEmbeddingModule/` - Local Swift package (if `ios.package_manager` is `swift_package_manager`)
- `embedding/ios/example/` - Example iOS app (if `--example` flag used)
- `embedding/ios/ios_sdk.zip` - Distributable archive (if `--zip` flag used)

### Android

- `embedding/android/sdk/` - Android AAR files
- `embedding/android/example/` - Example Android app (if `--example` flag used)
- `embedding/android/android_sdk.zip` - Distributable archive (if `--zip` flag used)

### React Native

- `embedding/react-native/module/` - React Native module package
- `embedding/react-native/example/` - Example React Native app (if `--example` flag used)
- `embedding/react-native/react-native_sdk.zip` - Distributable archive (if `--zip` flag used)

### Web React

- `embedding/web-react/module/` - React web module package
- `embedding/web-react/example/` - Example React web app (if `--example` flag used)
- `embedding/web-react/web-react_sdk.zip` - Distributable archive (if `--zip` flag used)

### Web Angular

- `embedding/web-angular/module/` - Angular web module package
- `embedding/web-angular/example/` - Example Angular web app (if `--example` flag used)
- `embedding/web-angular/web-angular_sdk.zip` - Distributable archive (if `--zip` flag used)

## Patch Bricks

You can customize the generated example apps using Mason patch bricks. Specify the path to your custom brick in the `flutter_embedding` configuration:

```yaml
flutter_embedding:
  ios:
    example:
      brick_patch: embedding/example_patch_bricks/ios
  android:
    example:
      brick_patch: embedding/example_patch_bricks/android
```

The patch brick will be applied after the base example app is generated, allowing you to add custom code or modify generated files.

The base Android example app has a View-based `MainActivity` and is set up for Jetpack Compose (Compose
compiler plugin and libraries, including `androidx.fragment:fragment-compose`), so a patch brick can replace
`MainActivity.kt` with a Compose one. See `example_module/embedding/example_patch_bricks/android-compose`: it
shows the Flutter screen with `AndroidFragment`, as described in the `flutter_embedding` README ("Android
with Jetpack Compose").

## Prerequisites

- Flutter SDK
- For iOS: Xcode and CocoaPods
- For Android: Android SDK
- For React Native: Node.js and npm
- For Web: Node.js and npm
- Protocol Buffers compiler (`protoc`) with language-specific plugins:

```bash
dart pub global activate protoc_plugin 20.0.1
brew install protoc-gen-js protoc-gen-doc swift-protobuf grpc-swift protoc-gen-grpc-web protoc-gen-grpc-java
npm install -g "@protobuf-ts/plugin"
```

## License

MIT License
