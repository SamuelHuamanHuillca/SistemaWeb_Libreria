package libreriape.controller;

import libreriape.entity.Proveedor;
import libreriape.service.ProveedorService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/admin/proveedores")
public class AdminProveedorController {

    @Autowired
    private ProveedorService proveedorService;


    @GetMapping
    public String mostrarProveedores(Model model,
                                     @RequestParam(required = false) String exito) {

        model.addAttribute("listaProveedores", proveedorService.listarTodos());
        model.addAttribute("proveedor",        new Proveedor());
        model.addAttribute("mensajeExito",     exito != null ? "Operación realizada correctamente." : null);

        return "admin/proveedores";
    }


    @PostMapping("/guardar")
    public String guardarProveedor(@ModelAttribute Proveedor proveedor) {
        proveedorService.guardar(proveedor);
        return "redirect:/admin/proveedores?exito=true";
    }

    @GetMapping("/estado/{id}")
    public String toggleEstado(@PathVariable Long id) {
        proveedorService.toggleEstado(id);
        return "redirect:/admin/proveedores";
    }
}