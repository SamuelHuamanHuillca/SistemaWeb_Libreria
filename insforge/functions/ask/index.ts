import { createClient } from "npm:@insforge/sdk";

// Cabeceras CORS universales
const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
  "Access-Control-Allow-Headers": "Content-Type, Authorization, x-api-key",
};

/**
 * Genera el embedding de la pregunta mediante Google Gemini text-embedding-004 (768 dimensiones).
 */
async function getGeminiQueryEmbedding(query: string, apiKey: string): Promise<number[]> {
  const url = `https://generativelanguage.googleapis.com/v1beta/models/text-embedding-004:embedContent?key=${apiKey}`;

  const response = await fetch(url, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
    },
    body: JSON.stringify({
      model: "models/text-embedding-004",
      content: {
        parts: [{ text: query }],
      },
    }),
  });

  if (!response.ok) {
    const errText = await response.text();
    throw new Error(`Error en Google Gemini Embeddings: ${response.status} - ${errText}`);
  }

  const data = await response.json();
  const values = data?.embedding?.values;

  if (!values || !Array.isArray(values)) {
    throw new Error("Respuesta inválida del servicio de embeddings de Gemini");
  }

  return values;
}

/**
 * Consulta a Gemini 1.5 Flash utilizando el contexto recuperado.
 */
async function generateAnswerWithGemini(
  question: string,
  contextText: string,
  apiKey: string
): Promise<string> {
  const systemInstruction = `Eres Godzila, el asistente inteligente oficial de la librería. Tu función es responder a las preguntas del usuario basándote EXCLUSIVAMENTE en los fragmentos de documentos recuperados que se adjuntan a continuación.

REGLAS CRÍTICAS Y OBLIGATORIAS:
1. Responde única y exclusivamente con información que esté respaldada por los fragmentos de contexto.
2. Si la información solicitada NO está presente en los fragmentos de documentos proporcionados, tu respuesta DEBE SER EXACTAMENTE:
«No tengo esa información en mis documentos»
No agregues explicaciones adicionales, suposiciones ni inventes información si no está disponible.
3. Si la respuesta sí está en los fragmentos, elabora una respuesta clara, concisa y profesional en español, mencionando las fuentes correspondientes.`;

  const userPrompt = `${systemInstruction}

--- FRAGMENTOS DE DOCUMENTOS RECUPERADOS ---
${contextText}
--------------------------------------------

Pregunta del usuario:
${question}`;

  const url = `https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=${apiKey}`;

  const response = await fetch(url, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
    },
    body: JSON.stringify({
      contents: [
        {
          role: "user",
          parts: [{ text: userPrompt }],
        },
      ],
      generationConfig: {
        temperature: 0.1, // Baja temperatura para fidelidad estricta al contexto
        maxOutputTokens: 800,
      },
    }),
  });

  if (!response.ok) {
    const errText = await response.text();
    throw new Error(`Error en Google Gemini 1.5 Flash: ${response.status} - ${errText}`);
  }

  const result = await response.json();
  const answer = result?.candidates?.[0]?.content?.parts?.[0]?.text?.trim();

  return answer || "No se pudo generar una respuesta.";
}

export default async function (req: Request): Promise<Response> {
  if (req.method === "OPTIONS") {
    return new Response(null, { status: 204, headers: corsHeaders });
  }

  if (req.method !== "POST") {
    return new Response(
      JSON.stringify({ error: "Método no permitido. Use POST." }),
      { status: 405, headers: { ...corsHeaders, "Content-Type": "application/json" } }
    );
  }

  try {
    const body = await req.json().catch(() => null);
    if (!body) {
      return new Response(
        JSON.stringify({ error: "Cuerpo de solicitud JSON requerido con el campo 'question'." }),
        { status: 400, headers: { ...corsHeaders, "Content-Type": "application/json" } }
      );
    }

    const question = (body.question || body.query || body.prompt || "").trim();

    if (!question) {
      return new Response(
        JSON.stringify({ error: "El campo 'question' no puede estar vacío." }),
        { status: 400, headers: { ...corsHeaders, "Content-Type": "application/json" } }
      );
    }

    // Resolver clave de Gemini
    const geminiApiKey =
      Deno.env.get("GEMINI_API_KEY") ||
      Deno.env.get("GOOGLE_API_KEY") ||
      req.headers.get("x-gemini-key") ||
      body.apiKey;

    if (!geminiApiKey) {
      return new Response(
        JSON.stringify({
          error: "Clave GEMINI_API_KEY no configurada. Agrégala con: npx -y @insforge/cli secrets add GEMINI_API_KEY <tu-clave>",
        }),
        { status: 500, headers: { ...corsHeaders, "Content-Type": "application/json" } }
      );
    }

    // Configurar cliente de InsForge
    const insforgeUrl = Deno.env.get("INSFORGE_BASE_URL") || "https://r262uvrn.us-east.insforge.app";
    const insforgeKey =
      Deno.env.get("INSFORGE_API_KEY") ||
      Deno.env.get("ANON_KEY") ||
      "ik_26a03f0d59c4255bed6a32617cd2f551";

    const insforge = createClient({
      baseUrl: insforgeUrl,
      anonKey: insforgeKey,
    });

    // 1. Generar embedding de la pregunta mediante text-embedding-004 (768 dim)
    const queryEmbedding = await getGeminiQueryEmbedding(question, geminiApiKey);

    // 2. Recuperar los 5 fragmentos más relevantes de la BD InsForge
    const { data: documents, error: searchError } = await insforge.database.rpc(
      "match_documents",
      {
        query_embedding: queryEmbedding,
        match_count: 5,
        match_threshold: 0.15,
      }
    );

    if (searchError) {
      throw new Error(`Error al ejecutar búsqueda vectorial: ${JSON.stringify(searchError)}`);
    }

    const matches = Array.isArray(documents) ? documents : [];

    // Si no se encontró ningún fragmento relevante, responder de inmediato
    if (matches.length === 0) {
      return new Response(
        JSON.stringify({
          question: question,
          answer: "«No tengo esa información en mis documentos»",
          sources: [],
          matches_count: 0,
        }),
        { status: 200, headers: { ...corsHeaders, "Content-Type": "application/json" } }
      );
    }

    // 3. Preparar contexto estructurado y fuentes únicas
    const contextText = matches
      .map(
        (doc: { id: number; content: string; source: string; similarity: number }, idx: number) =>
          `[Fragmento ${idx + 1}] (Fuente: ${doc.source || "Documento"}, Similitud: ${(doc.similarity * 100).toFixed(1)}%):\n${doc.content}`
      )
      .join("\n\n");

    const uniqueSources = Array.from(
      new Set(matches.map((doc: { source: string }) => doc.source).filter(Boolean))
    );

    // 4. Enviar contexto y pregunta a Gemini 1.5 Flash
    const answer = await generateAnswerWithGemini(
      question,
      contextText,
      geminiApiKey
    );

    return new Response(
      JSON.stringify({
        question: question,
        answer: answer,
        sources: uniqueSources,
        matches_count: matches.length,
        matches: matches.map((m: { id: number; content: string; source: string; similarity: number }) => ({
          id: m.id,
          source: m.source,
          similarity: Number(m.similarity.toFixed(4)),
          snippet: m.content.length > 150 ? m.content.slice(0, 150) + "..." : m.content,
        })),
      }),
      { status: 200, headers: { ...corsHeaders, "Content-Type": "application/json" } }
    );
  } catch (err: unknown) {
    const error = err as Error;
    return new Response(
      JSON.stringify({
        error: "Error procesando la consulta RAG",
        detail: error?.message || String(error),
      }),
      { status: 500, headers: { ...corsHeaders, "Content-Type": "application/json" } }
    );
  }
}
