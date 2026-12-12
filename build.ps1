Set-Location "$PSScriptRoot/plugin"
mvn -q package
Write-Host "Built: plugin/target/UniversalPresence-1.0.0.jar"
