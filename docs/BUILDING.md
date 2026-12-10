# Building Spaces

## One-time setup (Linux)

Needs JDK 21.

```bash
mkdir -p $HOME/android-sdk/cmdline-tools && cd $HOME/android-sdk
curl -sSLo clt.zip https://dl.google.com/android/repository/commandlinetools-linux-9862592_latest.zip
unzip -q clt.zip -d cmdline-tools && mv cmdline-tools/cmdline-tools cmdline-tools/latest && rm clt.zip
yes | cmdline-tools/latest/bin/sdkmanager --licenses
cmdline-tools/latest/bin/sdkmanager "platforms;android-37.2" "platforms;android-36" "build-tools;37.0.0" "platform-tools"
```

Then, in the repository root, create `local.properties` with `sdk.dir=/absolute/path/to/android-sdk`.

## Build and test

```bash
./gradlew test assembleDebug
```

The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`.

Robolectric's large test jars come from Google's mirror of Maven Central
(`maven-central.storage-download.googleapis.com`), because Maven Central limits
downloads of them per IP address.

## Install on the phone

With USB debugging on: `adb install -r app/build/outputs/apk/debug/app-debug.apk`.
Or copy the APK to the phone, open it, and allow installs from that app.
Then press Home and choose **Spaces**, or go to Settings › Apps › Default apps › Home app.
