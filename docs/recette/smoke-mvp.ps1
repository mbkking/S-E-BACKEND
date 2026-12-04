# Smoke MVP S&E (PowerShell) - verifie les endpoints critiques locaux.
param(
  [string]$BaseUrl = "http://localhost:8080"
)
$ErrorActionPreference = "Stop"
function Hit($name, $method, $path, $token=$null, $body=$null) {
  $headers = @{}
  if ($token) { $headers["Authorization"] = "Bearer $token" }
  try {
    if ($body) { $r = Invoke-WebRequest -UseBasicParsing -Method $method -Uri ($BaseUrl + $path) -Headers $headers -ContentType "application/json" -Body $body }
    else { $r = Invoke-WebRequest -UseBasicParsing -Method $method -Uri ($BaseUrl + $path) -Headers $headers }
    Write-Host "[OK] $name $($r.StatusCode) $path"
  } catch {
    $status = $_.Exception.Response.StatusCode.value__
    Write-Host "[KO] $name $status $path"
    throw
  }
}
Hit "health" GET "/actuator/health"
Write-Host "Smoke termine. Pour les flux auth/metier, fournir un token et etendre le script."
