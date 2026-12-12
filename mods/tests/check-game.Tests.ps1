# Run in Windows PowerShell to exercise the same scanner used by GameGuard.
$ErrorActionPreference = 'Stop'
$scanner = Join-Path (Split-Path -Parent $PSScriptRoot) 'check-game.ps1'
$root = 'C:\Tametsi Test'
$created = [datetime]'2026-12-12T10:00:00'
$localExe = "$root\tametsi.exe"

function New-ProcessInfo([int]$Id, [string]$Name = 'java.exe', [string]$Exe = '',
        [string]$Cmd = '', [int]$Parent = 0, [datetime]$Start = $created) {
    [pscustomobject]@{ProcessId=$Id; Name=$Name; ExecutablePath=$Exe; CommandLine=$Cmd;
        ParentProcessId=$Parent; CreationDate=$Start}
}

function Get-CimInstance {
    param($ClassName, $Filter)
    if ($CimFailure) { throw 'Fixture: process enumeration unavailable' }
    $fixtureProcesses
}

function Get-Process {
    [CmdletBinding()]
    param([int]$Id)
    if ($Paths.ContainsKey($Id)) {
        $exePath = $Paths[$Id]
        [pscustomobject]@{ProcessName=[IO.Path]::GetFileNameWithoutExtension($exePath); Path=$exePath}
    }
}

function Test-Scan {
    param([string]$Name, [object[]]$Processes, [int[]]$Running = @(), [hashtable]$Paths = @{},
        [int]$Exclude = 0, [switch]$Wrapper, [switch]$Warn, [switch]$CimFailure)
    $fixtureProcesses = $Processes
    $output = @(& $scanner -GameRoot $root -ExcludePid $Exclude -AllowWrapperParent:$Wrapper)
    $result = $LASTEXITCODE
    if ($CimFailure) {
        if ($result -ne 2 -or $output -notmatch '^CHECK_ERROR\|') { throw "$Name failed: $output" }
    } else {
        $seen = @($output | Where-Object { $_ -match '^RUNNING\|' } | ForEach-Object { [int]($_.Split('|')[1]) })
        if ($result -ne 0 -or $output -notcontains 'CHECK_OK' -or
            ($seen -join ',') -ne ($Running -join ',') -or [bool]($output -match '^CHECK_WARN\|') -ne $Warn.IsPresent) {
            throw "$Name failed: $output"
        }
    }
    Write-Output "PASS scan: $Name"
}

$unknown = New-ProcessInfo 65524 -Parent 406
$wrapper = New-ProcessInfo 50 'tametsi.exe' $localExe
$child = New-ProcessInfo 51 -Parent 50 -Start $created.AddSeconds(1)
$bundled = "$root\jre\bin\java.exe"
Test-Scan 'unknown Java warns and allows startup' @($unknown) -Warn
Test-Scan 'fallback path identifies unrelated Java' @($unknown) -Paths @{65524='C:\Other\java.exe'}
Test-Scan 'fallback path identifies unreadable bundled Java' @($unknown) -Paths @{65524=$bundled} -Running 65524
Test-Scan 'own wrapper and JVM excluded; another child still blocks' @($wrapper, $child, (New-ProcessInfo 52 -Parent 50 -Start $created.AddSeconds(2))) -Exclude 51 -Wrapper -Running 52
Test-Scan 'own wrapper exclusion works with fallback path' @((New-ProcessInfo 50 'tametsi.exe'), $child) -Exclude 51 -Wrapper -Paths @{50=$localExe}
Test-Scan 'original EXE and Java child are detected' @($wrapper, $child, $unknown) -Running 50,51 -Warn
Test-Scan 'reused parent PID is not evidence of Java ownership' @((New-ProcessInfo 50 'tametsi.exe' $localExe -Start $created.AddSeconds(2)), $child) -Running 50 -Warn
Test-Scan 'original EXE without readable path still blocks' @((New-ProcessInfo 50 'tametsi.exe')) -Running 50
Test-Scan 'different installation does not block' @((New-ProcessInfo 50 'tametsi.exe' 'C:\Tametsi Test Other\tametsi.exe'), (New-ProcessInfo 51 -Cmd 'java -jar "C:\Tametsi Test Other\tametsi.exe"' -Parent 50))
Test-Scan 'explicit game starts are detected; manager and unrelated jar are ignored' @(
    (New-ProcessInfo 1 -Cmd "java -jar `"$localExe`""),
    (New-ProcessInfo 2 -Exe $bundled -Cmd 'java -cp mods/old.jar tametsimod.Bootstrap --mod'),
    (New-ProcessInfo 3 -Exe $bundled -Cmd "java -cp `"$localExe`" tametsimod.Manager"),
    (New-ProcessInfo 4 -Cmd "java -jar other.jar `"$localExe`""),
    (New-ProcessInfo 5 -Cmd "java -cp `"$localExe`" launcher.Launcher")) -Running 1,2,5
Test-Scan 'process enumeration failure remains an error' @() -CimFailure
