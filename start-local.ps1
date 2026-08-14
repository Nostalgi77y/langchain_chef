$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$envFile = Join-Path $projectRoot '.env'

if (Test-Path $envFile) {
  Get-Content $envFile | ForEach-Object {
    $line = $_.Trim()
    if ($line -and -not $line.StartsWith('#') -and $line.Contains('=')) {
      $parts = $line.Split('=', 2)
      [Environment]::SetEnvironmentVariable($parts[0].Trim(), $parts[1].Trim(), 'Process')
    }
  }
}

if (-not $env:DASHSCOPE_API_KEY -or -not $env:TAVILY_API_KEY) {
  Write-Host 'Please create .env and configure DASHSCOPE_API_KEY and TAVILY_API_KEY.' -ForegroundColor Yellow
  exit 1
}

$backend = Join-Path $projectRoot 'backend'
$frontend = Join-Path $projectRoot 'frontend'
Start-Process powershell -WindowStyle Hidden -WorkingDirectory $backend -ArgumentList '-NoExit', '-Command', 'mvn spring-boot:run'
Start-Process powershell -WindowStyle Hidden -WorkingDirectory $frontend -ArgumentList '-NoExit', '-Command', 'npm run dev -- --host 0.0.0.0'
Write-Host 'AI Private Chef is starting: http://localhost:5173' -ForegroundColor Green
Start-Sleep -Seconds 5
Start-Process 'http://localhost:5173'
