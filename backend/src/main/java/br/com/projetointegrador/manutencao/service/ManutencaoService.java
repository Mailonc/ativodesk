package br.com.projetointegrador.manutencao.service;

import br.com.projetointegrador.manutencao.dto.ManutencaoRequest;
import br.com.projetointegrador.manutencao.dto.ManutencaoResponse;
import br.com.projetointegrador.manutencao.exception.RegraDeNegocioException;
import br.com.projetointegrador.manutencao.exception.RecursoNaoEncontradoException;
import br.com.projetointegrador.manutencao.model.Manutencao;
import br.com.projetointegrador.manutencao.model.StatusManutencao;
import br.com.projetointegrador.manutencao.repository.ManutencaoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional
public class ManutencaoService {
    private final ManutencaoRepository repository;
    private final ComputadorService computadorService;

    public ManutencaoService(ManutencaoRepository repository, ComputadorService computadorService) {
        this.repository = repository;
        this.computadorService = computadorService;
    }

    @Transactional(readOnly = true)
    public List<ManutencaoResponse> listar(Long computadorId) {
        List<Manutencao> manutencoes = computadorId == null
                ? repository.findAllByOrderByDataAberturaDescIdDesc()
                : repository.findByComputadorIdOrderByDataAberturaDescIdDesc(computadorId);
        return manutencoes.stream().map(ManutencaoResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ManutencaoResponse buscar(Long id) {
        return ManutencaoResponse.from(obter(id));
    }

    public ManutencaoResponse criar(ManutencaoRequest request) {
        validar(request);
        Manutencao manutencao = new Manutencao(computadorService.obter(request.computadorId()),
                request.defeito().trim(), request.dataAbertura());
        manutencao.atualizar(request.defeito().trim(), request.dataAbertura(), request.previsaoSaida(),
                request.dataConclusao(), limpar(request.solucao()), request.status());
        return ManutencaoResponse.from(repository.save(manutencao));
    }

    public ManutencaoResponse atualizar(Long id, ManutencaoRequest request) {
        validar(request);
        Manutencao manutencao = obter(id);
        if (!manutencao.getComputador().getId().equals(request.computadorId())) {
            throw new RegraDeNegocioException("Não é permitido transferir uma manutenção para outro computador.");
        }
        manutencao.atualizar(request.defeito().trim(), request.dataAbertura(), request.previsaoSaida(),
                request.dataConclusao(), limpar(request.solucao()), request.status());
        return ManutencaoResponse.from(repository.save(manutencao));
    }

    public Manutencao obter(Long id) {
        return repository.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Manutenção não encontrada: " + id));
    }

    private void validar(ManutencaoRequest request) {
        if (request.previsaoSaida() != null && request.previsaoSaida().isBefore(request.dataAbertura())) {
            throw new RegraDeNegocioException("A previsão de saída não pode ser anterior à data de abertura.");
        }
        if (request.dataConclusao() != null && request.dataConclusao().isBefore(request.dataAbertura())) {
            throw new RegraDeNegocioException("A data de conclusão não pode ser anterior à data de abertura.");
        }
        boolean concluida = request.status() == StatusManutencao.CONCLUIDA;
        if (concluida && (request.dataConclusao() == null || request.solucao() == null || request.solucao().isBlank())) {
            throw new RegraDeNegocioException("Manutenções concluídas exigem data de conclusão e solução aplicada.");
        }
        if (!concluida && request.dataConclusao() != null) {
            throw new RegraDeNegocioException("Informe data de conclusão somente para manutenções concluídas.");
        }
    }

    private String limpar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}
