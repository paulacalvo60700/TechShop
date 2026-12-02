package com.tienda.controller;

import com.tienda.service.UsuarioService;
import java.security.Principal;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/usuario_rol")
public class UsuarioRolController {

    private final UsuarioService usuarioService;

    public UsuarioRolController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping("/mantenimiento")
    public String mantenimiento(
            @RequestParam(required = false) String username,
            Model model) {

        model.addAttribute("username", username);

        if (username != null && !username.isBlank()) {

            var resultado = usuarioService.getUsuario(username.trim());

            if (resultado.isPresent()) {
                var usuario = resultado.get();
                var asignados = usuario.getRoles();

                var disponibles = usuarioService.getRoles().stream()
                    .filter(rol -> asignados.stream().noneMatch(
                        r -> r.getIdRol().equals(rol.getIdRol())))
                    .toList();

                model.addAttribute("usuario", usuario);
                model.addAttribute("rolesAsignados", asignados);
                model.addAttribute("rolesDisponibles", disponibles);

            } else {
                model.addAttribute("error", "Usuario no encontrado.");
            }
        }

        return "usuario_rol/mantenimiento";
    }

    @PostMapping("/asignar")
    public String asignar(@RequestParam String username,
                          @RequestParam Integer idRol,
                          RedirectAttributes flash) {

        try {
            usuarioService.asignarRol(username, idRol);
            flash.addFlashAttribute("todoOk", "Rol asignado correctamente.");
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }

        flash.addAttribute("username", username);
        return "redirect:/usuario_rol/mantenimiento";
    }

    @PostMapping("/eliminar")
    public String eliminar(@RequestParam String username,
                           @RequestParam Integer idRol,
                           Principal principal,
                           RedirectAttributes flash) {

        try {
            usuarioService.eliminarRol(
                username, idRol, principal.getName());

            flash.addFlashAttribute("todoOk", "Rol revocado correctamente.");
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }

        flash.addAttribute("username", username);
        return "redirect:/usuario_rol/mantenimiento";
    }
}
