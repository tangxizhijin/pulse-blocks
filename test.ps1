Set-Location $PSScriptRoot
. ./project/env.ps1
New-Item -Force -ItemType Directory run/mods | Out-Null
& "$bin/javac" '-J-Duser.language=en' -proc:none -cp "$runtime;project/build/META-INF/jars/*" -d tests/classes tests/PulseTest.java
if ($LASTEXITCODE) {throw 'compile'}
& "$bin/jar" cf run/mods/checks.jar -C tests/classes . -C tests/resources .
$version = (Get-Content project/resources/fabric.mod.json -Raw | ConvertFrom-Json).version
Copy-Item "project/build/pulseblocks-$version.jar" run/mods/pulseblocks.jar -Force
& ./run.ps1
Set-Location $PSScriptRoot
Get-Content run/logs/latest.log | Select-String 'PASS|tests passed|ERROR'
if (!(Select-String -Path run/logs/latest.log -Pattern 'All 1 required tests passed' -Quiet)) {throw 'GameTest failed'}
