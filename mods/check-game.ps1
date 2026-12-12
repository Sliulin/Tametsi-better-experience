param([Parameter(Mandatory=$true)][string]$GameRoot, [int]$ExcludePid = 0, [switch]$AllowWrapperParent)
$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = New-Object System.Text.UTF8Encoding($false)

function Get-ExecutablePath($Process) {
    $exePath = $Process.ExecutablePath
    if (-not $exePath) {
        # CIM can omit ExecutablePath even when the Windows process API can read it.
        $live = Get-Process -Id $Process.ProcessId -ErrorAction SilentlyContinue
        if ($live -and ($live.ProcessName + '.exe') -ieq $Process.Name) {
            try { $exePath = $live.Path } catch { $exePath = $null }
        }
    }
    if ($exePath -and [IO.Path]::IsPathRooted($exePath)) {
        return [IO.Path]::GetFullPath($exePath).Replace('/', '\')
    }
}

function Test-OriginalParent($Child, $Parent, [string]$GameExe) {
    # A reused parent PID does not establish a relationship with this child.
    if (-not $Child -or -not $Parent -or $Parent.Name -ine 'tametsi.exe' -or
        -not $Child.CreationDate -or -not $Parent.CreationDate -or
        $Parent.CreationDate -gt $Child.CreationDate) { return $false }
    return (Get-ExecutablePath $Parent) -ieq $GameExe
}

try {
    $rootPath = [IO.Path]::GetFullPath($GameRoot).TrimEnd('\').Replace('/', '\')
    $gameExe = [IO.Path]::Combine($rootPath, 'tametsi.exe')
    $rootPrefix = $rootPath + '\'
    $runtimePrefix = [IO.Path]::Combine($rootPath, 'jre') + '\'
    $processes = @(Get-CimInstance Win32_Process -Filter "Name = 'tametsi.exe' OR Name = 'java.exe' OR Name = 'javaw.exe'")
    $byPid = @{}
    foreach ($process in $processes) { $byPid[[int]$process.ProcessId] = $process }
    $wrapperPid = 0
    if ($AllowWrapperParent -and $ExcludePid -gt 0) {
        $selfProcess = $byPid[$ExcludePid]
        if ($selfProcess) {
            $parentProcess = $byPid[[int]$selfProcess.ParentProcessId]
            if (Test-OriginalParent $selfProcess $parentProcess $gameExe) {
                $wrapperPid = $parentProcess.ProcessId
            }
        }
    }
    $unknownJava = 0
    $firstUnknown = $null
    foreach ($process in $processes) {
        if ($process.ProcessId -eq $ExcludePid) { continue }
        if ($wrapperPid -gt 0 -and $process.ProcessId -eq $wrapperPid) { continue }
        $exePath = Get-ExecutablePath $process
        if ($process.Name -ieq 'tametsi.exe') {
            # An inaccessible path cannot establish that this is another installation.
            $running = -not $exePath -or $exePath -ieq $gameExe
        } else {
            $parentProcess = $byPid[[int]$process.ParentProcessId]
            $commandLine = $process.CommandLine
            $bundled = $exePath -and $exePath.StartsWith($runtimePrefix, [StringComparison]::OrdinalIgnoreCase)
            $running = Test-OriginalParent $process $parentProcess $gameExe
            if (-not $running -and $commandLine) {
                $normalized = $commandLine.Replace('/', '\')
                $sameRoot = $normalized.IndexOf($rootPrefix, [StringComparison]::OrdinalIgnoreCase) -ge 0
                $gameEntry = $commandLine -match '(?:^|\s)"?(?:tametsimod\.Bootstrap|launcher\.Launcher)"?(?=$|\s)|(?:^|\s)-jar\s+(?:"(?:[^"]*[\\/])?tametsi\.exe"|(?:[^"\s]*[\\/])?tametsi\.exe)(?=$|\s)'
                $running = $gameEntry -and ($sameRoot -or $bundled)
            } elseif (-not $running) {
                # An unreadable command line alone is not evidence of a game.
                # Existing game.lock protection still covers supported launches.
                $running = $bundled
                if (-not $running -and -not $exePath) {
                    $unknownJava++
                    if (-not $firstUnknown) { $firstUnknown = $process }
                }
            }
        }
        if ($running) { Write-Output ('RUNNING|' + $process.ProcessId + '|' + $process.Name) }
    }
    if ($unknownJava -gt 0) {
        Write-Output ('CHECK_WARN|Ignored ' + $unknownJava + ' unidentified Java process(es) without Tametsi evidence. First PID=' + $firstUnknown.ProcessId + ' (' + $firstUnknown.Name + ').')
    }
    Write-Output 'CHECK_OK'
    exit 0
} catch {
    Write-Output ('CHECK_ERROR|' + $_.Exception.Message)
    exit 2
}
