package com.satisfactory.demo.controller;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.satisfactory.demo.model.Usuario;
import com.satisfactory.demo.repository.UsuarioRepository;
import com.satisfactory.demo.security.JwtUtil;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Autenticación", description = "Endpoints para registro e inicio de sesión con JWT")
public class AuthController {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthController(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesión y obtener token JWT")
    public ResponseEntity<?> login(@RequestBody Map<String, String> credenciales) {
        String email = credenciales.get("email");
        String password = credenciales.get("password");

        Optional<Usuario> usuarioOpt = usuarioRepository.findByEmail(email);

        if (usuarioOpt.isPresent()) {
            Usuario u = usuarioOpt.get();
            boolean passwordValida = u.getPassword() != null && (
                    u.getPassword().startsWith("$2a$")
                            ? passwordEncoder.matches(password, u.getPassword())
                            : u.getPassword().equals(password)
            );

            if (passwordValida) {
                String rolSeguro = (u.getRol() != null && !u.getRol().isEmpty()) ? u.getRol() : "Cliente";
                String token = jwtUtil.generarToken(u.getEmail(), rolSeguro);

                Map<String, Object> datosUsuario = new HashMap<>();
                datosUsuario.put("id", u.getId());
                datosUsuario.put("nombre", u.getNombre());
                datosUsuario.put("email", u.getEmail());
                datosUsuario.put("rol", rolSeguro);

                Map<String, Object> respuesta = new HashMap<>();
                respuesta.put("status", "success");
                respuesta.put("token", token);
                respuesta.put("usuario", datosUsuario);

                return ResponseEntity.ok(respuesta);
            }
        }

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("status", "error", "message", "Credenciales inválidas"));
    }

    @PostMapping("/registro")
    @Operation(summary = "Registrar un nuevo usuario")
    public ResponseEntity<?> registro(@RequestBody Usuario nuevoUsuario) {
        if (usuarioRepository.findByEmail(nuevoUsuario.getEmail()).isPresent()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("status", "error", "message", "El correo ya está registrado"));
        }

        nuevoUsuario.setPassword(passwordEncoder.encode(nuevoUsuario.getPassword()));
        if (nuevoUsuario.getRol() == null || nuevoUsuario.getRol().isEmpty()) {
            nuevoUsuario.setRol("Cliente");
        }

        Usuario usuarioGuardado = usuarioRepository.save(nuevoUsuario);
        return ResponseEntity.ok(Map.of("status", "success", "id", usuarioGuardado.getId()));
    }
}