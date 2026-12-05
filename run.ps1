# 2026: the self-service checkout in one command (Windows PowerShell 5.1+ / PowerShell 7).
#
#   .\run.ps1                     start the checkout (interactive menu in this terminal)
#   .\run.ps1 args 1-2_3-6 333    start it with a predefined purchase (and a bonus card) for menu item 3
#   .\run.ps1 demo                three recorded sessions, no typing needed
#   .\run.ps1 test                unit tests and whole checkout sessions (mvnw test)
#   .\run.ps1 build               only build SelfServiceCheckout\target\self-service-checkout.jar
#
# Needs: JDK 11+. Maven is downloaded by mvnw.cmd on the first run.
param([Parameter(ValueFromRemainingArguments = $true)][string[]]$Args2)

$project = "SelfServiceCheckout"
$jar = "$project\target\self-service-checkout.jar"
$javaOpts = @("-Dstdout.encoding=UTF-8", "-Dsun.stdout.encoding=UTF-8")

function Invoke-Step([string]$what, [scriptblock]$block) {
    if ($what) { Write-Host ">>> $what" }
    & $block
    if ($LASTEXITCODE -ne 0) { throw ("failed (exit code $LASTEXITCODE)" + $(if ($what) { ": $what" } else { "" })) }
}

function Build-Jar {
    Push-Location $project
    try { Invoke-Step "build: mvnw package" { & .\mvnw.cmd -q -B "-DskipTests" package } }
    finally { Pop-Location }
}

function Show-Session([string]$title, [string]$inputLines, [string[]]$programArgs) {
    Write-Host ""
    Write-Host "==================== $title"
    Invoke-Step "" { & java @javaOpts -cp "$project\target\classes" site\Capture.java $inputLines @programArgs }
}

Push-Location $PSScriptRoot
try {
    $mode = if ($Args2 -and $Args2.Count -gt 0) { $Args2[0] } else { "start" }
    switch ($mode) {
        "start" {
            Build-Jar
            Invoke-Step "" { & java @javaOpts -jar $jar }
        }
        "args" {
            Build-Jar
            $rest = @($Args2 | Select-Object -Skip 1)
            Invoke-Step "" { & java @javaOpts -jar $jar @rest }
        }
        "demo" {
            Build-Jar
            Show-Session "1. The list of products" "1|N" @()
            Show-Session "2. A receipt: 2 x PORK, 6 x SHRIMP (a stock item: -10%), bonus card 222 (-20%)" "2|1-2_3-6|Y|222|N|N" @()
            Show-Session "3. A receipt from the command line: .\run.ps1 args 1-2_3-6 333, menu item 3" "3|N|N" @("1-2_3-6", "333")
        }
        "test" {
            Push-Location $project
            try { Invoke-Step "tests: mvnw test" { & .\mvnw.cmd -B test } }
            finally { Pop-Location }
        }
        "build" { Build-Jar }
        { $_ -in "help", "-h", "--help" } {
            Get-Content $PSCommandPath -TotalCount 9 | Select-Object -Skip 1 | ForEach-Object { $_ -replace '^# ?', '' }
        }
        default {
            Write-Host "Unknown mode '$mode'." -ForegroundColor Red
            Get-Content $PSCommandPath -TotalCount 9 | Select-Object -Skip 1 | ForEach-Object { $_ -replace '^# ?', '' }
            exit 1
        }
    }
    exit 0
}
catch {
    Write-Host $_.Exception.Message -ForegroundColor Red
    exit 1
}
finally {
    Pop-Location
}
