#!/bin/bash
set -e

echo ""
echo "========================================================"
echo "  🦖 DESPLIEGUE RAG GODZILA AI EN INSFORGE"
echo "========================================================"
echo ""

# 1. Base de datos
echo "[1/5] Aplicando migración en PostgreSQL (pgvector, tabla documents, match_documents)..."
SQL_CONTENT=$(cat "$(dirname "$0")/migrations/001_create_documents_and_vector.sql")
npx -y @insforge/cli db query "$SQL_CONTENT" || echo "Nota: La migración continuará si los objetos ya existían."

# 2. Configuración de Model Gateway
echo ""
echo "[2/5] Configurando Model Gateway en InsForge..."
npx -y @insforge/cli ai setup

# 3. Despliegue de Edge Functions
echo ""
echo "[3/5] Desplegando Edge Function 'ingest'..."
npx -y @insforge/cli functions deploy ingest --file "$(dirname "$0")/functions/ingest/index.ts" --name "RAG Ingest"

echo ""
echo "[4/5] Desplegando Edge Function 'ask'..."
npx -y @insforge/cli functions deploy ask --file "$(dirname "$0")/functions/ask/index.ts" --name "RAG Ask"

echo ""
echo "Verificando funciones desplegadas:"
npx -y @insforge/cli functions list

# 4. Ingesta de texto de prueba
echo ""
echo "[5/5] Ingestando documento de prueba (3 párrafos)..."
DOC_TEXT=$(cat "$(dirname "$0")/test-document.txt")

# Usar node o curl para enviar el JSON de forma segura
node -e '
const fs = require("fs");
const text = fs.readFileSync("'"$(dirname "$0")"'/test-document.txt", "utf8");
fetch("https://r262uvrn.us-east.insforge.app/functions/v1/ingest", {
  method: "POST",
  headers: { "Content-Type": "application/json" },
  body: JSON.stringify({ source: "Politicas_Libreria_Central.txt", text: text })
})
.then(r => r.json())
.then(data => console.log("✔ Resultado de ingesta:", JSON.stringify(data, null, 2)))
.catch(err => console.error("✖ Error:", err));
'

echo ""
echo "========================================================"
echo "  🧪 PRUEBAS DE VERIFICACIÓN"
echo "========================================================"
echo ""

# Prueba A: Información disponible
echo "▶ Prueba A: Pregunta con respuesta disponible en el texto..."
curl -s -X POST "https://r262uvrn.us-east.insforge.app/functions/v1/ask" \
  -H "Content-Type: application/json" \
  -d '{"question": "¿Cuáles son las condiciones y plazos para realizar devoluciones de libros?"}' | grep -o '"answer":"[^"]*"' || true

echo ""
# Prueba B: Información no disponible
echo "▶ Prueba B: Pregunta sin respuesta en el texto..."
curl -s -X POST "https://r262uvrn.us-east.insforge.app/functions/v1/ask" \
  -H "Content-Type: application/json" \
  -d '{"question": "¿Cuánto cuesta el envío marítimo internacional a Japón?"}' | grep -o '"answer":"[^"]*"' || true

echo ""
echo "✔ Despliegue y pruebas finalizados."
