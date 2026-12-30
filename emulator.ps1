# Starts the virtual phone in ..\..\tools and installs the latest build on it.
$tools = Resolve-Path "$PSScriptRoot\..\..\tools"
$env:ANDROID_HOME = "$tools\android-sdk"
$env:ANDROID_AVD_HOME = "$tools\avd"
$adb = "$env:ANDROID_HOME\platform-tools\adb.exe"
Start-Process "$env:ANDROID_HOME\emulator\emulator.exe" "-avd chef -port 5554 -no-snapshot -no-boot-anim -no-metrics"
& $adb -s emulator-5554 wait-for-device
while ((& $adb -s emulator-5554 shell getprop sys.boot_completed) -ne "1") { Start-Sleep 2 }
& $adb -s emulator-5554 install -r "$PSScriptRoot\app\build\outputs\apk\release\app-release.apk"
& $adb -s emulator-5554 shell am start -n app.chef.cook/.MainActivity
