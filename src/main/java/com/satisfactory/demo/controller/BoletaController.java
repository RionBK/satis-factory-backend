package com.satisfactory.demo.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.satisfactory.demo.model.Boleta;
import com.satisfactory.demo.model.DetalleBoleta;
import com.satisfactory.demo.model.Producto;
import com.satisfactory.demo.model.Usuario;
import com.satisfactory.demo.repository.BoletaRepository;
import com.satisfactory.demo.repository.ProductoRepository;
import com.satisfactory.demo.repository.UsuarioRepository;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/boletas")
@Tag(name = "Boletas y Órdenes", description = "Registro de compras y consulta de órdenes")
public class BoletaController {

    private final BoletaRepository boletaRepository;
    private final UsuarioRepository usuarioRepository;
    private final ProductoRepository productoRepository;

    public BoletaController(BoletaRepository boletaRepository, UsuarioRepository usuarioRepository, ProductoRepository productoRepository) {
        this.boletaRepository = boletaRepository;
        this.usuarioRepository = usuarioRepository;
        this.productoRepository = productoRepository;
    }

    @GetMapping
    @Operation(summary = "Listar todas las boletas/órdenes (Administrador y Vendedor)")
    public List<Boleta> listarTodas() {
        return boletaRepository.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener detalle de una boleta por ID")
    public ResponseEntity<Boleta> obtenerPorId(@PathVariable Long id) {
        return boletaRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @Operation(summary = "Generar una nueva boleta desde el carrito")
    public ResponseEntity<?> crearBoleta(@RequestBody Map<String, Object> payload) {
        Long usuarioId = Long.valueOf(payload.get("usuarioId").toString());
        Usuario usuario = usuarioRepository.findById(usuarioId).orElse(null);
        if (usuario == null) {
            return ResponseEntity.badRequest().body(Map.of("message", "Usuario no encontrado"));
        }

        Boleta boleta = new Boleta();
        boleta.setUsuario(usuario);

        Object rawItems = payload.get("items");
        List<DetalleBoleta> detalles = new ArrayList<>();
        Double totalCalculado = 0.0;

        if (rawItems instanceof List<?> listaItems) {
            for (Object obj : listaItems) {
                if (obj instanceof Map<?, ?> item) {
                    Long productoId = Long.valueOf(item.get("productoId").toString());
                    int cantidad = Integer.parseInt(item.get("cantidad").toString());

                    Producto prod = productoRepository.findById(productoId).orElse(null);
                    if (prod != null) {
                        Double precio = prod.getPrecio() != null ? prod.getPrecio() : 0.0;

                        DetalleBoleta det = new DetalleBoleta();
                        det.setBoleta(boleta);
                        det.setProducto(prod);
                        det.setCantidad(cantidad);
                        det.setPrecioUnitario(precio);
                        detalles.add(det);

                        totalCalculado += precio * cantidad;
                    }
                }
            }
        }

        boleta.setDetalles(detalles);
        boleta.setTotal(totalCalculado);
        Boleta guardada = boletaRepository.save(boleta);

        return ResponseEntity.ok(guardada);
    }
}