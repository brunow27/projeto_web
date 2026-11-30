package br.edu.catolicasc.locafacil.service;

import br.edu.catolicasc.locafacil.dto.PaginaResponse;
import br.edu.catolicasc.locafacil.dto.VeiculoRequest;
import br.edu.catolicasc.locafacil.dto.VeiculoResponse;
import br.edu.catolicasc.locafacil.entity.Categoria;
import br.edu.catolicasc.locafacil.entity.Filial;
import br.edu.catolicasc.locafacil.entity.StatusVeiculo;
import br.edu.catolicasc.locafacil.entity.Veiculo;
import br.edu.catolicasc.locafacil.exception.ConflitoException;
import br.edu.catolicasc.locafacil.exception.RecursoNaoEncontradoException;
import br.edu.catolicasc.locafacil.exception.RegraNegocioException;
import br.edu.catolicasc.locafacil.repository.CategoriaRepository;
import br.edu.catolicasc.locafacil.repository.FilialRepository;
import br.edu.catolicasc.locafacil.repository.LocacaoRepository;
import br.edu.catolicasc.locafacil.repository.VeiculoRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Regras de negócio da frota (RF06) e consulta de disponibilidade (RF07). */
@Service
@Transactional(readOnly = true)
public class VeiculoService {

    private final VeiculoRepository veiculos;
    private final CategoriaRepository categorias;
    private final FilialRepository filiais;
    private final LocacaoRepository locacoes;

    public VeiculoService(VeiculoRepository veiculos, CategoriaRepository categorias, FilialRepository filiais,
                          LocacaoRepository locacoes) {
        this.veiculos = veiculos;
        this.categorias = categorias;
        this.filiais = filiais;
        this.locacoes = locacoes;
    }

    public PaginaResponse<VeiculoResponse> listar(Pageable pageable) {
        return PaginaResponse.de(veiculos.findByAtivoTrue(pageable).map(VeiculoResponse::de));
    }

    public VeiculoResponse buscar(Long id) {
        return VeiculoResponse.de(obter(id));
    }

    @Transactional
    public VeiculoResponse criar(VeiculoRequest dados) {
        validarStatus(dados.status());
        String placa = normalizarPlaca(dados.placa());
        validarPlacaUnica(placa, null);
        Veiculo veiculo = new Veiculo();
        preencher(veiculo, dados, placa);
        veiculo.setStatus(dados.status() != null ? dados.status() : StatusVeiculo.DISPONIVEL);
        return VeiculoResponse.de(veiculos.save(veiculo));
    }

    @Transactional
    public VeiculoResponse atualizar(Long id, VeiculoRequest dados) {
        Veiculo veiculo = obter(id);
        validarStatus(dados.status());
        String placa = normalizarPlaca(dados.placa());
        validarPlacaUnica(placa, id);
        preencher(veiculo, dados, placa);
        if (dados.status() != null && veiculo.getStatus() != StatusVeiculo.ALUGADO) {
            veiculo.setStatus(dados.status());
        }
        return VeiculoResponse.de(veiculo);
    }

    /** Exclusão lógica (RNF12): bloqueada enquanto houver locação reservada ou ativa. */
    @Transactional
    public void remover(Long id) {
        Veiculo veiculo = obter(id);
        if (locacoes.existsByVeiculoIdAndStatusIn(id, LocacaoRepository.STATUS_OCUPANTES)) {
            throw new ConflitoException("Veículo possui locação reservada ou em andamento");
        }
        veiculo.setAtivo(false);
    }

    /** RF07: veículos livres no período, com filtros opcionais. */
    public PaginaResponse<VeiculoResponse> disponiveis(LocalDateTime inicio, LocalDateTime fim, Long filialId,
                                                       Long categoriaId, BigDecimal precoMin, BigDecimal precoMax,
                                                       Pageable pageable) {
        if (!fim.isAfter(inicio)) {
            throw new RegraNegocioException("A data final deve ser posterior à data inicial");
        }
        return PaginaResponse.de(veiculos.buscarDisponiveis(inicio, fim, filialId, categoriaId, precoMin, precoMax,
                pageable).map(VeiculoResponse::de));
    }

    private Veiculo obter(Long id) {
        return veiculos.findById(id)
                .filter(Veiculo::isAtivo)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Veículo", id));
    }

    /** ALUGADO só é atribuído pela retirada de uma locação (RF10). */
    private static void validarStatus(StatusVeiculo status) {
        if (status == StatusVeiculo.ALUGADO) {
            throw new RegraNegocioException("O status ALUGADO é definido apenas pela retirada da locação");
        }
    }

    private static String normalizarPlaca(String placa) {
        return placa == null ? null : placa.trim().replace("-", "").toUpperCase();
    }

    private void validarPlacaUnica(String placa, Long idIgnorado) {
        veiculos.findByPlacaIgnoreCase(placa)
                .filter(outro -> idIgnorado == null || !Objects.equals(outro.getId(), idIgnorado))
                .ifPresent(outro -> {
                    throw new ConflitoException("Já existe um veículo com a placa " + placa);
                });
    }

    private void preencher(Veiculo veiculo, VeiculoRequest dados, String placa) {
        Categoria categoria = categorias.findById(dados.categoriaId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Categoria", dados.categoriaId()));
        Filial filial = filiais.findById(dados.filialId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Filial", dados.filialId()));
        veiculo.setPlaca(placa);
        veiculo.setMarca(dados.marca());
        veiculo.setModelo(dados.modelo());
        veiculo.setAno(dados.ano());
        veiculo.setQuilometragem(dados.quilometragem());
        veiculo.setCategoria(categoria);
        veiculo.setFilial(filial);
    }
}
