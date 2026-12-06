package br.com.projetointegrador.manutencao.repository;

import br.com.projetointegrador.manutencao.model.Computador;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ComputadorRepository extends JpaRepository<Computador, Long> {
    boolean existsByPatrimonioIgnoreCase(String patrimonio);
    boolean existsByPatrimonioIgnoreCaseAndIdNot(String patrimonio, Long id);
    List<Computador> findByPatrimonioContainingIgnoreCaseOrMarcaContainingIgnoreCaseOrModeloContainingIgnoreCaseOrNumeroSerieContainingIgnoreCaseOrLocalizacaoContainingIgnoreCaseOrderByPatrimonioAsc(
            String patrimonio, String marca, String modelo, String numeroSerie, String localizacao);
}
