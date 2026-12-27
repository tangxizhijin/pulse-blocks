param([string]$GameRoot=$env:MINECRAFT_HOME,[string]$Profile=$env:MINECRAFT_PROFILE)
$ErrorActionPreference='Stop'
if (!$Profile) { $Profile='26.3-Fabric' }
if (!$GameRoot) {
    $GameRoot = "$env:APPDATA/.minecraft"
    if (!(Test-Path -LiteralPath "$GameRoot/versions/$Profile/$Profile.jar")) { $GameRoot='C:/.minecraft' }
}
$GameRoot = (Resolve-Path $GameRoot).Path.Replace('\','/')
$versionDir = "$GameRoot/versions/$Profile"
$gameJar = "$versionDir/$Profile.jar"
if (!(Test-Path -LiteralPath $gameJar)) { throw "Missing $gameJar. Set MINECRAFT_HOME and MINECRAFT_PROFILE." }
$config = Get-Content -LiteralPath "$versionDir/$Profile.json" -Raw -Encoding UTF8 | ConvertFrom-Json
$libs = foreach ($lib in $config.libraries) {
    $a = $lib.name.Split(':')
    if ($a.Length -gt 3 -and $a[3] -ne 'natives-windows') { continue }
    $group = $a[0].Replace('.','/')
    $file = "$GameRoot/libraries/$group/$($a[1])/$($a[2])/$($a[1..($a.Length-1)] -join '-').jar"
    if (Test-Path -LiteralPath $file) { $file }
}
$api = Get-ChildItem -Path "$versionDir/mods/fabric-api-*+26.3.jar" | Select-Object -First 1
if (!$api) { throw 'Install Fabric API for 26.3 in the profile first.' }
$ErrorActionPreference="Continue"
$javaHomeLine = java -XshowSettings:properties -version 2>&1 | Select-String 'java.home = '
$ErrorActionPreference="Stop"
$bin = (($javaHomeLine.ToString() -split ' = ')[1]) + '/bin'
if (!(Test-Path -LiteralPath "$bin/javac.exe")) { throw 'Use JDK 25 on PATH.' }
$runtime = (@($gameJar)+$libs) -join ';'
