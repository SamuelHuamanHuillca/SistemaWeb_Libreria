package libreriape.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class RagService {

    private static final String SYSTEM_INSTRUCTION = """
            Eres Godzila, el asistente inteligente oficial de la librería. Tu función es responder a las preguntas del usuario basándote EXCLUSIVAMENTE en los fragmentos de documentos recuperados que se adjuntan a continuación.

            REGLAS CRÍTICAS Y OBLIGATORIAS:
            1. Responde única y exclusivamente con información que esté respaldada por los fragmentos de contexto.
            2. Si la información solicitada NO está presente en los fragmentos de documentos proporcionados, tu respuesta DEBE SER EXACTAMENTE:
            «No tengo esa información en mis documentos»
            No agregues explicaciones adicionales, suposiciones ni inventes información si no está disponible.
            3. Si la respuesta sí está en los fragmentos, elabora una respuesta clara, concisa y profesional en español, mencionando las fuentes correspondientes.""";

    private static final Pattern SENTENCE_SPLIT = Pattern.compile("(?<=[.?!])\\s+");

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Value("${rag.gemini.api-key:}")
    private String geminiApiKey;

    @Value("${rag.groq.api-key:}")
    private String groqApiKey;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Divide un texto largo en fragmentos manejables con solapamiento para preservar contexto.
     */
    public List<String> chunkText(String text, int targetTokens, int overlapTokens) {
        int targetChars = targetTokens * 4;
        int overlapChars = overlapTokens * 4;

        String cleanedText = text.replace("\r\n", "\n").trim();
        if (cleanedText.length() <= targetChars) {
            return List.of(cleanedText);
        }

        String[] paragraphs = cleanedText.split("\\n\\s*\\n");
        List<String> chunks = new ArrayList<>();
        StringBuilder currentChunk = new StringBuilder();

        for (String para : paragraphs) {
            String trimmedPara = para.trim();
            if (trimmedPara.isEmpty()) continue;

            if (trimmedPara.length() > targetChars) {
                String[] sentences = SENTENCE_SPLIT.split(trimmedPara);
                for (String sentence : sentences) {
                    String candidate = (currentChunk + " " + sentence).trim();
                    if (candidate.length() > targetChars) {
                        if (!currentChunk.toString().trim().isEmpty()) {
                            String finalized = currentChunk.toString().trim();
                            chunks.add(finalized);
                            String overlap = finalized.length() > overlapChars
                                    ? finalized.substring(finalized.length() - overlapChars)
                                    : finalized;
                            currentChunk = new StringBuilder(overlap + " " + sentence);
                        } else {
                            chunks.add(sentence.trim());
                            currentChunk = new StringBuilder();
                        }
                    } else {
                        currentChunk = new StringBuilder(candidate);
                    }
                }
            } else {
                String separator = currentChunk.isEmpty() ? "" : "\n\n";
                String candidate = (currentChunk + separator + trimmedPara).trim();
                if (candidate.length() > targetChars) {
                    String finalized = currentChunk.toString().trim();
                    chunks.add(finalized);
                    String overlap = finalized.length() > overlapChars
                            ? finalized.substring(finalized.length() - overlapChars)
                            : finalized;
                    currentChunk = new StringBuilder(overlap + "\n\n" + trimmedPara);
                } else {
                    currentChunk = new StringBuilder(candidate);
                }
            }
        }

        if (!currentChunk.toString().trim().isEmpty()) {
            chunks.add(currentChunk.toString().trim());
        }

        return chunks;
    }

    /**
     * Genera el vector de 768 dimensiones usando Google Gemini Embeddings.
     */
    private List<Double> getGeminiEmbedding(String text) throws Exception {
        String cleanKey = geminiApiKey == null ? "" : geminiApiKey.replaceFirst("(?i)^GEMINI_API_KEY[=\\s]+", "").trim();
        if (cleanKey.isEmpty() || cleanKey.equals("PON_AQUI_TU_GEMINI_API_KEY")) {
            throw new IllegalStateException("GEMINI_API_KEY no configurada en el archivo .env");
        }

        Map<String, Object> bodyV1Beta = Map.of(
                "content", Map.of("parts", List.of(Map.of("text", text))),
                "outputDimensionality", 768
        );

        HttpResponse<String> response = postJson(
                "https://generativelanguage.googleapis.com/v1beta/models/gemini-embedding-001:embedContent",
                Map.of("x-goog-api-key", cleanKey),
                bodyV1Beta
        );

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            Map<String, Object> bodyV1 = Map.of(
                    "content", Map.of("parts", List.of(Map.of("text", text)))
            );
            response = postJson(
                    "https://generativelanguage.googleapis.com/v1/models/gemini-embedding-001:embedContent",
                    Map.of("x-goog-api-key", cleanKey),
                    bodyV1
            );
        }

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new RuntimeException("Error en Google Gemini Embeddings (" + response.statusCode() + "): " + response.body());
        }

        JsonNode root = objectMapper.readTree(response.body());
        JsonNode valuesNode = root.path("embedding").path("values");
        if (!valuesNode.isArray() || valuesNode.isEmpty()) {
            throw new RuntimeException("Respuesta inválida del servicio de embeddings de Gemini.");
        }

        List<Double> values = new ArrayList<>(valuesNode.size());
        for (JsonNode val : valuesNode) {
            values.add(val.asDouble());
        }
        return values;
    }

    private String toVectorLiteral(List<Double> values) {
        return "[" + values.stream()
                .map(v -> String.format(Locale.US, "%.8f", v))
                .collect(Collectors.joining(",")) + "]";
    }

    /**
     * Ingresa texto crudo: fragmenta, vectoriza con Gemini y almacena en Supabase (tabla documents).
     */
    public Map<String, Object> ingest(String rawText, String source) throws Exception {
        String docSource = (source == null || source.isBlank()) ? "documento_general" : source.trim();
        List<String> chunks = chunkText(rawText, 500, 50);
        List<Map<String, Object>> insertedRecords = new ArrayList<>();

        String sql = "INSERT INTO public.documents (content, source, embedding) VALUES (?, ?, ?::vector) RETURNING id, source";

        for (int i = 0; i < chunks.size(); i++) {
            String chunk = chunks.get(i);
            List<Double> embedding = getGeminiEmbedding(chunk);
            String vectorLiteral = toVectorLiteral(embedding);
            String chunkSource = docSource + " [chunk " + (i + 1) + "/" + chunks.size() + "]";

            Map<String, Object> inserted = jdbcTemplate.queryForMap(sql, chunk, chunkSource, vectorLiteral);
            insertedRecords.add(Map.of(
                    "id", ((Number) inserted.get("id")).longValue(),
                    "source", String.valueOf(inserted.get("source"))
            ));
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("message", "Se ingirieron correctamente " + chunks.size() + " fragmentos en Supabase con Google Gemini (768 dim).");
        result.put("source", docSource);
        result.put("chunks_count", chunks.size());
        result.put("records", insertedRecords);
        return result;
    }

    /**
     * Consulta RAG: vectoriza pregunta, busca en Supabase match_documents y genera respuesta con Groq/Gemini.
     */
    public Map<String, Object> ask(String question) throws Exception {
        List<Double> queryEmbedding = getGeminiEmbedding(question);
        String vectorLiteral = toVectorLiteral(queryEmbedding);

        String sql = "SELECT id, content, source, similarity FROM public.match_documents(?::vector, ?, ?)";
        List<Map<String, Object>> matches = jdbcTemplate.queryForList(sql, vectorLiteral, 5, 0.15);

        if (matches.isEmpty()) {
            Map<String, Object> emptyRes = new LinkedHashMap<>();
            emptyRes.put("question", question);
            emptyRes.put("answer", "«No tengo esa información en mis documentos»");
            emptyRes.put("sources", List.of());
            emptyRes.put("matches_count", 0);
            return emptyRes;
        }

        StringBuilder contextBuilder = new StringBuilder();
        Set<String> uniqueSources = new LinkedHashSet<>();
        List<Map<String, Object>> formattedMatches = new ArrayList<>();

        for (int i = 0; i < matches.size(); i++) {
            Map<String, Object> doc = matches.get(i);
            long id = ((Number) doc.get("id")).longValue();
            String content = doc.get("content") != null ? doc.get("content").toString() : "";
            String source = doc.get("source") != null ? doc.get("source").toString() : "Documento";
            double similarity = doc.get("similarity") != null ? ((Number) doc.get("similarity")).doubleValue() : 0.0;

            if (!source.isBlank()) {
                uniqueSources.add(source);
            }

            if (i > 0) contextBuilder.append("\n\n");
            contextBuilder.append(String.format(
                    Locale.US,
                    "[Fragmento %d] (Fuente: %s, Similitud: %.1f%%):\n%s",
                    i + 1, source, similarity * 100.0, content
            ));

            formattedMatches.add(Map.of(
                    "id", id,
                    "source", source,
                    "similarity", Math.round(similarity * 10000.0) / 10000.0,
                    "snippet", content.length() > 150 ? content.substring(0, 150) + "..." : content
            ));
        }

        String answer = generateAnswer(question, contextBuilder.toString());

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("question", question);
        response.put("answer", answer);
        response.put("sources", new ArrayList<>(uniqueSources));
        response.put("matches_count", matches.size());
        response.put("matches", formattedMatches);
        return response;
    }

    private String generateAnswer(String question, String contextText) throws Exception {
        if (groqApiKey != null && !groqApiKey.isBlank()) {
            try {
                return generateAnswerWithGroq(question, contextText);
            } catch (Exception groqErr) {
                System.err.println("[RAG] Fallo en Groq, recurriendo a respaldo Gemini: " + groqErr.getMessage());
            }
        }

        if (geminiApiKey != null && !geminiApiKey.isBlank() && !geminiApiKey.equals("PON_AQUI_TU_GEMINI_API_KEY")) {
            return generateAnswerWithGemini(question, contextText);
        }

        throw new IllegalStateException("No hay proveedores de IA configurados en .env (se requiere GROQ_API_KEY o GEMINI_API_KEY).");
    }

    private String generateAnswerWithGroq(String question, String contextText) throws Exception {
        String userPrompt = "--- FRAGMENTOS DE DOCUMENTOS RECUPERADOS ---\n" +
                contextText +
                "\n--------------------------------------------\n\nPregunta del usuario:\n" +
                question;

        List<String> groqModels = List.of(
                "openai/gpt-oss-120b",
                "qwen/qwen3.8-27b",
                "openai/gpt-oss-20b"
        );

        for (String model : groqModels) {
            try {
                Map<String, Object> payload = Map.of(
                        "model", model,
                        "messages", List.of(
                                Map.of("role", "system", "content", SYSTEM_INSTRUCTION),
                                Map.of("role", "user", "content", userPrompt)
                        ),
                        "temperature", 0.1,
                        "max_tokens", 800
                );

                HttpResponse<String> res = postJson(
                        "https://api.groq.com/openai/v1/chat/completions",
                        Map.of("Authorization", "Bearer " + groqApiKey.trim()),
                        payload
                );

                if (res.statusCode() >= 200 && res.statusCode() < 300) {
                    JsonNode root = objectMapper.readTree(res.body());
                    String content = root.path("choices").path(0).path("message").path("content").asText("").trim();
                    if (!content.isEmpty()) return content;
                }
            } catch (Exception ignored) {
                // Intentar siguiente modelo
            }
        }

        throw new RuntimeException("No se pudo obtener respuesta de los modelos de Groq.");
    }

    private String generateAnswerWithGemini(String question, String contextText) throws Exception {
        String cleanKey = geminiApiKey.replaceFirst("(?i)^GEMINI_API_KEY[=\\s]+", "").trim();
        String userPrompt = SYSTEM_INSTRUCTION +
                "\n\n--- FRAGMENTOS DE DOCUMENTOS RECUPERADOS ---\n" +
                contextText +
                "\n--------------------------------------------\n\nPregunta del usuario:\n" +
                question;

        List<String> modelsToTry = List.of("gemini-3.8-flash", "gemini-3.7-flash");
        List<String> errors = new ArrayList<>();

        for (String model : modelsToTry) {
            try {
                Map<String, Object> payload = Map.of(
                        "contents", List.of(Map.of(
                                "role", "user",
                                "parts", List.of(Map.of("text", userPrompt))
                        )),
                        "generationConfig", Map.of(
                                "temperature", 0.1,
                                "maxOutputTokens", 800
                        )
                );

                HttpResponse<String> res = postJson(
                        "https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent",
                        Map.of("x-goog-api-key", cleanKey),
                        payload
                );

                if (res.statusCode() >= 200 && res.statusCode() < 300) {
                    JsonNode root = objectMapper.readTree(res.body());
                    String answer = root.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("").trim();
                    if (!answer.isEmpty()) return answer;
                    errors.add(model + ": Respuesta vacía");
                } else {
                    errors.add(model + " (HTTP " + res.statusCode() + ")");
                }
            } catch (Exception e) {
                errors.add(model + ": " + e.getMessage());
            }
        }

        throw new RuntimeException("Error en servicio de IA Gemini: " + String.join("; ", errors));
    }


    private HttpResponse<String> postJson(String url, Map<String, String> headers, Object body) throws Exception {
        String json = objectMapper.writeValueAsString(body);
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(20))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json));

        for (Map.Entry<String, String> entry : headers.entrySet()) {
            builder.header(entry.getKey(), entry.getValue());
        }

        return httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }
}
