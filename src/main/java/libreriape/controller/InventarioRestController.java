package libreriape.controller;

import libreriape.repository.LibroRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/inventario")

public class InventarioRestController {

    @Autowired
    private LibroRepository libroRepository;

    //  devuelve el stock real de un libro en tiempo real

    @GetMapping("/stock-real/{id}")

    public ResponseEntity<Map<String, Object>> obtenerStockReal(@PathVariable("id") Long id) {

        Map<String, Object> response = new HashMap<>();

        return libroRepository.findById(id)
                .map(libro -> {
                    response.put("success", true);
                    response.put("stockReal", libro.getStock());
                    return ResponseEntity.ok(response);})

                // si no existe el libro
                .orElseGet(() -> {
                    response.put("success", false);
                    response.put("message", "Libro no encontrado");
                    return ResponseEntity.notFound().build();          //404 sin Json
                });
    }
}