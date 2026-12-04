## Unreleased

* android: add `createFragmentArguments()` and `getEngineId()` so Jetpack Compose hosts can show the
  Flutter screen with `AndroidFragment` (see README, "Android with Jetpack Compose")
* android: `clearFragment()` no longer throws when called after the Activity saved its state or was
  destroyed (e.g. from a Compose `onRelease` during rotation)
* android: a fragment being destroyed no longer clears the `lastview` of the fragment that replaced it

## 1.0.0

* stable release

## 0.0.1-beta.5

* add support for web
* add handovers generated based on protobuf specs

## 0.0.1-beta.4

* update some pub.dev information

## 0.0.1-beta.3

* update some pub.dev information

## 0.0.1-beta.2

* update some pub.dev information

## 0.0.1-beta.1

* Initial release.
