package com.tienda.service;

import com.tienda.domain.*;
import com.tienda.repository.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CarritoService {

    private static final String ATTRIBUTE_CARRITO = "carrito";

    private final ProductoRepository productoRepository;
    private final FacturaRepository facturaRepository;
    private final VentaRepository ventaRepository;
    private final UsuarioRepository usuarioRepository;
    private final EntityManager entityManager;

    public CarritoService(ProductoRepository productoRepository,
                          FacturaRepository facturaRepository,
                          VentaRepository ventaRepository,
                          UsuarioRepository usuarioRepository,
                          EntityManager entityManager) {
        this.productoRepository = productoRepository;
        this.facturaRepository = facturaRepository;
        this.ventaRepository = ventaRepository;
        this.usuarioRepository = usuarioRepository;
        this.entityManager = entityManager;
    }

    @SuppressWarnings("unchecked")
    public List<Item> obtenerCarrito(HttpSession session) {
        Object carrito = session.getAttribute(ATTRIBUTE_CARRITO);

        if (carrito instanceof List<?>) {
            return (List<Item>) carrito;
        }

        List<Item> items = new ArrayList<>();
        session.setAttribute(ATTRIBUTE_CARRITO, items);
        return items;
    }

    public Optional<Item> getItem(Integer idProducto, HttpSession session) {
        return obtenerCarrito(session).stream()
                .filter(i -> i.getProducto().getIdProducto().equals(idProducto))
                .findFirst();
    }

    public void agregarItem(Integer idProducto, HttpSession session) {
        Producto producto = productoRepository.findById(idProducto)
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado."));

        if (!producto.isActivo() || producto.getExistencias() <= 0) {
            throw new IllegalArgumentException("Producto no disponible.");
        }

        Optional<Item> existente = getItem(idProducto, session);

        if (existente.isPresent()) {
            Item item = existente.get();

            if (item.getCantidad() >= producto.getExistencias()) {
                throw new IllegalArgumentException("No hay suficientes existencias.");
            }

            item.setProducto(producto);
            item.setPrecioHistorico(producto.getPrecio());
            item.setCantidad(item.getCantidad() + 1);
        } else {
            obtenerCarrito(session).add(
                    new Item(producto, 1, producto.getPrecio()));
        }
    }

    public void actualizarItem(Integer idProducto, int cantidad,
                               HttpSession session) {
        Producto producto = productoRepository.findById(idProducto)
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado."));

        if (!producto.isActivo() || cantidad <= 0
                || cantidad > producto.getExistencias()) {
            throw new IllegalArgumentException("Cantidad no disponible.");
        }

        Item item = getItem(idProducto, session)
                .orElseThrow(() -> new IllegalArgumentException("El producto no está en el carrito."));

        item.setProducto(producto);
        item.setPrecioHistorico(producto.getPrecio());
        item.setCantidad(cantidad);
    }

    public void eliminarItem(Integer idProducto, HttpSession session) {
        obtenerCarrito(session).removeIf(
                i -> i.getProducto().getIdProducto().equals(idProducto));
    }

    public BigDecimal calcularTotal(HttpSession session) {
        return obtenerCarrito(session).stream()
                .map(Item::getSubTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public void vaciarCarrito(HttpSession session) {
        session.removeAttribute(ATTRIBUTE_CARRITO);
    }

    @Transactional
    public Integer facturar(String username, HttpSession session) {

        List<Item> items = new ArrayList<>(obtenerCarrito(session));

        if (items.isEmpty()) {
            throw new IllegalArgumentException("El carrito está vacío.");
        }

        Usuario usuario = usuarioRepository.findByUsernameAndActivoTrue(username)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado o inactivo."));

        items.sort(Comparator.comparing(
                i -> i.getProducto().getIdProducto()));

        LocalDateTime ahora = LocalDateTime.now();
        BigDecimal total = BigDecimal.ZERO;
        List<Venta> ventas = new ArrayList<>();

        for (Item item : items) {

            Producto producto = entityManager.find(
                    Producto.class,
                    item.getProducto().getIdProducto(),
                    LockModeType.PESSIMISTIC_WRITE);

            if (producto == null || !producto.isActivo()
                    || item.getCantidad() <= 0
                    || producto.getExistencias() < item.getCantidad()) {
                throw new IllegalArgumentException("Existencias insuficientes.");
            }

            if (producto.getPrecio().compareTo(item.getPrecioHistorico()) != 0) {
                throw new IllegalArgumentException(
                        "El precio cambió. Actualizá el producto en el carrito.");
            }

            Venta venta = new Venta();
            venta.setProducto(producto);
            venta.setCantidad(item.getCantidad());
            venta.setPrecioHistorico(producto.getPrecio());
            venta.setFechaCreacion(ahora);
            venta.setFechaModificacion(ahora);

            ventas.add(venta);

            total = total.add(producto.getPrecio()
                    .multiply(BigDecimal.valueOf(item.getCantidad())));

            producto.setExistencias(
                    producto.getExistencias() - item.getCantidad());
        }

        Factura factura = new Factura();
        factura.setUsuario(usuario);
        factura.setFecha(ahora);
        factura.setTotal(total);
        factura.setEstado(EstadoFactura.Pagada);
        factura.setFechaCreacion(ahora);
        factura.setFechaModificacion(ahora);

        facturaRepository.save(factura);

        for (Venta venta : ventas) {
            venta.setFactura(factura);
            ventaRepository.save(venta);
        }

        return factura.getIdFactura();
    }
}
