package br.com.projetointegrador.manutencao.dto;

import br.com.projetointegrador.manutencao.model.Computador;
import java.time.LocalDateTime;

public record ComputadorResponse(Long id, String patrimonio, String marca, String modelo, String numeroSerie,
                                 String localizacao, LocalDateTime criadoEm, ImagemResponse imagem) {
    public static ComputadorResponse from(Computador computador) {
        return new ComputadorResponse(computador.getId(), computador.getPatrimonio(), computador.getMarca(),
                computador.getModelo(), computador.getNumeroSerie(), computador.getLocalizacao(), computador.getCriadoEm(),
                ImagemResponse.from(computador.getImagem()));
    }
}
