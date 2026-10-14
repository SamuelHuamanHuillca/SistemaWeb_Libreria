package libreriape.controller;

import libreriape.entity.Libro;
import libreriape.service.LibroService;
import libreriape.service.CategoriaService;
import libreriape.service.ProveedorService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@Controller
@RequestMapping("/admin/libros")
public class AdminLibroController {

    @Autowired
    private LibroService libroService;

    @Autowired
    private CategoriaService categoriaService;

    @Autowired
    private ProveedorService proveedorService;


    @GetMapping
    public String mostrarLibros( Model model,
                                @RequestParam(required = false) String exito) {


        model.addAttribute("listaLibros",      libroService.listarTodos());
        model.addAttribute("listaCategorias",  categoriaService.listarActivas());
        model.addAttribute("listaProveedores", proveedorService.listarActivos());
        model.addAttribute("libro",            new Libro());
        model.addAttribute("mensajeExito",     exito != null ? "Operación realizada correctamente." : null);

        return "admin/libros";
    }


    @PostMapping("/guardar")
    public String guardarLibro(@ModelAttribute Libro libro,
                               @RequestParam(value = "archivoImagen", required = false)
                               MultipartFile archivoImagen) {

        libroService.guardar(libro, archivoImagen);
        return "redirect:/admin/libros?exito=true";
    }


    @GetMapping("/estado/{id}")
    public String toggleEstado(@PathVariable Long id) {
        libroService.toggleEstado(id);
        return "redirect:/admin/libros";
    }
}