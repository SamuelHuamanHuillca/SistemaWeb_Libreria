import { createClient } from "npm:@insforge/sdk";

// Cabeceras CORS universales
const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
  "Access-Control-Allow-Headers": "Content-Type, Authorization, x-api-key",
};

/**
 * Divide el texto en fragmentos de aproximadamente 500 tokens con solapamiento (overlap).
 * Estimación: 1 token ≈ 4 caracteres (~2000 chars por chunk, ~200 chars de overlap).
 */
function chunkText(text: string, targetTokens = 500, overlapTokens = 50): string[] {
  const targetChars = targetTokens * 4;
  const overlapChars = overlapTokens * 4;

  const cleanedText = text.replace(/\r\n/g, "\n").trim();
  if (cleanedText.length <= targetChars) {
    return [cleanedText];
  }

  const paragraphs = cleanedText.split(/\n\s*\n/);
  const chunks: string[] = [];
  let currentChunk = "";

  for (const para of paragraphs) {
    const trimmedPara = para.trim();
    if (!trimmedPara) continue;

    if (trimmedPara.length > targetChars) {
      const sentences = trimmedPara.split(/(?<=[.?!])\s+/);
      for (const sentence of sentences) {
        if ((currentChunk + " " + sentence).trim().length > targetChars) {
          if (currentChunk.trim().length > 0) {
            chunks.push(currentChunk.trim());
            const overlap = currentChunk.slice(-overlapChars);
            currentChunk = overlap + " " + sentence;
          } else {
            chunks.push(sentence.trim());
            currentChunk = "";
          }
        } else {
          currentChunk = (currentChunk + " " + sentence).trim();
        }
      }
    } else {
      if ((currentChunk + "\n\n" + trimmedPara).trim().length > targetChars) {
        chunks.push(currentChunk.trim());
        const overlap = currentChunk.slice(-overlapChars);
        currentChunk = overlap + "\n\n" + trimmedPara;
      } else {
        currentChunk = currentChunk ? (currentChunk + "\n\n" + trimmedPara) : trimmedPara;
      }
    }
  }

  if (currentChunk.trim().length > 0) {
    chunks.push(currentChunk.trim());
  }

  return chunks;
}

/**
 * Obtiene el embedding vectorial utilizando Google Gemini text-embedding-004 (768 dimensiones).
 */
async function getGeminiEmbedding(text: string, apiKey: string): Promise<number[]> {
  const url = `https://generativelanguage.googleapis.com/v1beta/models/text-embedding-004:embedContent?key=${apiKey}`;

  const response = await fetch(url, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
    },
    body: JSON.stringify({
      model: "models/text-embedding-004",
      content: {
        parts: [{ text: text }],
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
        JSON.stringify({ error: "Cuerpo JSON requerido con campos 'text' o 'content'." }),
        { status: 400, headers: { ...corsHeaders, "Content-Type": "application/json" } }
      );
    }

    const rawText = body.text || body.content;
    const source = body.source || "documento_general";

    if (!rawText || typeof rawText !== "string" || !rawText.trim()) {
      return new Response(
        JSON.stringify({ error: "El campo 'text' es obligatorio y debe contener texto." }),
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

    // 1. Dividir en chunks de ~500 tokens con overlap
    const chunks = chunkText(rawText, 500, 50);
    const insertedRecords = [];

    // 2. Generar embedding con text-embedding-004 (768 dim) y guardar en InsForge
    for (let i = 0; i < chunks.length; i++) {
      const chunk = chunks[i];
      const embedding = await getGeminiEmbedding(chunk, geminiApiKey);

      const { data, error } = await insforge.database
        .from("documents")
        .insert([
          {
            content: chunk,
            source: `${source} [chunk ${i + 1}/${chunks.length}]`,
            embedding: embedding,
          },
        ])
        .select();

      if (error) {
        throw new Error(`Error insertando en InsForge Postgres: ${JSON.stringify(error)}`);
      }

      insertedRecords.push(data?.[0] || { chunk_index: i + 1 });
    }

    return new Response(
      JSON.stringify({
        success: true,
        message: `Se ingirieron correctamente ${chunks.length} fragmentos con Google Gemini (text-embedding-004, 768 dim).`,
        source: source,
        chunks_count: chunks.length,
        records: insertedRecords,
      }),
      { status: 200, headers: { ...corsHeaders, "Content-Type": "application/json" } }
    );
  } catch (err: unknown) {
    const error = err as Error;
    return new Response(
      JSON.stringify({
        error: "Error durante el proceso de ingesta",
        detail: error?.message || String(error),
      }),
      { status: 500, headers: { ...corsHeaders, "Content-Type": "application/json" } }
    );
  }
}
