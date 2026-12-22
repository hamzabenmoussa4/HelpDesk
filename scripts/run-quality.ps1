param(
  [string] $ApiBaseUrl = 'http://localhost:8081/api'
)

$ErrorActionPreference = 'Stop'
$root = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$reports = Join-Path $root 'docs/rapports'
New-Item -ItemType Directory -Force -Path $reports | Out-Null
$results = [ordered]@{}

function Invoke-LoggedCommand {
  param([string] $Name, [string] $WorkingDirectory, [scriptblock] $Command)
  $log = Join-Path $reports "$Name.log"
  Push-Location $WorkingDirectory
  try {
    & $Command 2>&1 | Tee-Object -FilePath $log
    $code = $LASTEXITCODE
  } finally { Pop-Location }
  $results[$Name] = $code
  if ($code -ne 0) { throw "$Name a échoué (code $code). Voir $log" }
}

Invoke-LoggedCommand 'maven-junit' (Join-Path $root 'Backend_HelpDesk') { .\mvnw.cmd clean test }
Invoke-LoggedCommand 'postman-newman' $root {
  npx --yes newman run postman/HelpDesk.postman_collection.json `
    -e postman/local.postman_environment.json `
    --env-var "baseUrl=$ApiBaseUrl" `
    --reporters cli,junit `
    --reporter-junit-export docs/rapports/postman.xml
}
Invoke-LoggedCommand 'angular-vitest' (Join-Path $root 'Frontend_HelpDesk') { npm test -- --watch=false --reporters=junit --output-file=../docs/rapports/angular.xml }
Invoke-LoggedCommand 'angular-build' (Join-Path $root 'Frontend_HelpDesk') { npm run build }

$mavenSuites = Get-ChildItem (Join-Path $root 'Backend_HelpDesk/target/surefire-reports') -Filter 'TEST-*.xml' | ForEach-Object { [xml](Get-Content $_.FullName -Raw) }
$mavenTests = ($mavenSuites | ForEach-Object { [int]$_.testsuite.tests } | Measure-Object -Sum).Sum
$mavenFailures = ($mavenSuites | ForEach-Object { [int]$_.testsuite.failures + [int]$_.testsuite.errors } | Measure-Object -Sum).Sum
$postmanXml = [xml](Get-Content (Join-Path $reports 'postman.xml') -Raw)
$postmanRequests = [int]$postmanXml.testsuites.tests
$postmanAssertions = $postmanXml.SelectNodes('//testcase').Count
$angularXml = [xml](Get-Content (Join-Path $reports 'angular.xml') -Raw)
$angularTests = [int]$angularXml.testsuites.tests
$angularFailures = [int]$angularXml.testsuites.failures + [int]$angularXml.testsuites.errors

$lines = @(
  '# Dernière exécution de la suite qualité',
  '',
  "Date locale : $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss zzz')",
  "Commit testé : $(git -C $root rev-parse --short HEAD)",
  "API : $ApiBaseUrl",
  '',
  '| Étape | Code de sortie | Trace |',
  '| --- | ---: | --- |'
)
foreach ($name in $results.Keys) { $lines += "| $name | $($results[$name]) | ``$name.log`` |" }
$lines += ''
$lines += "Maven/JUnit : $mavenTests tests, $mavenFailures échec(s). Postman : $postmanRequests requêtes, $postmanAssertions assertions. Angular/Vitest : $angularTests tests, $angularFailures échec(s)."
$lines += 'Rapports JUnit : `Backend_HelpDesk/target/surefire-reports/`, `postman.xml` et `angular.xml`.'
Set-Content -Path (Join-Path $reports 'execution-latest.md') -Value $lines -Encoding utf8
Write-Host "Suite terminée. Rapport : $($reports)/execution-latest.md"
