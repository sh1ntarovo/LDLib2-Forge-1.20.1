param(
    [string]$Java17Home,
    [string[]]$Tasks = @('clean', 'build')
)
$ErrorActionPreference = 'Stop'
$oldJava = $env:JAVA_HOME
$oldGradleOpts = $env:GRADLE_OPTS
try {
    $candidates = @($Java17Home, $env:JAVA_HOME)
    $javaRoots = @("$env:USERPROFILE/.jdks", "$env:USERPROFILE/.gradle/jdks", "$env:ProgramFiles/Java",
        "$env:ProgramFiles/Eclipse Adoptium", "$env:ProgramFiles/Microsoft", "$env:ProgramFiles/Zulu")
    foreach ($root in $javaRoots) {
        if (Test-Path -LiteralPath $root) {
            $candidates += Get-ChildItem -LiteralPath $root -Directory | Select-Object -ExpandProperty FullName
        }
    }
    $foundJava = $null
    foreach ($candidate in $candidates) {
        if (-not $candidate -or -not (Test-Path -LiteralPath "$candidate/bin/javac.exe")) { continue }
        $releaseFile = Join-Path $candidate 'release'
        if ((Test-Path -LiteralPath $releaseFile) -and
            ((Get-Content -LiteralPath $releaseFile -Raw) -match 'JAVA_VERSION="17[.\"]')) {
            $foundJava = $candidate
            break
        }
    }
    if (-not $foundJava) {
        throw 'Java 17 JDK not found. Set JAVA_HOME or pass -Java17Home with the JDK directory.'
    }
    $env:JAVA_HOME = $foundJava
    # Gradle does not automatically use the proxy configured in Windows.
    $proxySettings = Get-ItemProperty -LiteralPath 'HKCU:/Software/Microsoft/Windows/CurrentVersion/Internet Settings'
    if ($proxySettings.ProxyEnable -eq 1 -and $proxySettings.ProxyServer) {
        $proxyText = [string]$proxySettings.ProxyServer
        $proxyAddress = if ($proxyText -match '(?:^|;)https=([^;]+)') { $Matches[1] }
            elseif ($proxyText -match '(?:^|;)http=([^;]+)') { $Matches[1] }
            else { $proxyText }
        if ($proxyAddress -notmatch '^\w+://') { $proxyAddress = "http://$proxyAddress" }
        $proxyUri = [uri]$proxyAddress
        if ($proxyUri.Host -and $proxyUri.Port -gt 0) {
            $env:GRADLE_OPTS = "$oldGradleOpts -Dhttp.proxyHost=$($proxyUri.Host) -Dhttp.proxyPort=$($proxyUri.Port) -Dhttps.proxyHost=$($proxyUri.Host) -Dhttps.proxyPort=$($proxyUri.Port)"
        }
    }
    Push-Location $PSScriptRoot
    try {
        & "$PSScriptRoot/gradlew.bat" @Tasks --no-daemon --console=plain
        if ($LASTEXITCODE -ne 0) { throw "Gradle build failed with exit code $LASTEXITCODE" }
    } finally { Pop-Location }
} finally {
    $env:JAVA_HOME = $oldJava
    $env:GRADLE_OPTS = $oldGradleOpts
}

