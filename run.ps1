. ./project/env.ps1
New-Item -Force -ItemType Directory run/mods,boot | Out-Null
Copy-Item $api.FullName run/mods -Force
& "$bin/javac" -proc:none -cp $runtime -d boot Boot.java
if ($LASTEXITCODE) {throw 'compile'}
$ErrorActionPreference="Continue"
Set-Location run
$env:CLASSPATH = "../boot;$runtime"
& "$bin/java" -Xmx1450m '-XX:ActiveProcessorCount=4' Boot --tests pulsetest:mechanics > console.log 2>&1
if ($LASTEXITCODE) {
    Get-Content console.log -Tail 40
    throw "GameTest process exited with code $LASTEXITCODE"
}
