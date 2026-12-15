#Requires -Version 5.1
[CmdletBinding()]
param(
    [switch] $Online,
    [ValidateSet('Debug', 'Release')]
    [string] $BuildType = 'Debug',
    [switch] $AllCoreTests
)

$ErrorActionPreference = 'Stop'
$projectRoot = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
$localGradle = Join-Path $projectRoot '.cache/gradle-home'
$localTemp = Join-Path $projectRoot '.cache/build-tmp'
$localSdk = Join-Path $projectRoot '.cache/android-sdk'
$profileGradle = Join-Path $env:USERPROFILE '.gradle'
$environmentNames = @('GRADLE_USER_HOME', 'TEMP', 'TMP', 'WARSMASH_SIGNING', 'ANDROID_HOME', 'ANDROID_SDK_ROOT')
$previousEnvironment = @{}
foreach ($name in $environmentNames) {
    $previousEnvironment[$name] = [Environment]::GetEnvironmentVariable($name, 'Process')
}

Push-Location $projectRoot
try {
    $null = New-Item -ItemType Directory -Force -Path $localGradle, $localTemp
    # The build may run as a different Windows account. Keep dependency caches in the workspace.
    $cachedModules = Join-Path $localGradle 'caches/modules-2'
    $seedModules = Join-Path $profileGradle 'caches/modules-2'
    if (!(Test-Path -LiteralPath $cachedModules) -and (Test-Path -LiteralPath $seedModules)) {
        $null = New-Item -ItemType Directory -Force -Path (Join-Path $localGradle 'caches')
        Copy-Item -LiteralPath $seedModules -Destination (Join-Path $localGradle 'caches') -Recurse -Force
    }
    $env:GRADLE_USER_HOME = $localGradle
    $env:TEMP = $localTemp
    $env:TMP = $localTemp
    if (!$env:WARSMASH_SIGNING) {
        $signingFile = Join-Path $env:USERPROFILE '.warsmash/release-signing.properties'
        if (Test-Path -LiteralPath $signingFile) { $env:WARSMASH_SIGNING = $signingFile }
    }

    # SDK JARs need to live outside an account-private directory on managed builds.
    $propertiesPath = Join-Path $projectRoot 'local.properties'
    $localProperties = if (Test-Path -LiteralPath $propertiesPath) {
        [IO.File]::ReadAllText($propertiesPath)
    } else { '' }
    $sdkSource = $env:ANDROID_HOME
    if ($localProperties -match '(?m)^sdk[.]dir=(.+)$') {
        $sdkSource = $Matches[1].Trim().Replace('\:', ':').Replace('\\', '\')
    }
    if (!$sdkSource) { $sdkSource = Join-Path $env:USERPROFILE 'AppData/Local/Android/Sdk' }
    if (![IO.Path]::IsPathRooted($sdkSource)) { $sdkSource = Join-Path $projectRoot $sdkSource }
    $sdkSource = [IO.Path]::GetFullPath($sdkSource)
    $androidBuild = Get-Content -LiteralPath (Join-Path $projectRoot 'android/build.gradle') -Raw
    $sdkComponents = @('licenses', 'platform-tools')
    if ($androidBuild -notmatch 'compileSdk\s*=\s*(\d+)') { throw 'Cannot read compileSdk.' }
    $platformVersion = $Matches[1]
    if ($androidBuild -match 'compileSdkMinor\s*=\s*(\d+)') { $platformVersion += '.' + $Matches[1] }
    $sdkComponents += 'platforms/android-' + $platformVersion
    foreach ($component in @(@('buildToolsVersion', 'build-tools'), @('ndkVersion', 'ndk'))) {
        if ($androidBuild -notmatch ($component[0] + '\s*=\s*"([^"]+)"')) {
            throw ('Cannot read SDK component version: ' + $component[0])
        }
        $sdkComponents += $component[1] + '/' + $Matches[1]
    }
    if ($androidBuild -notmatch '(?s)externalNativeBuild\s*\{.*?cmake\s*\{.*?version\s*=\s*"([^"]+)"') {
        throw 'Cannot read CMake version.'
    }
    $sdkComponents += 'cmake/' + $Matches[1]
    foreach ($component in $sdkComponents) {
        $destination = Join-Path $localSdk $component
        if (!(Test-Path -LiteralPath $destination)) {
            $source = Join-Path $sdkSource $component
            if (!(Test-Path -LiteralPath $source)) { throw ('Missing installed SDK component: ' + $source) }
            $null = New-Item -ItemType Directory -Force -Path (Split-Path -Parent $destination)
            Write-Output ('Copying installed SDK component: ' + $component)
            Copy-Item -LiteralPath $source -Destination $destination -Recurse -Force
        }
    }
    $sdkProperty = 'sdk.dir=' + $localSdk.Replace('\', '/')
    if ($localProperties -match '(?m)^sdk[.]dir=.*$') {
        $localProperties = [regex]::Replace($localProperties, '(?m)^sdk[.]dir=.*$', $sdkProperty)
    } else { $localProperties += [Environment]::NewLine + $sdkProperty + [Environment]::NewLine }
    [IO.File]::WriteAllText($propertiesPath, $localProperties, [Text.UTF8Encoding]::new($false))
    $env:ANDROID_HOME = $localSdk
    $env:ANDROID_SDK_ROOT = $localSdk

    # Use exactly the version pinned by the wrapper, including when its ZIP cannot be downloaded.
    $wrapperProperties = Get-Content -LiteralPath (Join-Path $projectRoot 'gradle/wrapper/gradle-wrapper.properties') -Raw
    if ($wrapperProperties -notmatch 'distributionUrl=.*gradle-([0-9.]+)-(bin|all)[.]zip') {
        throw 'Cannot read the pinned Gradle version from gradle-wrapper.properties.'
    }
    $gradleVersion = $Matches[1]
    $distributionName = 'gradle-' + $gradleVersion + '-' + $Matches[2]
    $gradleCommand = Join-Path $projectRoot 'gradlew.bat'
    foreach ($cacheRoot in @($localGradle, $profileGradle)) {
        $distributionRoot = Join-Path $cacheRoot ('wrapper/dists/' + $distributionName)
        if (Test-Path -LiteralPath $distributionRoot) {
            $installedGradle = Get-ChildItem -LiteralPath $distributionRoot -Recurse -File -Filter 'gradle.bat' |
                Where-Object { $_.FullName -like ('*gradle-' + $gradleVersion + '*') } | Select-Object -First 1
            if ($installedGradle) {
                $gradleCommand = $installedGradle.FullName
                break
            }
        }
    }

    $gradleArgs = @('--no-daemon', '--console=plain', '-g', $localGradle,
        ('-Djava.io.tmpdir=' + $localTemp), '-I', (Join-Path $PSScriptRoot 'local-build.init.gradle'))
    if (!$Online) { $gradleArgs += '--offline' }
    $gradleArgs += ':core:test'
    if (!$AllCoreTests) {
        $gradleArgs += @('--tests', '*Rpg*', '--tests', '*TouchRouterFlowTest', '--tests', '*ControlSchemeTest')
    }
    $gradleArgs += @(':android:testDebugUnitTest', (':android:assemble' + $BuildType))
    & $gradleCommand @gradleArgs
    if ($LASTEXITCODE -ne 0) { throw ('Android build failed with exit code ' + $LASTEXITCODE + '.') }
    Write-Output ('APK output: ' + (Join-Path $projectRoot ('android/build/outputs/apk/' + $BuildType.ToLowerInvariant())))
} finally {
    foreach ($name in $environmentNames) {
        [Environment]::SetEnvironmentVariable($name, $previousEnvironment[$name], 'Process')
    }
    Pop-Location
}
