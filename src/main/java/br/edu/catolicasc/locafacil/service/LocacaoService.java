package br.edu.catolicasc.locafacil.service;

import br.edu.catolicasc.locafacil.dto.*;
import br.edu.catolicasc.locafacil.entity.*;
import br.edu.catolicasc.locafacil.exception.ConflitoException;
import br.edu.catolicasc.locafacil.exception.RecursoNaoEncontradoException;
import br.edu.catolicasc.locafacil.exception.RegraNegocioException;
import br.edu.catolicasc.locafacil.repository.*;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class LocacaoService {
    private final LocacaoRepository locacoes;
    private final ClienteRepository clientes;
    private final VeiculoRepository veiculos;
    private final FilialRepository filiais;
    private final OpcionalRepository opcionais;
    private final ManutencaoRepository manutencoes;
    private final UsuarioRepository usuarios;

    public LocacaoService(LocacaoRepository locacoes, ClienteRepository clientes, VeiculoRepository veiculos,
            FilialRepository filiais, OpcionalRepository opcionais, ManutencaoRepository manutencoes,
            UsuarioRepository usuarios) {
        this.locacoes = locacoes;
        this.clientes = clientes;
        this.veiculos = veiculos;
        this.filiais = filiais;
        this.opcionais = opcionais;
        this.manutencoes = manutencoes;
        this.usuarios = usuarios;
    }

    public Page<LocacaoResponse> listar(String email, boolean equipe, Long clienteId, Long veiculoId,
                                         Long filialId, StatusLocacao status, Pageable pageable) {
        Long filtroCliente = equipe ? clienteId : clienteDoUsuario(email).getId();
        return locacoes.pesquisar(filtroCliente, veiculoId, filialId, status, pageable)
                .map(LocacaoResponse::de);
    }

    public LocacaoResponse buscar(Long id, String email, boolean equipe) {
        Locacao locacao = detalhada(id);
        validarAcesso(locacao, email, equipe);
        return LocacaoResponse.de(locacao);
    }

    @Transactional
    public LocacaoResponse criar(LocacaoRequest request, String email, boolean equipe) {
        if (request.devolucaoPrevista() == null || request.retiradaPrevista() == null
                || !request.devolucaoPrevista().isAfter(request.retiradaPrevista())) {
            throw new RegraNegocioException("A devolução deve ser posterior à retirada");
        }
        if (equipe && request.clienteId() == null) {
            throw new RegraNegocioException("Selecione o cliente da reserva");
        }
        Cliente cliente = equipe && request.clienteId() != null
                ? clientes.findWithHabilitacaoById(request.clienteId())
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Cliente", request.clienteId()))
                : clienteDoUsuario(email);

        if (!cliente.isAtivo()) throw new RegraNegocioException("Cliente inativo não pode reservar");
        if (!cliente.possuiCnhValidaEm(request.devolucaoPrevista().toLocalDate())) {
            throw new RegraNegocioException("A CNH precisa estar válida até a data prevista de devolução");
        }

        Veiculo veiculo = veiculos.findById(request.veiculoId())
                .filter(Veiculo::isAtivo)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Veículo", request.veiculoId()));
        Filial retirada = filiais.findById(request.filialRetiradaId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Filial", request.filialRetiradaId()));
        Filial devolucao = request.filialDevolucaoId() == null ? retirada
                : filiais.findById(request.filialDevolucaoId())
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Filial", request.filialDevolucaoId()));

        if (locacoes.existeConflito(veiculo.getId(), request.retiradaPrevista(), request.devolucaoPrevista())) {
            throw new ConflitoException("O veículo já possui reserva ou locação nesse período");
        }
        if (manutencoes.existeSobreposicao(veiculo.getId(), request.retiradaPrevista().toLocalDate(),
                request.devolucaoPrevista().toLocalDate())) {
            throw new ConflitoException("O veículo possui manutenção nesse período");
        }

        Locacao locacao = new Locacao();
        locacao.setCliente(cliente);
        locacao.setVeiculo(veiculo);
        locacao.setFilialRetirada(retirada);
        locacao.setFilialDevolucao(devolucao);
        locacao.setRetiradaPrevista(request.retiradaPrevista());
        locacao.setDevolucaoPrevista(request.devolucaoPrevista());

        if (request.opcionais() != null) {
            for (LocacaoOpcionalRequest item : request.opcionais()) {
                Opcional opcional = opcionais.findById(item.opcionalId())
                        .orElseThrow(() -> new RecursoNaoEncontradoException("Opcional", item.opcionalId()));
                if (item.quantidade() < 1) throw new RegraNegocioException("Quantidade de opcional deve ser maior que zero");
                locacao.adicionarOpcional(opcional, item.quantidade());
            }
        }
        locacao.setValorTotal(locacao.calcularValorPrevisto());
        return LocacaoResponse.de(locacoes.save(locacao));
    }

    @Transactional
    public LocacaoResponse retirada(Long id, RetiradaRequest request) {
        Locacao l = detalhada(id);
        try {
            l.registrarRetirada(request.kmInicial());
        } catch (IllegalStateException | IllegalArgumentException ex) {
            throw new RegraNegocioException(ex.getMessage());
        }
        return LocacaoResponse.de(l);
    }

    @Transactional
    public LocacaoResponse devolucao(Long id, DevolucaoRequest request) {
        Locacao l = detalhada(id);
        if (request.filialDevolucaoId() != null) {
            Filial filial = filiais.findById(request.filialDevolucaoId())
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Filial", request.filialDevolucaoId()));
            l.setFilialDevolucao(filial);
        }
        try {
            l.registrarDevolucao(request.kmFinal());
        } catch (IllegalStateException | IllegalArgumentException ex) {
            throw new RegraNegocioException(ex.getMessage());
        }
        return LocacaoResponse.de(l);
    }

    @Transactional
    public LocacaoResponse cancelar(Long id, String motivo, String email, boolean equipe) {
        Locacao l = detalhada(id);
        validarAcesso(l, email, equipe);
        try {
            l.cancelar(motivo);
        } catch (IllegalStateException ex) {
            throw new RegraNegocioException(ex.getMessage());
        }
        return LocacaoResponse.de(l);
    }

    public List<LocacaoResponse> porCliente(Long clienteId, String email, boolean equipe) {
        clientes.findById(clienteId).orElseThrow(() -> new RecursoNaoEncontradoException("Cliente", clienteId));
        if (!equipe && !clienteDoUsuario(email).getId().equals(clienteId)) {
            throw new org.springframework.security.access.AccessDeniedException("Você só pode consultar suas próprias locações");
        }
        return locacoes.findByClienteIdOrderByRetiradaPrevistaDesc(clienteId).stream()
                .map(LocacaoResponse::de).toList();
    }

    public List<LocacaoResponse> porVeiculo(Long veiculoId) {
        veiculos.findById(veiculoId).orElseThrow(() -> new RecursoNaoEncontradoException("Veículo", veiculoId));
        return locacoes.findByVeiculoIdOrderByRetiradaPrevistaDesc(veiculoId).stream()
                .map(LocacaoResponse::de).toList();
    }

    public Cliente clienteDoUsuario(String email) {
        Usuario usuario = usuarios.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário", email));
        return clientes.findByUsuarioId(usuario.getId())
                .orElseThrow(() -> new RegraNegocioException("Usuário não possui cadastro de cliente"));
    }

    private Locacao detalhada(Long id) {
        return locacoes.findDetalhadaById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Locação", id));
    }

    private void validarAcesso(Locacao locacao, String email, boolean equipe) {
        if (!equipe && !locacao.getCliente().getId().equals(clienteDoUsuario(email).getId())) {
            throw new org.springframework.security.access.AccessDeniedException("Você só pode acessar suas próprias locações");
        }
    }
}
