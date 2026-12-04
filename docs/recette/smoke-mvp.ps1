# Smoke MVP S&E (PowerShell) - verifie les endpoints critiques locaux.
param(
  [string]$BaseUrl = "http://localhost:8080"
)
$ErrorActionPreference = "Continue"
function Hit($name, $method, $path, $token=$null, $body=$null) {
  $headers = @{}
  if ($token) { $headers["Authorization"] = "Bearer $token" }
  try {
    if ($body) { $r = Invoke-WebRequest -UseBasicParsing -Method $method -Uri ($BaseUrl + $path) -Headers $headers -ContentType "application/json" -Body $body }
    else { $r = Invoke-WebRequest -UseBasicParsing -Method $method -Uri ($BaseUrl + $path) -Headers $headers }
    Write-Host "[OK] $name $($r.StatusCode) $path"
  } catch {
    $status = $_.Exception.Response.StatusCode.value__
    Write-Host "[INFO] $name $status $path"
  }
}
Hit "health" GET "/actuator/health"
Hit "login invalid (attendu 401)" POST "/api/v1/auth/login" $null '{"email":"x@y.z","password":"bad"}'
Write-Host "Smoke termine. Pour flux metier, renseigner token admin."
