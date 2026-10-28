# ==============================================================================
# Script de Despliegue y Verificación RAG - Godzila AI (InsForge)
# ==============================================================================

$ErrorActionPreference = "Continue"

Write-Host "`n========================================================" -ForegroundColor Green
Write-Host "  🦖 DESPLIEGUE RAG GODZILA AI EN INSFORGE" -ForegroundColor Green
Write-Host "========================================================`n" -ForegroundColor Green

# 1. Base de datos: migración SQL
Write-Host "[1/5] Aplicando migración en PostgreSQL (pgvector, tabla documents, match_documents)..." -ForegroundColor Cyan
npx -y @insforge/cli db migrations up --all
if ($LASTEXITCODE -eq 0) {
    Write-Host "  ✔ Migración aplicada exitosamente." -ForegroundColor Green
} else {
    Write-Host "  ⚠ Si la migración ya estaba aplicada, el proceso continuará." -ForegroundColor Yellow
}

# 2. Configuración de Model Gateway (OpenRouter)
Write-Host "`n[2/5] Verificando clave de OpenRouter en Model Gateway..." -ForegroundColor Cyan
npx -y @insforge/cli ai setup

# 3. Despliegue de Edge Functions
Write-Host "`n[3/5] Desplegando Edge Function 'ingest'..." -ForegroundColor Cyan
$ingestPath = Join-Path $PSScriptRoot "functions\ingest\index.ts"
npx -y @insforge/cli functions deploy ingest --file $ingestPath --name "RAG Ingest"

Write-Host "`n[4/5] Desplegando Edge Function 'ask'..." -ForegroundColor Cyan
$askPath = Join-Path $PSScriptRoot "functions\ask\index.ts"
npx -y @insforge/cli functions deploy ask --file $askPath --name "RAG Ask"

# Listar funciones desplegadas
Write-Host "`nVerificando estado de funciones desplegadas:" -ForegroundColor Cyan
npx -y @insforge/cli functions list

# 4. Ingesta de texto de prueba
Write-Host "`n[5/5] Ingestando documento de prueba de 3 párrafos..." -ForegroundColor Cyan
$docPath = Join-Path $PSScriptRoot "test-document.txt"
if (Test-Path $docPath) {
    $textToIngest = Get-Content -Raw $docPath
    $ingestPayload = @{
        source = "Politicas_Libreria_Central.txt"
        text = $textToIngest
    } | ConvertTo-Json -Compress

    $ingestUrl = "https://r262uvrn.us-east.insforge.app/functions/v1/ingest"
    
    try {
        $ingestResponse = Invoke-RestMethod -Uri $ingestUrl -Method Post -ContentType "application/json; charset=utf-8" -Body $ingestPayload
        Write-Host "  ✔ Documento ingerido correctamente:" -ForegroundColor Green
        $ingestResponse | ConvertTo-Json -Depth 3 | Write-Host
    } catch {
        Write-Host "  ✖ Error al contactar endpoint de ingesta: $($_.Exception.Message)" -ForegroundColor Red
    }
}

# 5. Pruebas de verificación
Write-Host "`n========================================================" -ForegroundColor Magenta
Write-Host "  🧪 PRUEBAS DE VERIFICACIÓN AUTOMÁTICAS" -ForegroundColor Magenta
Write-Host "========================================================`n" -ForegroundColor Magenta

$askUrl = "https://r262uvrn.us-east.insforge.app/functions/v1/ask"

# Prueba A: Información disponible
Write-Host "▶ Prueba A: Pregunta cuya respuesta SÍ existe en el documento..." -ForegroundColor Cyan
$q1 = "¿Cuáles son las condiciones y plazos para realizar devoluciones de libros?"
Write-Host "  Pregunta: $q1" -ForegroundColor Gray

try {
    $body1 = @{ question = $q1 } | ConvertTo-Json -Compress
    $resp1 = Invoke-RestMethod -Uri $askUrl -Method Post -ContentType "application/json; charset=utf-8" -Body $body1
    Write-Host "  Respuesta de Godzila:" -ForegroundColor Green
    Write-Host "  $($resp1.answer)`n" -ForegroundColor White
    if ($resp1.sources) {
        Write-Host "  Fuentes: $($resp1.sources -join ', ')" -ForegroundColor DarkGray
    }
} catch {
    Write-Host "  Error en Prueba A: $($_.Exception.Message)" -ForegroundColor Red
}

# Prueba B: Información NO disponible
Write-Host "`n▶ Prueba B: Pregunta cuya respuesta NO existe en el documento..." -ForegroundColor Cyan
$q2 = "¿Cuál es el costo del envío marítimo internacional a Japón?"
Write-Host "  Pregunta: $q2" -ForegroundColor Gray

try {
    $body2 = @{ question = $q2 } | ConvertTo-Json -Compress
    $resp2 = Invoke-RestMethod -Uri $askUrl -Method Post -ContentType "application/json; charset=utf-8" -Body $body2
    Write-Host "  Respuesta de Godzila (Debe ser estricta):" -ForegroundColor Green
    Write-Host "  $($resp2.answer)`n" -ForegroundColor White
} catch {
    Write-Host "  Error en Prueba B: $($_.Exception.Message)" -ForegroundColor Red
}

Write-Host "`n✔ Proceso de despliegue y pruebas completado.`n" -ForegroundColor Green
