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
$rag = Join-Path $projectRoot 'rag'
$ragPython = Join-Path $rag '.venv\Scripts\python.exe'
if (Test-Path $ragPython) {
  Start-Process powershell -WindowStyle Hidden -WorkingDirectory $rag -ArgumentList '-NoExit', '-Command', '& .\.venv\Scripts\python.exe -m uvicorn rag_api:app --host 127.0.0.1 --port 8001'
} else {
  Write-Host 'RAG .venv not found; Spring Boot will start with RAG fallback. See README.md.' -ForegroundColor Yellow
}
Start-Process powershell -WindowStyle Hidden -WorkingDirectory $backend -ArgumentList '-NoExit', '-Command', 'mvn spring-boot:run'
Start-Process powershell -WindowStyle Hidden -WorkingDirectory $frontend -ArgumentList '-NoExit', '-Command', 'npm run dev -- --host 0.0.0.0'
Write-Host 'AI Private Chef is starting: http://localhost:5173' -ForegroundColor Green
Start-Sleep -Seconds 5
Start-Process 'http://localhost:5173'
