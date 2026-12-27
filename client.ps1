Set-Location $PSScriptRoot
. ./project/env.ps1
& "$bin/javac" -proc:none -cp $runtime CheckAssets.java
if ($LASTEXITCODE) {throw 'compile'}
$version = (Get-Content project/resources/fabric.mod.json -Raw | ConvertFrom-Json).version
$jar=(Get-Item "project/build/pulseblocks-$version.jar").FullName
$ErrorActionPreference='Continue'
& "$bin/java" -Xmx1g '-XX:ActiveProcessorCount=4' -cp ".;$jar;$runtime" CheckAssets > client.log 2>&1
if ($LASTEXITCODE) {Get-Content client.log -Tail 15; throw "Asset checks failed"}
Get-Content client.log | Select-String "PASS item"
