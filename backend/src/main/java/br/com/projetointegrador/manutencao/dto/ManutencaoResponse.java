package br.com.projetointegrador.manutencao.dto;

import br.com.projetointegrador.manutencao.model.Manutencao;
import br.com.projetointegrador.manutencao.model.StatusManutencao;
import java.time.LocalDate;

public record ManutencaoResponse(Long id, Long computadorId, String patrimonio, String equipamento,
                                 String defeito, LocalDate dataAbertura, LocalDate previsaoSaida,
                                 LocalDate dataConclusao,
                                 String solucao, StatusManutencao status, ImagemResponse imagem) {
    public static ManutencaoResponse from(Manutencao manutencao) {
        var computador = manutencao.getComputador();
        return new ManutencaoResponse(manutencao.getId(), computador.getId(), computador.getPatrimonio(),
                computador.getMarca() + " " + computador.getModelo(), manutencao.getDefeito(),
                manutencao.getDataAbertura(), manutencao.getPrevisaoSaida(), manutencao.getDataConclusao(),
                manutencao.getSolucao(), manutencao.getStatus(), ImagemResponse.from(computador.getImagem()));
    }
}
