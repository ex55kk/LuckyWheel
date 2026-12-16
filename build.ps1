$ErrorActionPreference = 'Stop'
Push-Location -LiteralPath $PSScriptRoot
try {
    $candidates = @($env:JAVA_HOME)
    foreach ($vendor in @('Java', 'Eclipse Adoptium', 'Microsoft', 'Amazon Corretto', 'Zulu')) {
        $folder = Join-Path $env:ProgramFiles $vendor
        if (Test-Path -LiteralPath $folder) {
            $candidates += Get-ChildItem -LiteralPath $folder -Directory | Sort-Object Name -Descending | Select-Object -ExpandProperty FullName
        }
    }
    $compiler = Get-Command javac.exe -ErrorAction SilentlyContinue
    if ($compiler) { $candidates += Split-Path (Split-Path $compiler.Source) }
    $found = $false
    foreach ($jdk in $candidates) {
        if (!$jdk -or !(Test-Path -LiteralPath "$jdk\bin\javac.exe") -or !(Test-Path -LiteralPath "$jdk\release")) { continue }
        if (Select-String -Path "$jdk\release" -Pattern '^JAVA_VERSION="(21|25)(\.|")' -Quiet) {
            $env:JAVA_HOME = $jdk
            $env:Path = "$jdk\bin;$env:Path"
            $found = $true
            break
        }
    }
    if (!$found) { throw 'Set JAVA_HOME to a JDK 21 or 25 installation. See README.md.' }
    Write-Host "Using $env:JAVA_HOME"
    if (!(Test-Path -LiteralPath '.\mvnw.cmd')) { throw 'Missing Maven Wrapper. Extract the complete source archive.' }
    & .\mvnw.cmd -B -ntp clean verify
    if ($LASTEXITCODE -ne 0) { throw "Maven failed ($LASTEXITCODE)" }
    $jar = Get-Item -LiteralPath '.\dist\LuckyWheel-1.0.0.jar'
    $sha = [System.Security.Cryptography.SHA256]::Create()
    try {
        $digest = [BitConverter]::ToString($sha.ComputeHash([IO.File]::ReadAllBytes($jar.FullName))).Replace('-', '')
        Write-Host "SHA-256 $digest  $($jar.FullName)"
    } finally {
        $sha.Dispose()
    }
} finally {
    Pop-Location
}
