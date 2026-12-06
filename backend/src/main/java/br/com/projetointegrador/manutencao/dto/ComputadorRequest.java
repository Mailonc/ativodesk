package br.com.projetointegrador.manutencao.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ComputadorRequest(
        @NotBlank @Size(max = 40) String patrimonio,
        @NotBlank @Size(max = 80) String marca,
        @NotBlank @Size(max = 100) String modelo,
        @NotBlank @Size(max = 100) String numeroSerie,
        @NotBlank @Size(max = 120) String localizacao,
        @Size(max = 120) String imagemId,
        Boolean imagemPadrao
) {}
