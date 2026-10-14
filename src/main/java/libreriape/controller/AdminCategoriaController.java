package libreriape.controller;


import libreriape.entity.Categoria;
import libreriape.service.CategoriaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/admin/categorias")
public class AdminCategoriaController {

    @Autowired
    private CategoriaService categoriaService;


    @GetMapping
    public String mostrarCategorias( Model model,
                                    @RequestParam(required = false) String exito) {

        model.addAttribute("listaCategorias", categoriaService.listarTodas());
        model.addAttribute("categoria",       new Categoria());
        model.addAttribute("mensajeExito",    exito != null ? "Operación realizada correctamente." : null);

        return "admin/categorias";
    }


    @PostMapping("/guardar")
    public String guardarCategoria(@ModelAttribute Categoria categoria) {
        categoriaService.guardar(categoria);
        return "redirect:/admin/categorias?exito=true";
    }


    @GetMapping("/estado/{id}")
    public String toggleEstado(@PathVariable Long id) {
        categoriaService.toggleEstado(id);
        return "redirect:/admin/categorias";
    }
}