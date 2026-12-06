package br.com.projetointegrador.manutencao.service;

import br.com.projetointegrador.manutencao.dto.ComputadorRequest;
import br.com.projetointegrador.manutencao.dto.ComputadorResponse;
import br.com.projetointegrador.manutencao.exception.RegraDeNegocioException;
import br.com.projetointegrador.manutencao.exception.RecursoNaoEncontradoException;
import br.com.projetointegrador.manutencao.model.Computador;
import br.com.projetointegrador.manutencao.model.ImagemComputador;
import br.com.projetointegrador.manutencao.repository.ComputadorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class ComputadorService {
    private final ComputadorRepository repository;
    private final ImagemBuscaService imagemBuscaService;

    public ComputadorService(ComputadorRepository repository, ImagemBuscaService imagemBuscaService) {
        this.repository = repository;
        this.imagemBuscaService = imagemBuscaService;
    }

    @Transactional(readOnly = true)
    public List<ComputadorResponse> listar(String busca) {
        List<Computador> computadores = busca == null || busca.isBlank()
                ? repository.findAll().stream().sorted((a, b) -> a.getPatrimonio().compareToIgnoreCase(b.getPatrimonio())).toList()
                : repository.findByPatrimonioContainingIgnoreCaseOrMarcaContainingIgnoreCaseOrModeloContainingIgnoreCaseOrNumeroSerieContainingIgnoreCaseOrLocalizacaoContainingIgnoreCaseOrderByPatrimonioAsc(
                        busca.trim(), busca.trim(), busca.trim(), busca.trim(), busca.trim());
        return computadores.stream().map(ComputadorResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ComputadorResponse buscar(Long id) {
        return ComputadorResponse.from(obter(id));
    }

    public ComputadorResponse criar(ComputadorRequest request) {
        String patrimonio = normalizarPatrimonio(request.patrimonio());
        if (repository.existsByPatrimonioIgnoreCase(patrimonio)) {
            throw new RegraDeNegocioException("Já existe um computador com o patrimônio " + patrimonio + ".");
        }
        Computador computador = new Computador(patrimonio, request.marca().trim(),
                request.modelo().trim(), request.numeroSerie().trim(), request.localizacao().trim());
        atualizarImagem(computador, request);
        return ComputadorResponse.from(repository.save(computador));
    }

    public ComputadorResponse atualizar(Long id, ComputadorRequest request) {
        Computador computador = obter(id);
        String patrimonio = normalizarPatrimonio(request.patrimonio());
        if (repository.existsByPatrimonioIgnoreCaseAndIdNot(patrimonio, id)) {
            throw new RegraDeNegocioException("Já existe um computador com o patrimônio " + patrimonio + ".");
        }
        computador.setPatrimonio(patrimonio);
        computador.setMarca(request.marca().trim());
        computador.setModelo(request.modelo().trim());
        computador.setNumeroSerie(request.numeroSerie().trim());
        computador.setLocalizacao(request.localizacao().trim());
        atualizarImagem(computador, request);
        return ComputadorResponse.from(repository.save(computador));
    }

    public Computador obter(Long id) {
        return repository.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Computador não encontrado: " + id));
    }

    private String normalizarPatrimonio(String patrimonio) {
        return patrimonio.trim().toUpperCase(Locale.ROOT);
    }

    private void atualizarImagem(Computador computador, ComputadorRequest request) {
        if (Boolean.TRUE.equals(request.imagemPadrao())) {
            computador.setImagem(null);
            return;
        }
        String selectedId = request.imagemId();
        if (selectedId == null || selectedId.isBlank()) return;
        if (computador.getImagem() != null && selectedId.equals(computador.getImagem().getId())) return;
        var image = imagemBuscaService.selecionar(selectedId, request.marca(), request.modelo());
        image.ifPresent(selectedImage -> computador.setImagem(new ImagemComputador(selectedImage)));
    }
}
