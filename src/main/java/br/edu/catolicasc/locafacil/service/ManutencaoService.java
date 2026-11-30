package br.edu.catolicasc.locafacil.service;

import br.edu.catolicasc.locafacil.dto.ManutencaoRequest;
import br.edu.catolicasc.locafacil.dto.ManutencaoResponse;
import br.edu.catolicasc.locafacil.dto.PaginaResponse;
import br.edu.catolicasc.locafacil.entity.Manutencao;
import br.edu.catolicasc.locafacil.entity.Veiculo;
import br.edu.catolicasc.locafacil.exception.ConflitoException;
import br.edu.catolicasc.locafacil.exception.RecursoNaoEncontradoException;
import br.edu.catolicasc.locafacil.exception.RegraNegocioException;
import br.edu.catolicasc.locafacil.repository.LocacaoRepository;
import br.edu.catolicasc.locafacil.repository.ManutencaoRepository;
import br.edu.catolicasc.locafacil.repository.VeiculoRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Manutenções (RF14): o veículo fica indisponível no período (RN01). */
@Service
@Transactional(readOnly = true)
public class ManutencaoService {

    private final ManutencaoRepository manutencoes;
    private final VeiculoRepository veiculos;
    private final LocacaoRepository locacoes;

    public ManutencaoService(ManutencaoRepository manutencoes, VeiculoRepository veiculos,
                             LocacaoRepository locacoes) {
        this.manutencoes = manutencoes;
        this.veiculos = veiculos;
        this.locacoes = locacoes;
    }

    public PaginaResponse<ManutencaoResponse> listar(Long veiculoId, Pageable pageable) {
        var pagina = veiculoId == null ? manutencoes.findAll(pageable) : manutencoes.findByVeiculoId(veiculoId, pageable);
        return PaginaResponse.de(pagina.map(ManutencaoResponse::de));
    }

    public ManutencaoResponse buscar(Long id) {
        return ManutencaoResponse.de(obter(id));
    }

    @Transactional
    public ManutencaoResponse criar(ManutencaoRequest dados) {
        Veiculo veiculo = obterVeiculo(dados.veiculoId());
        validarPeriodo(veiculo, dados, null);
        Manutencao manutencao = new Manutencao();
        preencher(manutencao, veiculo, dados);
        return ManutencaoResponse.de(manutencoes.save(manutencao));
    }

    @Transactional
    public ManutencaoResponse atualizar(Long id, ManutencaoRequest dados) {
        Manutencao manutencao = obter(id);
        Veiculo veiculo = obterVeiculo(dados.veiculoId());
        validarPeriodo(veiculo, dados, manutencao);
        preencher(manutencao, veiculo, dados);
        return ManutencaoResponse.de(manutencao);
    }

    @Transactional
    public void remover(Long id) {
        manutencoes.delete(obter(id));
    }

    private void validarPeriodo(Veiculo veiculo, ManutencaoRequest dados, Manutencao atual) {
        if (dados.dataFim().isBefore(dados.dataInicio())) {
            throw new RegraNegocioException("A data final não pode ser anterior à data inicial");
        }
        Long veiculoId = dados.veiculoId();
        if (locacoes.existeConflito(veiculoId, dados.dataInicio().atStartOfDay(),
                dados.dataFim().plusDays(1).atStartOfDay())) {
            throw new ConflitoException("O veículo possui locação no período informado");
        }
        boolean sobrepoeOutra = manutencoes.findByVeiculoIdOrderByDataInicioDesc(veiculoId).stream()
                .filter(m -> atual == null || !m.getId().equals(atual.getId()))
                .anyMatch(m -> m.sobrepoe(dados.dataInicio(), dados.dataFim()));
        if (sobrepoeOutra) {
            throw new ConflitoException("O veículo já possui manutenção no período informado");
        }
    }

    private Manutencao obter(Long id) {
        return manutencoes.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Manutenção", id));
    }

    private Veiculo obterVeiculo(Long id) {
        return veiculos.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Veículo", id));
    }

    private static void preencher(Manutencao manutencao, Veiculo veiculo, ManutencaoRequest dados) {
        manutencao.setVeiculo(veiculo);
        manutencao.setTipo(dados.tipo());
        manutencao.setDataInicio(dados.dataInicio());
        manutencao.setDataFim(dados.dataFim());
        manutencao.setCusto(dados.custo());
    }
}
