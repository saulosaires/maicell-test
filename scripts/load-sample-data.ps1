param(
    [string]$InputDir = "./runtime/input"
)

$resolvedInputDir = Resolve-Path -Path (New-Item -Path $InputDir -ItemType Directory -Force).FullName

# Small .txt goes to TXT route (extension-first rule).
Set-Content -Path (Join-Path $resolvedInputDir "welcome.txt") -Value "hello from sample data" -Encoding UTF8

# Small non-txt goes to OTHER route.
Set-Content -Path (Join-Path $resolvedInputDir "event.json") -Value '{"event":"sample"}' -Encoding UTF8

# Large non-txt goes to LARGE route (default threshold: 1 MB).
$largeFile = Join-Path $resolvedInputDir "payload-large.dat"
$buffer = New-Object byte[] 1572864
[System.Random]::new().NextBytes($buffer)
[System.IO.File]::WriteAllBytes($largeFile, $buffer)

Write-Host "Sample files written to: $resolvedInputDir"
Get-ChildItem -Path $resolvedInputDir | Select-Object Name, Length | Format-Table -AutoSize

