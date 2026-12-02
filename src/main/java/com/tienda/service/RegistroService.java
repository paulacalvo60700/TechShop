package com.tienda.service;

import com.tienda.domain.Constante;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class RegistroService {

    private final ConstanteService constanteService;

    public RegistroService(ConstanteService constanteService) {
        this.constanteService = constanteService;
    }

    public String getServidor() {

        Optional<Constante> constante =
                constanteService.getConstante("servidor.http");

        return constante.isPresent()
                ? constante.get().getValor()
                : "localhost";
    }
}
