param([Parameter(Mandatory = $true)][string]$Serial)
$ErrorActionPreference = 'Stop'
$taskRoot = Split-Path -Parent $PSScriptRoot
$taskSdk = ((Get-Content -LiteralPath (Join-Path $taskRoot 'local.properties') | Where-Object { $_ -like 'sdk.dir=*' }) -replace '^sdk.dir=', '')
$taskBuildTools = Join-Path $taskSdk 'build-tools/36.1.0'
$taskAndroid = Join-Path $taskSdk 'platforms/android-36.1/android.jar'
$taskAdb = Join-Path $taskSdk 'platform-tools/adb.exe'
$taskOut = Join-Path $taskRoot 'build/map-list-regression'
$taskPackage = 'com.warsmash.maplist.regression'
New-Item -ItemType Directory -Force -Path $taskOut, (Join-Path $taskOut 'classes'), (Join-Path $taskOut 'dex') | Out-Null
function Check-Exit { if ($LASTEXITCODE -ne 0) { throw "Command failed: $LASTEXITCODE" } }
& javac -source 8 -target 8 -classpath $taskAndroid -d (Join-Path $taskOut 'classes') (Join-Path $taskRoot 'android/src/com/etheller/warsmash/android/MapLibraryListView.java') (Join-Path $taskRoot 'android/test-device/com/etheller/warsmash/android/MapLibraryListRegression.java')
Check-Exit
& jar cf (Join-Path $taskOut 'classes.jar') -C (Join-Path $taskOut 'classes') .
Check-Exit
& (Join-Path $taskBuildTools 'd8.bat') --lib $taskAndroid --min-api 26 --output (Join-Path $taskOut 'dex') (Join-Path $taskOut 'classes.jar')
Check-Exit
& (Join-Path $taskBuildTools 'aapt2.exe') link --manifest (Join-Path $taskRoot 'android/test-device/AndroidManifest.xml') -I $taskAndroid --min-sdk-version 26 --target-sdk-version 35 -o (Join-Path $taskOut 'unsigned.apk')
Check-Exit
& jar uf (Join-Path $taskOut 'unsigned.apk') -C (Join-Path $taskOut 'dex') classes.dex
Check-Exit
& (Join-Path $taskBuildTools 'zipalign.exe') -f 4 (Join-Path $taskOut 'unsigned.apk') (Join-Path $taskOut 'aligned.apk')
Check-Exit
$taskKey = Join-Path $taskOut 'test.keystore'
if (-not (Test-Path -LiteralPath $taskKey)) {
    & keytool -genkeypair -keystore $taskKey -storepass android -keypass android -alias regression -keyalg RSA -keysize 2048 -validity 365 -dname 'CN=Local map list regression'
    Check-Exit
}
& (Join-Path $taskBuildTools 'apksigner.bat') sign --ks $taskKey --ks-pass pass:android --out (Join-Path $taskOut 'regression.apk') (Join-Path $taskOut 'aligned.apk')
Check-Exit
$taskExisting = & $taskAdb -s $Serial shell pm path $taskPackage
if ($taskExisting -match 'package:') { throw 'Regression package already installed; preserve it rather than replace.' }
& $taskAdb -s $Serial install (Join-Path $taskOut 'regression.apk')
Check-Exit
try {
    $taskResult = & $taskAdb -s $Serial shell am instrument -w "$taskPackage/com.etheller.warsmash.android.MapLibraryListRegression"
    $taskResult | Set-Content -LiteralPath (Join-Path $taskOut 'result.txt')
    $taskResult
    if (($taskResult -join "`n") -notmatch 'PASS: original crash reproduced') { throw 'Device regression failed.' }
}
finally {
    & $taskAdb -s $Serial uninstall $taskPackage
}
