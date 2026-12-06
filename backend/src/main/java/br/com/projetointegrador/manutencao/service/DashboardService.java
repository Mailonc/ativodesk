package br.com.projetointegrador.manutencao.service;

import br.com.projetointegrador.manutencao.dto.DashboardResponse;
import br.com.projetointegrador.manutencao.model.StatusManutencao;
import br.com.projetointegrador.manutencao.repository.ComputadorRepository;
import br.com.projetointegrador.manutencao.repository.ManutencaoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {
    private final ComputadorRepository computadores;
    private final ManutencaoRepository manutencoes;

    public DashboardService(ComputadorRepository computadores, ManutencaoRepository manutencoes) {
        this.computadores = computadores;
        this.manutencoes = manutencoes;
    }

    @Transactional(readOnly = true)
    public DashboardResponse resumo() {
        return new DashboardResponse(computadores.count(), manutencoes.count(),
                manutencoes.countByStatus(StatusManutencao.PENDENTE),
                manutencoes.countByStatus(StatusManutencao.EM_MANUTENCAO),
                manutencoes.countByStatus(StatusManutencao.CONCLUIDA));
    }
}
