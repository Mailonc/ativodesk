package br.com.projetointegrador.manutencao.controller;

import br.com.projetointegrador.manutencao.dto.ImagemBuscaResponse;
import br.com.projetointegrador.manutencao.service.ImagemBuscaService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/imagens")
public class ImagemController {
    private final ImagemBuscaService imagemBuscaService;

    public ImagemController(ImagemBuscaService imagemBuscaService) {
        this.imagemBuscaService = imagemBuscaService;
    }

    @GetMapping("/pesquisa")
    public ImagemBuscaResponse pesquisar(
            @RequestParam String marca,
            @RequestParam String modelo,
            @RequestParam(defaultValue = "false") boolean atualizar) {
        return imagemBuscaService.pesquisar(marca, modelo, atualizar);
    }
}
