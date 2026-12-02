package libreriape.controller;

import libreriape.service.RagService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/usuario/rag")
public class RagController {

    @Autowired
    private RagService ragService;

    @PostMapping("/ingest")
    public ResponseEntity<Map<String, Object>> ingest(@RequestBody Map<String, Object> body) {
        try {
            Object textObj = body.get("text") != null ? body.get("text") : body.get("content");
            String text = textObj != null ? textObj.toString() : "";
            String source = body.get("source") != null ? body.get("source").toString() : "documento_general";

            if (text.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of(
                        "error", "El campo 'text' es obligatorio y debe contener texto."
                ));
            }

            return ResponseEntity.ok(ragService.ingest(text, source));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of(
                    "error", "Error durante el proceso de ingesta",
                    "detail", e.getMessage() != null ? e.getMessage() : e.toString()
            ));
        }
    }

    @PostMapping("/ask")
    public ResponseEntity<Map<String, Object>> ask(@RequestBody Map<String, Object> body) {
        try {
            Object qObj = body.get("question") != null ? body.get("question")
                    : (body.get("query") != null ? body.get("query") : body.get("prompt"));
            String question = qObj != null ? qObj.toString().trim() : "";

            if (question.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                        "error", "El campo 'question' no puede estar vacío."
                ));
            }

            return ResponseEntity.ok(ragService.ask(question));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of(
                    "error", "Error procesando la consulta RAG",
                    "detail", e.getMessage() != null ? e.getMessage() : e.toString()
            ));
        }
    }
}
