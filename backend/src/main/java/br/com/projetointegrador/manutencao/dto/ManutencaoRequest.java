package br.com.projetointegrador.manutencao.dto;

import br.com.projetointegrador.manutencao.model.StatusManutencao;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record ManutencaoRequest(
        @NotNull Long computadorId,
        @NotBlank @Size(max = 1000) String defeito,
        @NotNull LocalDate dataAbertura,
        LocalDate previsaoSaida,
        LocalDate dataConclusao,
        @Size(max = 1500) String solucao,
        @NotNull StatusManutencao status
) {}
