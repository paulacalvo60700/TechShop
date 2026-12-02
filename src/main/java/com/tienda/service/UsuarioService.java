package com.tienda.service;

import com.tienda.domain.Rol;
import com.tienda.domain.Usuario;
import com.tienda.repository.RolRepository;
import com.tienda.repository.UsuarioRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;

    public UsuarioService(UsuarioRepository usuarioRepository,
                          RolRepository rolRepository) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
    }

    @Transactional(readOnly = true)
    public Optional<Usuario> getUsuario(String username) {
        return usuarioRepository.findByUsername(username);
    }

    @Transactional(readOnly = true)
    public List<Rol> getRoles() {
        return rolRepository.findAll();
    }

    @Transactional
    public Usuario asignarRol(String username, Integer idRol) {

        Usuario usuario = usuarioRepository.findByUsername(username)
            .orElseThrow(() ->
                new IllegalArgumentException("Usuario no encontrado."));

        Rol rol = rolRepository.findById(idRol)
            .orElseThrow(() ->
                new IllegalArgumentException("Rol no encontrado."));

        boolean existe = usuario.getRoles().stream()
            .anyMatch(r -> r.getIdRol().equals(idRol));

        if (!existe) {
            usuario.getRoles().add(rol);
        }

        return usuarioRepository.save(usuario);
    }

    @Transactional
    public Usuario eliminarRol(String username, Integer idRol,
                               String administrador) {

        Usuario usuario = usuarioRepository.findByUsername(username)
            .orElseThrow(() ->
                new IllegalArgumentException("Usuario no encontrado."));

        Rol rol = rolRepository.findById(idRol)
            .orElseThrow(() ->
                new IllegalArgumentException("Rol no encontrado."));

        if (username.equalsIgnoreCase(administrador)
                && "ADMIN".equals(rol.getRol())) {
            throw new IllegalArgumentException(
                "No puede revocar su propio rol ADMIN.");
        }

        usuario.getRoles().removeIf(
            r -> r.getIdRol().equals(idRol));

        return usuarioRepository.save(usuario);
    }
}
