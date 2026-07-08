param(
  [switch] $SkipUserEnvironment
)

$ErrorActionPreference = 'Stop'

$PreferredRoot = 'D:\Study\Corp\ReadApp'
$Root = if (Test-Path (Join-Path $PreferredRoot 'install-dev-tools.ps1')) {
  $PreferredRoot
} else {
  Split-Path -Parent $MyInvocation.MyCommand.Path
}
$Tools = Join-Path $Root '.tools'
$JdkZip = Join-Path $Tools 'temurin-jdk-21.zip'
$MavenZip = Join-Path $Tools 'apache-maven-3.9.16-bin.zip'

function Find-JdkHome {
  param([string] $BasePath)

  Get-ChildItem $BasePath -Directory -Recurse |
    Where-Object { $_.FullName -notmatch '\\_extract_' } |
    Where-Object { Test-Path (Join-Path $_.FullName 'bin\java.exe') } |
    Sort-Object FullName |
    Select-Object -First 1
}

function Find-MavenHome {
  param([string] $BasePath)

  Get-ChildItem $BasePath -Directory -Recurse |
    Where-Object { $_.FullName -notmatch '\\_extract_' } |
    Where-Object {
      (Test-Path (Join-Path $_.FullName 'bin\mvn.cmd')) -and
      (Test-Path (Join-Path $_.FullName 'lib'))
    } |
    Sort-Object FullName |
    Select-Object -First 1
}

function Add-PathEntry {
  param(
    [string] $CurrentPath,
    [string] $Entry
  )

  $parts = @($CurrentPath -split ';' | Where-Object { $_ })
  if ($parts -contains $Entry) {
    return $CurrentPath
  }
  return (@($Entry) + $parts) -join ';'
}

function Remove-InternalSandboxPathEntries {
  param([string] $CurrentPath)

  return (@($CurrentPath -split ';' |
    Where-Object { $_ } |
    Where-Object { $_ -notmatch '\\\.codex\\\.sandbox\\' }) -join ';')
}

function Expand-ZipFresh {
  param(
    [string] $ZipPath,
    [string] $DestinationPath
  )

  $tempName = '_extract_' + [IO.Path]::GetFileNameWithoutExtension($ZipPath) + '_' + [guid]::NewGuid().ToString('N')
  $tempPath = Join-Path $DestinationPath $tempName
  New-Item -ItemType Directory -Force -Path $tempPath | Out-Null
  & tar.exe -xf $ZipPath -C $tempPath
  if ($LASTEXITCODE -ne 0) {
    throw "Failed to extract zip with tar.exe: $ZipPath"
  }

  Get-ChildItem $tempPath -Force | ForEach-Object {
    $target = Join-Path $DestinationPath $_.Name
    if (Test-Path $target) {
      Remove-Item -LiteralPath $target -Recurse -Force
    }
    Move-Item -LiteralPath $_.FullName -Destination $DestinationPath
  }

  Remove-Item -LiteralPath $tempPath -Recurse -Force
}

if (-not (Test-Path $Tools)) {
  throw "Tools directory not found: $Tools"
}

Write-Host '[ReadApp] Using existing tool packages from .tools. No downloads will be performed.'

Get-ChildItem $Tools -Directory -Filter '_extract_*' -ErrorAction SilentlyContinue | ForEach-Object {
  Write-Host "[ReadApp] Removing stale extraction directory: $($_.Name)"
  Remove-Item -LiteralPath $_.FullName -Recurse -Force
}

$JdkHome = Find-JdkHome -BasePath $Tools
if (-not $JdkHome) {
  if (-not (Test-Path $JdkZip)) {
    throw "JDK zip not found: $JdkZip"
  }
  Write-Host '[ReadApp] Extracting existing JDK zip...'
  Expand-ZipFresh -ZipPath $JdkZip -DestinationPath $Tools
  $JdkHome = Find-JdkHome -BasePath $Tools
}

if (-not $JdkHome) {
  throw 'JDK installation failed: bin\java.exe was not found after extraction.'
}

$MavenHome = Find-MavenHome -BasePath $Tools
if (-not $MavenHome) {
  if (-not (Test-Path $MavenZip)) {
    throw "Maven zip not found: $MavenZip"
  }
  Write-Host '[ReadApp] Extracting existing Maven zip...'
  Expand-ZipFresh -ZipPath $MavenZip -DestinationPath $Tools
  $MavenHome = Find-MavenHome -BasePath $Tools
}

if (-not $MavenHome) {
  throw 'Maven installation failed: bin\mvn.cmd and lib were not found after extraction.'
}

$env:JAVA_HOME = $JdkHome.FullName
$env:MAVEN_HOME = $MavenHome.FullName
$env:Path = Add-PathEntry -CurrentPath $env:Path -Entry (Join-Path $MavenHome.FullName 'bin')
$env:Path = Add-PathEntry -CurrentPath $env:Path -Entry (Join-Path $JdkHome.FullName 'bin')

if (-not $SkipUserEnvironment) {
  [Environment]::SetEnvironmentVariable('JAVA_HOME', $JdkHome.FullName, 'User')
  [Environment]::SetEnvironmentVariable('MAVEN_HOME', $MavenHome.FullName, 'User')
  $userPath = [Environment]::GetEnvironmentVariable('Path', 'User')
  $userPath = Remove-InternalSandboxPathEntries -CurrentPath $userPath
  $userPath = Add-PathEntry -CurrentPath $userPath -Entry (Join-Path $MavenHome.FullName 'bin')
  $userPath = Add-PathEntry -CurrentPath $userPath -Entry (Join-Path $JdkHome.FullName 'bin')
  [Environment]::SetEnvironmentVariable('Path', $userPath, 'User')
}

Write-Host ''
Write-Host "[ReadApp] JDK home: $($JdkHome.FullName)"
Write-Host "[ReadApp] Maven home: $($MavenHome.FullName)"
if ($SkipUserEnvironment) {
  Write-Host '[ReadApp] User environment variables were not changed because -SkipUserEnvironment was used.'
} else {
  Write-Host '[ReadApp] User environment variables were updated: JAVA_HOME, MAVEN_HOME, Path.'
  Write-Host '[ReadApp] New terminals will pick them up automatically; this terminal is updated for the current run.'
}
Write-Host ''

& (Join-Path $JdkHome.FullName 'bin\java.exe') -version
& (Join-Path $MavenHome.FullName 'bin\mvn.cmd') -version
