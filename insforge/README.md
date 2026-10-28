# 🦖 Godzila AI — Infraestructura RAG con InsForge

Este módulo implementa el sistema RAG (Retrieval-Augmented Generation) para el asistente **Godzila AI** de la librería, utilizando **InsForge** como infraestructura exclusiva para la capa de Inteligencia Artificial (PostgreSQL, pgvector, Model Gateway y Edge Functions).

---

## 📁 Estructura de Archivos Creados

```
c:/libreria/insforge/
├── migrations/
│   └── 001_create_documents_and_vector.sql  # Extensión vector, tabla documents, índice HNSW y RPC match_documents
├── functions/
│   ├── ingest/
│   │   └── index.ts                         # Edge Function de fragmentación (~500 tokens) y embeddings
│   └── ask/
│       └── index.ts                         # Edge Function de búsqueda semántica y respuesta con LLM
├── test-document.txt                        # Texto de prueba de 3 párrafos de la librería
└── README.md                                # Esta guía completa de despliegue y uso
```

---

## 🚀 Paso 1: Configurar la Base de Datos en InsForge

Aplica la migración SQL para activar `pgvector`, crear la tabla `documents` y la función `match_documents`:

```bash
# Opción A: Ejecutar el archivo SQL directamente mediante el CLI
npx -y @insforge/cli db query "$(cat insforge/migrations/001_create_documents_and_vector.sql)"

# En Windows PowerShell:
$sql = Get-Content -Raw insforge/migrations/001_create_documents_and_vector.sql
npx -y @insforge/cli db query $sql
```

Verifica que la tabla y la extensión estén activas:
```bash
npx -y @insforge/cli db tables
```

---

## 🔑 Paso 2: Configurar la Clave de Model Gateway (OpenRouter)

Obtén o configura la clave de OpenRouter en los secretos del proyecto InsForge:

```bash
# Configuración automática del Model Gateway
npx -y @insforge/cli ai setup

# O agregarlo directamente a los secretos de las Edge Functions
npx -y @insforge/cli secrets add OPENROUTER_API_KEY "tu_clave_de_openrouter"
```

---

## ⚡ Paso 3: Desplegar las Edge Functions

Despliega las dos Edge Functions en InsForge:

```bash
# 1. Desplegar función de ingesta
npx -y @insforge/cli functions deploy ingest --file ./insforge/functions/ingest/index.ts --name "RAG Ingest" --description "Fragmenta texto en ~500 tokens y genera embeddings"

# 2. Desplegar función de consulta RAG
npx -y @insforge/cli functions deploy ask --file ./insforge/functions/ask/index.ts --name "RAG Ask" --description "Búsqueda vectorial con pgvector y generación de respuestas con LLM"

# 3. Verificar estado de las funciones
npx -y @insforge/cli functions list
```

---

## 🧪 Paso 4: Ingesta del Documento de Prueba (3 Párrafos)

Utiliza el texto preparado en `insforge/test-document.txt` para alimentar la base de conocimiento:

### Comando `curl`:
```bash
curl -X POST "https://r262uvrn.us-east.insforge.app/functions/v1/ingest" \
  -H "Content-Type: application/json" \
  -d '{
    "source": "Politicas_Libreria_Central.txt",
    "text": "La Librería Central fue fundada en el año 2010 y se ha consolidado como un referente cultural especializado en literatura clásica, narrativa de ciencia ficción latinoamericana y textos universitarios de ingeniería y ciencias de la salud. Contamos con un catálogo de más de veinte mil títulos físicos y una sección dedicada a publicaciones independientes de autores locales, manteniendo un control exhaustivo de inventario mediante nuestro sistema digital.\n\nNuestra política de compras y garantías establece que los clientes pueden realizar cambios o devoluciones dentro de los primeros quince días calendario posteriores a la compra, siempre que el ejemplar se encuentre en perfecto estado y se presente el comprobante de pago original o factura electrónica. Adicionalmente, los estudiantes universitarios y docentes acreditados con carnet vigente acceden a un descuento preferencial del diez por ciento en todos los libros técnicos y de investigación científica.\n\nEl horario de atención presencial en nuestra sede principal es de lunes a sábado de 9:00 a.m. a 8:00 p.m., y domingos de 10:00 a.m. a 2:00 p.m. Para compras en línea, los pedidos locales dentro de la ciudad metropolitana se entregan el mismo día, mientras que los envíos a provincias se gestionan a través de servicio de mensajería certificado con un plazo de entrega garantizado de 48 a 72 horas hábiles."
  }'
```

### Respuesta esperada de `ingest`:
```json
{
  "success": true,
  "message": "Se ingirieron correctamente 1 fragmentos en InsForge.",
  "source": "Politicas_Libreria_Central.txt",
  "chunks_count": 1,
  "records": [
    {
      "id": 1,
      "source": "Politicas_Libreria_Central.txt [chunk 1/1]",
      "created_at": "2026-10-28T15:00:00Z"
    }
  ]
}
```

---

## 🔍 Paso 5: Verificación de Consultas

### Caso A: Pregunta cuya respuesta SÍ está disponible en los documentos

**Pregunta:** *¿Cuáles son los plazos y condiciones para devolver un libro y qué descuento tienen los estudiantes?*

```bash
curl -X POST "https://r262uvrn.us-east.insforge.app/functions/v1/ask" \
  -H "Content-Type: application/json" \
  -d '{
    "question": "¿Cuáles son los plazos y condiciones para devolver un libro y qué descuento tienen los estudiantes?"
  }'
```

**Respuesta esperada:**
```json
{
  "question": "¿Cuáles son los plazos y condiciones para devolver un libro y qué descuento tienen los estudiantes?",
  "answer": "Los cambios o devoluciones pueden realizarse dentro de los primeros quince días calendario posteriores a la compra, siempre que el ejemplar esté en perfecto estado y se presente el comprobante de pago original o factura electrónica. Por otro lado, los estudiantes universitarios y docentes con carnet vigente cuentan con un descuento preferencial del 10% en libros técnicos y de investigación científica.",
  "sources": [
    "Politicas_Libreria_Central.txt [chunk 1/1]"
  ],
  "matches_count": 1,
  "matches": [
    {
      "id": 1,
      "source": "Politicas_Libreria_Central.txt [chunk 1/1]",
      "similarity": 0.8245,
      "snippet": "Nuestra política de compras y garantías establece que los clientes pueden realizar cambios o devoluciones dentro de los primeros quince días calendario..."
    }
  ]
}
```

---

### Caso B: Pregunta cuya respuesta NO está disponible en los documentos

**Pregunta:** *¿Cuál es el costo y tiempo de entrega de envíos internacionales a Japón o España?*

```bash
curl -X POST "https://r262uvrn.us-east.insforge.app/functions/v1/ask" \
  -H "Content-Type: application/json" \
  -d '{
    "question": "¿Cuál es el costo y tiempo de entrega de envíos internacionales a Japón o España?"
  }'
```

**Respuesta esperada (Regla estricta):**
```json
{
  "question": "¿Cuál es el costo y tiempo de entrega de envíos internacionales a Japón o España?",
  "answer": "«No tengo esa información en mis documentos»",
  "sources": [
    "Politicas_Libreria_Central.txt [chunk 1/1]"
  ],
  "matches_count": 1
}
```

---

## 🌐 Paso 6: Integración en la Interfaz Web (Godzila UI)

El archivo `c:/libreria/src/main/resources/static/js/godzila.js` ya ha sido actualizado para:
1. Enviar las preguntas del usuario directamente al endpoint de InsForge: `https://r262uvrn.us-east.insforge.app/functions/v1/ask`.
2. Mostrar un indicador interactivo de procesamiento (*"Godzila está consultando el catálogo y documentos..."*).
3. Mostrar la respuesta generada por el LLM junto con la lista de fuentes consultadas (`📚 Fuentes consultadas: ...`).
4. Si la información no existe en los documentos, Godzila responde fielmente: *«No tengo esa información en mis documentos»*.
