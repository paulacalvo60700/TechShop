package com.tienda.controller;

import com.tienda.domain.Factura;
import com.tienda.service.CarritoService;
import com.tienda.service.FacturaService;
import jakarta.servlet.http.HttpSession;
import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/carrito")
public class CarritoController {

    private final CarritoService carritoService;
    private final FacturaService facturaService;

    public CarritoController(CarritoService carritoService,
                             FacturaService facturaService) {
        this.carritoService = carritoService;
        this.facturaService = facturaService;
    }

    @GetMapping({"", "/", "/listado"})
    public String listado(HttpSession session, Model model) {
        model.addAttribute("items",
                carritoService.obtenerCarrito(session));
        model.addAttribute("total",
                carritoService.calcularTotal(session));
        session.setAttribute("totalCarrito",
        carritoService.calcularTotal(session));
        
        return "carrito/listado";
    }

@PostMapping(value = "/agregar",
        headers = "X-Requested-With!=XMLHttpRequest")
public String agregar(@RequestParam Integer idProducto,
                          HttpSession session,
                          RedirectAttributes flash) {
        try {
            carritoService.agregarItem(idProducto, session);
            flash.addFlashAttribute("todoOk", "Producto agregado al carrito.");
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/carrito/listado";
    }

    @GetMapping("/modificar/{idProducto}")
    public String modificar(@PathVariable Integer idProducto,
                            HttpSession session, Model model) {

        var item = carritoService.getItem(idProducto, session);

        if (item.isEmpty()) {
            return "redirect:/carrito/listado";
        }

        model.addAttribute("item", item.get());
        return "carrito/modifica";
    }

    @PostMapping("/actualizar")
    public String actualizar(@RequestParam Integer idProducto,
                             @RequestParam int cantidad,
                             HttpSession session,
                             RedirectAttributes flash) {
        try {
            carritoService.actualizarItem(idProducto, cantidad, session);
            flash.addFlashAttribute("todoOk", "Cantidad actualizada.");
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/carrito/listado";
    }

    @PostMapping("/eliminar")
    public String eliminar(@RequestParam Integer idProducto,
                           HttpSession session) {

        carritoService.eliminarItem(idProducto, session);

        return "redirect:/carrito/listado";
    }

    @PostMapping({"/facturar", "/confirmar"})
    public String facturar(HttpSession session, Principal principal,
                           RedirectAttributes flash) {
        try {
            Integer idFactura;

            synchronized (session) {
                idFactura = carritoService.facturar(
                        principal.getName(), session);

                carritoService.vaciarCarrito(session);
                session.removeAttribute("totalCarrito");
                
            }

            return "redirect:/carrito/verFactura/" + idFactura;

        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("error", e.getMessage());
            return "redirect:/carrito/listado";
        }
    }

    @GetMapping("/verFactura/{idFactura}")
    public String verFactura(@PathVariable Integer idFactura,
                             Principal principal, Model model) {

        Factura factura = facturaService.getFacturaConVentas(idFactura);

        if (!factura.getUsuario().getUsername().equals(principal.getName())) {
            return "redirect:/acceso_denegado";
        }

        model.addAttribute("factura", factura);
        return "carrito/verFactura";
    }
    @PostMapping(value = "/agregar",
        headers = "X-Requested-With=XMLHttpRequest")
public String agregarAjax(@RequestParam Integer idProducto,
                          HttpSession session,
                          jakarta.servlet.http.HttpServletResponse response)
        throws java.io.IOException {

    try {
        carritoService.agregarItem(idProducto, session);

        session.setAttribute("totalCarrito",
                carritoService.calcularTotal(session));

        return "general/fragmentos :: botonCarrito";

    } catch (IllegalArgumentException e) {
        response.setStatus(400);
        response.setContentType("text/plain;charset=UTF-8");
        response.getWriter().write(e.getMessage());
        return null;
    }
}
}
