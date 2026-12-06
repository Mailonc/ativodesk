package br.com.projetointegrador.manutencao.controller;

import br.com.projetointegrador.manutencao.dto.ComputadorRequest;
import br.com.projetointegrador.manutencao.dto.ComputadorResponse;
import br.com.projetointegrador.manutencao.dto.ManutencaoResponse;
import br.com.projetointegrador.manutencao.service.ComputadorService;
import br.com.projetointegrador.manutencao.service.ManutencaoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/computadores")
public class ComputadorController {
    private final ComputadorService computadorService;
    private final ManutencaoService manutencaoService;

    public ComputadorController(ComputadorService computadorService, ManutencaoService manutencaoService) {
        this.computadorService = computadorService;
        this.manutencaoService = manutencaoService;
    }

    @GetMapping
    public List<ComputadorResponse> listar(@RequestParam(required = false) String busca) {
        return computadorService.listar(busca);
    }

    @GetMapping("/{id}")
    public ComputadorResponse buscar(@PathVariable Long id) {
        return computadorService.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ComputadorResponse criar(@Valid @RequestBody ComputadorRequest request) {
        return computadorService.criar(request);
    }

    @PutMapping("/{id}")
    public ComputadorResponse atualizar(@PathVariable Long id, @Valid @RequestBody ComputadorRequest request) {
        return computadorService.atualizar(id, request);
    }

    @GetMapping("/{id}/manutencoes")
    public List<ManutencaoResponse> historico(@PathVariable Long id) {
        computadorService.obter(id);
        return manutencaoService.listar(id);
    }
}
