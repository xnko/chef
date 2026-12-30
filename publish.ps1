# Builds the version for everyone: tests, then an APK signed with Chef's own key, for real phones only.
# Usage: .\publish.ps1    Result: ..\..\release\<version>\Chef.apk and its checksum.
$ErrorActionPreference = "Stop"
$tools = Resolve-Path "$PSScriptRoot\..\..\tools"
$version = [regex]::Match((Get-Content "$PSScriptRoot\app\build.gradle.kts" -Raw), 'versionName = "(.+?)"').Groups[1].Value
$out = "$PSScriptRoot\..\..\release\$version"
& "$PSScriptRoot\build.ps1" :engine:test :app:testDebugUnitTest :app:assembleRelease "-Ppublic"
if ($LASTEXITCODE) { exit $LASTEXITCODE }
New-Item -ItemType Directory -Force $out | Out-Null
$apk = "$out\Chef.apk"
Copy-Item "$PSScriptRoot\app\build\outputs\apk\release\app-release.apk" $apk
$env:JAVA_HOME = "$tools\jdk"
& "$tools\android-sdk\build-tools\37.0.0\apksigner.bat" verify --print-certs $apk
if ($LASTEXITCODE) { exit $LASTEXITCODE }
$sum = (Get-FileHash $apk -Algorithm SHA256).Hash.ToLower()
[IO.File]::WriteAllText("$(Resolve-Path $out)\Chef.apk.sha256", "$sum  Chef.apk`n")
"$apk ($([math]::Round((Get-Item $apk).Length / 1MB)) MB), sha256 $sum"
