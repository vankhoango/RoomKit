# Room 3 release and R8 validation

Release builds enable code and resource shrinking. No RoomKit-specific keep rules are added initially. The RoomKit compiler is a build-time dependency, not an APK runtime dependency.

## Local validation (PowerShell)

```powershell
.\gradlew.bat :roomkit-sample:assembleRelease -Proomkit.localReleaseSmoke=true --no-build-cache --console=plain
Get-Item roomkit-sample\build\outputs\mapping\release\mapping.txt
Get-ChildItem roomkit-sample\build\outputs\apk\release\*.apk
adb install -r roomkit-sample/build/outputs/apk/release/roomkit-sample-release.apk
adb shell am start -n net.khoango.roomkit.sample/.MainActivity
```

Confirm minifyReleaseWithR8 ran. On a disposable test device, launch the app, add two entries, confirm inserted IDs and reactive list updates, rotate, force stop and reopen, confirm persistence. Check logcat for exceptions, particularly missing generated implementations. Do not uninstall or clear data on a device with important data. If signatures differ, use a disposable device or emulator.

Inspect mapping.txt for the generated database and implementation names; absence of a DAO name alone is not a failure because R8 may optimize it away. Do not add blanket keep rules. Debug signing is opt-in and for local tests only. Never distribute this APK.

The existing 102 JVM and 105 debug instrumentation tests remain unchanged. Manual release smoke testing is separate and does not prove every query works in a minified build. No release instrumentation or actual R8 execution was performed when preparing this patch.
