# Builds with the tools in ..\..\tools; nothing needs to be on PATH.
# Usage: .\build.ps1                (tests, then the APK)
#        .\build.ps1 :engine:test   (any Gradle task)
$tools = Resolve-Path "$PSScriptRoot\..\..\tools"
$env:JAVA_HOME = "$tools\jdk"
$env:GRADLE_USER_HOME = "$tools\gradle-home"
$tasks = if ($args.Count) { $args } else { @(":engine:test", ":app:testDebugUnitTest", ":app:assembleRelease") }
& "$tools\gradle\bin\gradle.bat" -p $PSScriptRoot --console=plain @tasks
exit $LASTEXITCODE
