param([string]$GameRoot=$env:MINECRAFT_HOME,[string]$Profile=$env:MINECRAFT_PROFILE)
Set-Location $PSScriptRoot
. ./env.ps1 -GameRoot $GameRoot -Profile $Profile
New-Item -ItemType Directory -Force build,build/classes | Out-Null
Push-Location build
& "$bin/jar" xf $api.FullName META-INF/jars
if ($LASTEXITCODE) {throw 'Fabric API extraction failed'}
Pop-Location
$src = Get-ChildItem -Recurse -Path src -Filter '*.java'
& "$bin/javac" -proc:none --release 25 -encoding UTF-8 -cp "$runtime;build/META-INF/jars/*" -d build/classes $src.FullName
if ($LASTEXITCODE) {throw 'Compilation failed'}
$version = (Get-Content resources/fabric.mod.json -Raw | ConvertFrom-Json).version
& "$bin/jar" --create --file "build/pulseblocks-$version.jar" -C build/classes . -C resources .
if ($LASTEXITCODE) {throw 'Packaging failed'}
