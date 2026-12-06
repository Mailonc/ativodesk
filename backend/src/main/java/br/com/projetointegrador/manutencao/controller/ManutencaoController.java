package br.com.projetointegrador.manutencao.controller;

import br.com.projetointegrador.manutencao.dto.ManutencaoRequest;
import br.com.projetointegrador.manutencao.dto.ManutencaoResponse;
import br.com.projetointegrador.manutencao.service.ManutencaoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/manutencoes")
public class ManutencaoController {
    private final ManutencaoService service;

    public ManutencaoController(ManutencaoService service) {
        this.service = service;
    }

    @GetMapping
    public List<ManutencaoResponse> listar() {
        return service.listar(null);
    }

    @GetMapping("/{id}")
    public ManutencaoResponse buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ManutencaoResponse criar(@Valid @RequestBody ManutencaoRequest request) {
        return service.criar(request);
    }

    @PutMapping("/{id}")
    public ManutencaoResponse atualizar(@PathVariable Long id, @Valid @RequestBody ManutencaoRequest request) {
        return service.atualizar(id, request);
    }
}
