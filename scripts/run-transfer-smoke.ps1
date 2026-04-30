param(
    [ValidateSet("dsl", "xml")]
    [string]$Profile = "dsl",
    [int]$TimeoutSeconds = 60,
    [switch]$SkipSampleData
)

$repoRoot = Resolve-Path (Join-Path $PSScriptRoot "..")
$inputDir = Join-Path $repoRoot "runtime\input"
$txtDir = Join-Path $repoRoot "runtime\output\txt"
$otherDir = Join-Path $repoRoot "runtime\output\other"
$largeDir = Join-Path $repoRoot "runtime\output\large"
$logFile = Join-Path $repoRoot "runtime\app-run.log"

function Get-StableFiles([string]$Path) {
    if (-not (Test-Path $Path)) {
        return @()
    }
    return @(Get-ChildItem -Path $Path -File | Where-Object { $_.Extension -ne ".writing" })
}

New-Item -Path $inputDir -ItemType Directory -Force | Out-Null
New-Item -Path $txtDir -ItemType Directory -Force | Out-Null
New-Item -Path $otherDir -ItemType Directory -Force | Out-Null
New-Item -Path $largeDir -ItemType Directory -Force | Out-Null

Remove-Item -Path (Join-Path $txtDir "*") -Force -ErrorAction SilentlyContinue
Remove-Item -Path (Join-Path $otherDir "*") -Force -ErrorAction SilentlyContinue
Remove-Item -Path (Join-Path $largeDir "*") -Force -ErrorAction SilentlyContinue
Remove-Item -Path $logFile -Force -ErrorAction SilentlyContinue

if (-not $SkipSampleData) {
    & (Join-Path $PSScriptRoot "load-sample-data.ps1") -InputDir $inputDir
}

$job = Start-Job -ScriptBlock {
    param($Root, $ActiveProfile, $AppLog)
    Set-Location $Root
    & .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=$ActiveProfile" *> $AppLog
} -ArgumentList $repoRoot, $Profile, $logFile

try {
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    do {
        $txtFiles = Get-StableFiles $txtDir
        $otherFiles = Get-StableFiles $otherDir
        $largeFiles = Get-StableFiles $largeDir
        if ($txtFiles.Count -gt 0 -and $otherFiles.Count -gt 0 -and $largeFiles.Count -gt 0) {
            break
        }
        Start-Sleep -Seconds 1
    } while ((Get-Date) -lt $deadline)

    $txtFiles = Get-StableFiles $txtDir
    $otherFiles = Get-StableFiles $otherDir
    $largeFiles = Get-StableFiles $largeDir

    if ($txtFiles.Count -eq 0 -or $otherFiles.Count -eq 0 -or $largeFiles.Count -eq 0) {
        Write-Error "Timed out waiting for routed files."
        if (Test-Path $logFile) {
            Write-Host "--- app log tail ---"
            Get-Content -Path $logFile -Tail 60
        }
        exit 1
    }

    $summary = @(
        [pscustomobject]@{ Route = "TXT"; Count = $txtFiles.Count; Files = ($txtFiles.Name -join ", ") },
        [pscustomobject]@{ Route = "OTHER"; Count = $otherFiles.Count; Files = ($otherFiles.Name -join ", ") },
        [pscustomobject]@{ Route = "LARGE"; Count = $largeFiles.Count; Files = ($largeFiles.Name -join ", ") }
    )

    Write-Host "Transfer summary (profile=$Profile):"
    $summary | Format-Table -AutoSize
}
finally {
    if ($job -and $job.State -eq "Running") {
        Stop-Job -Job $job | Out-Null
    }
    if ($job) {
        Remove-Job -Job $job -Force -ErrorAction SilentlyContinue
    }
}

