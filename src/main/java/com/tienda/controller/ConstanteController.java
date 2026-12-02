package com.tienda.controller;

import com.tienda.domain.Constante;
import com.tienda.service.ConstanteService;
import java.util.NoSuchElementException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/constante")
public class ConstanteController {

    private final ConstanteService constanteService;

    public ConstanteController(ConstanteService constanteService) {
        this.constanteService = constanteService;
    }

    @GetMapping("/listado")
    public String listado(Model model) {
        var lista = constanteService.getConstantes();

        model.addAttribute("constantes", lista);
        model.addAttribute("totalConstantes", lista.size());
        model.addAttribute("constante", new Constante());

        return "constante/listado";
    }

    @PostMapping("/guardar")
    public String guardar(Constante constante,
                          RedirectAttributes flash) {
        try {
            constanteService.save(constante);
            flash.addFlashAttribute("todoOk", "Constante guardada.");
        } catch (IllegalArgumentException | NoSuchElementException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/constante/listado";
    }

    @PostMapping("/eliminar")
    public String eliminar(@RequestParam Integer idConstante,
                           RedirectAttributes flash) {
        try {
            constanteService.delete(idConstante);
            flash.addFlashAttribute("todoOk", "Constante eliminada.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/constante/listado";
    }

    @GetMapping("/modificar/{idConstante}")
    public String modificar(@PathVariable Integer idConstante,
                            Model model,
                            RedirectAttributes flash) {
        try {
            model.addAttribute("constante",
                    constanteService.getConstante(idConstante));

            return "constante/modifica";
        } catch (NoSuchElementException e) {
            flash.addFlashAttribute("error", e.getMessage());

            return "redirect:/constante/listado";
        }
    }
}
