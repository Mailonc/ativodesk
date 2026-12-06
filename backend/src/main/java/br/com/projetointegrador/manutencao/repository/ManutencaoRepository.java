package br.com.projetointegrador.manutencao.repository;

import br.com.projetointegrador.manutencao.model.Manutencao;
import br.com.projetointegrador.manutencao.model.StatusManutencao;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ManutencaoRepository extends JpaRepository<Manutencao, Long> {
    List<Manutencao> findAllByOrderByDataAberturaDescIdDesc();
    List<Manutencao> findByComputadorIdOrderByDataAberturaDescIdDesc(Long computadorId);
    long countByStatus(StatusManutencao status);
}
