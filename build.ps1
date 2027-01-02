# Originalprojekt: The Hibiscus-Mashup Project
# Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
# Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
# Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
# Projekt: https://github.com/ajoe/hibiscus.mashup/
#
# Neu im Fork: registriert die Basis-Jars aus der lokalen Jameica-/Hibiscus-Installation
# und ruft danach den Maven-Build auf. Nutzung, Veränderung und Weitergabe nur
# unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
#
# Fork 1.0.25: Wie build.sh, für Windows und PowerShell. install-file laufen mit
# einem leeren POM, damit nicht die Projekt-POM mit fehlenden Basis-Artefakten
# gelesen wird.

$ErrorActionPreference = 'Stop'

$projectDir = Split-Path -Parent $MyInvocation.MyCommand.Path
Push-Location $projectDir

$jameicaHome = if ($env:JAMEICA_HOME) { $env:JAMEICA_HOME } else { 'C:/Program Files/jameica' }
$hibiscusHome = if ($env:HIBISCUS_HOME) {
  $env:HIBISCUS_HOME
} else {
  Join-Path $HOME '.jameica/plugins/hibiscus'
}
$swtPlatform = if ($env:SWT_PLATFORM) { $env:SWT_PLATFORM } else { 'win64' }

# Weil die Registration ein anderes POM nutzt, liest Maven .mvn/maven.config
# nicht automatisch aus diesem Projektverzeichnis. Das Skript übernimmt daher
# die Optionen selbst; Kommandozeilenoptionen stehen danach und haben Vorrang.
$configPath = Join-Path $projectDir '.mvn/maven.config'
$configArgs = @()
if (Test-Path -LiteralPath $configPath) {
  foreach ($rawLine in [System.IO.File]::ReadAllLines($configPath)) {
    $line = $rawLine.Trim()
    if ($line.Length -eq 0 -or $line.StartsWith('#')) {
      continue
    }
    $configArgs += $line
  }
}

# Goals und -f werden nicht an die Registration weitergereicht. Alle übrigen
# relevanten Optionen bleiben für den Build erhalten.
$buildArgs = @($args)
$allArgs = @($configArgs + $buildArgs)
$registrationArgs = @()
for ($i = 0; $i -lt $allArgs.Count; $i++) {
  $argument = [string]$allArgs[$i]
  if ($argument -match '^-D([^=]+)=(.*)$') {
    $name = $Matches[1]
    $value = $Matches[2]
    switch ($name) {
      'jameica.home' { $jameicaHome = $value; break }
      'hibiscus.home' { $hibiscusHome = $value; break }
      'swt.platform' { $swtPlatform = $value; break }
    }
    $registrationArgs += $argument
  } elseif ($argument -eq '-D' -or $argument -eq '-Dmaven.repo.local') {
    if ($i + 1 -lt $allArgs.Count) {
      $i++
      if ($argument -eq '-D') {
        $argument = "-D$($allArgs[$i])"
        if ($argument -match '^-D([^=]+)=(.*)$') {
          $name = $Matches[1]
          $value = $Matches[2]
          switch ($name) {
            'jameica.home' { $jameicaHome = $value; break }
            'hibiscus.home' { $hibiscusHome = $value; break }
            'swt.platform' { $swtPlatform = $value; break }
          }
        }
        $registrationArgs += $argument
      } else {
        $registrationArgs += "-Dmaven.repo.local=$($allArgs[$i])"
      }
    }
  } elseif ($argument -in @('-s', '--settings', '-gs', '--global-settings')) {
    $registrationArgs += $argument
    if ($i + 1 -lt $allArgs.Count) {
      $i++
      $registrationArgs += [string]$allArgs[$i]
    }
  } elseif ($argument -like '--settings=*' -or $argument -like '--global-settings=*' -or
    $argument -in @('-o', '--offline', '-B', '--batch-mode', '-ntp', '--no-transfer-progress', '-q', '--quiet')) {
    $registrationArgs += $argument
  } elseif ($argument -in @('-f', '--file')) {
    if ($i + 1 -lt $allArgs.Count) {
      $i++
    }
  }
}

$entries = @(
  @{ File = (Join-Path $jameicaHome 'jameica.jar'); Group = 'de.willuhn.jameica'; Artifact = 'jameica' },
  @{ File = (Join-Path $jameicaHome 'lib/de_willuhn_util/de_willuhn_util.jar'); Group = 'de.willuhn'; Artifact = 'de_willuhn_util' },
  @{ File = (Join-Path $jameicaHome 'lib/de_willuhn_ds/de_willuhn_ds.jar'); Group = 'de.willuhn'; Artifact = 'de_willuhn_ds' },
  @{ File = (Join-Path $jameicaHome "lib/swt/$swtPlatform/swt.jar"); Group = 'org.eclipse'; Artifact = 'swt' },
  @{ File = (Join-Path $jameicaHome 'lib/swt/org.eclipse.jface-3.28.0.jar'); Group = 'org.eclipse'; Artifact = 'jface' },
  @{ File = (Join-Path $jameicaHome 'lib/swt/org.eclipse.ui.forms_3.6.100.v20140422-1825.jar'); Group = 'org.eclipse'; Artifact = 'ui.forms' },
  @{ File = (Join-Path $hibiscusHome 'hibiscus.jar'); Group = 'de.willuhn.jameica'; Artifact = 'hibiscus' }
)

$tempDir = Join-Path ([System.IO.Path]::GetTempPath()) ("hibiscus-mashup-" + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $tempDir | Out-Null
$pomPath = Join-Path $tempDir 'pom.xml'
[System.IO.File]::WriteAllText($pomPath, @'
<project xmlns="http://maven.apache.org/POM/4.0.0">
  <modelVersion>4.0.0</modelVersion>
  <groupId>local</groupId>
  <artifactId>basis-registration</artifactId>
  <version>local</version>
</project>
'@)
$mvnwCmd = Join-Path $projectDir 'mvnw.cmd'
$buildExitCode = 0

try {
  foreach ($entry in $entries) {
    if (-not (Test-Path -LiteralPath $entry.File -PathType Leaf)) {
      throw "Basis-Jar fehlt: $($entry.File). Pfade mit -Djameica.home, -Dhibiscus.home und -Dswt.platform oder in .mvn/maven.config setzen."
    }
  }

  foreach ($entry in $entries) {
    & $mvnwCmd -B -ntp -f $pomPath @registrationArgs `
      org.apache.maven.plugins:maven-install-plugin:3.2.0:install-file `
      "-Dfile=$($entry.File)" "-DgroupId=$($entry.Group)" `
      "-DartifactId=$($entry.Artifact)" -Dversion=local -Dpackaging=jar
    if ($LASTEXITCODE -ne 0) {
      throw "Registrierung fehlgeschlagen: $($entry.Artifact)"
    }
  }

  & $mvnwCmd @buildArgs
  $buildExitCode = $LASTEXITCODE
} finally {
  Pop-Location
  Remove-Item -LiteralPath $tempDir -Recurse -Force -ErrorAction SilentlyContinue
}

exit $buildExitCode
