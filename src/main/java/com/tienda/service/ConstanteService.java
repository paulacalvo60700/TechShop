package com.tienda.service;

import com.tienda.domain.Constante;
import com.tienda.repository.ConstanteRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConstanteService {

    private final ConstanteRepository constanteRepository;

    public ConstanteService(ConstanteRepository constanteRepository) {
        this.constanteRepository = constanteRepository;
    }

    @Transactional(readOnly = true)
    public List<Constante> getConstantes() {
        var lista = constanteRepository.findAll();
        return lista;
    }

    @Transactional(readOnly = true)
    public Constante getConstante(Integer idConstante) {
        return constanteRepository.findById(idConstante).orElseThrow(
            () -> new NoSuchElementException(
                "Constante con ID " + idConstante + " no encontrada."));
    }

    @Transactional(readOnly = true)
    public Optional<Constante> getConstante(String atributo) {
        return constanteRepository.findByAtributo(atributo);
    }

    @Transactional
    public void save(Constante constante) {

        if (constante.getAtributo() == null
                || constante.getAtributo().isBlank()
                || constante.getAtributo().length() > 25
                || constante.getValor() == null
                || constante.getValor().isBlank()
                || constante.getValor().length() > 150) {
            throw new IllegalArgumentException("Datos de la constante inválidos.");
        }

        var existente = constanteRepository.findByAtributo(
                constante.getAtributo());

        if (existente.isPresent()
                && !existente.get().getIdConstante()
                .equals(constante.getIdConstante())) {
            throw new IllegalArgumentException("El atributo ya existe.");
        }

        if (constante.getIdConstante() == null) {
            constante.setFechaCreacion(LocalDateTime.now());
        } else {
            var anterior = getConstante(constante.getIdConstante());
            constante.setFechaCreacion(anterior.getFechaCreacion());
        }

        constante.setFechaModificacion(LocalDateTime.now());
        constanteRepository.saveAndFlush(constante);
    }

    @Transactional
    public void delete(Integer idConstante) {

        if (!constanteRepository.existsById(idConstante)) {
            throw new IllegalArgumentException(
                    "La constante no existe.");
        }

        try {
            constanteRepository.deleteById(idConstante);
            constanteRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new IllegalStateException(
                    "No se puede eliminar la constante. Tiene datos asociados.", e);
        }
    }
}
