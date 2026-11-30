package br.edu.catolicasc.locafacil.service;

import br.edu.catolicasc.locafacil.dto.ClienteRequest;
import br.edu.catolicasc.locafacil.dto.ClienteResponse;
import br.edu.catolicasc.locafacil.dto.PaginaResponse;
import br.edu.catolicasc.locafacil.entity.Cliente;
import br.edu.catolicasc.locafacil.entity.Habilitacao;
import br.edu.catolicasc.locafacil.exception.ConflitoException;
import br.edu.catolicasc.locafacil.exception.RecursoNaoEncontradoException;
import br.edu.catolicasc.locafacil.repository.ClienteRepository;
import br.edu.catolicasc.locafacil.repository.HabilitacaoRepository;
import br.edu.catolicasc.locafacil.repository.LocacaoRepository;
import br.edu.catolicasc.locafacil.entity.StatusLocacao;
import java.util.List;
import java.util.Objects;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Cadastro de clientes e habilitação (RF03). Remoção é lógica (RNF12). */
@Service
@Transactional(readOnly = true)
public class ClienteService {

    private final ClienteRepository clientes;
    private final HabilitacaoRepository habilitacoes;
    private final LocacaoRepository locacoes;

    public ClienteService(ClienteRepository clientes, HabilitacaoRepository habilitacoes,
                          LocacaoRepository locacoes) {
        this.clientes = clientes;
        this.habilitacoes = habilitacoes;
        this.locacoes = locacoes;
    }

    public PaginaResponse<ClienteResponse> listar(String nome, Pageable pageable) {
        String filtro = nome == null ? "" : nome.trim();
        return PaginaResponse.de(clientes.findByAtivoTrueAndNomeContainingIgnoreCase(filtro, pageable)
                .map(ClienteResponse::de));
    }

    public ClienteResponse buscar(Long id) {
        return ClienteResponse.de(obter(id));
    }

    @Transactional
    public ClienteResponse criar(ClienteRequest dados) {
        String cpf = somenteDigitos(dados.cpf());
        validarCpfUnico(cpf, null);
        validarCnhUnica(dados.numeroCnh().trim(), null);
        Cliente cliente = new Cliente();
        cliente.setHabilitacao(new Habilitacao());
        preencher(cliente, dados, cpf);
        return ClienteResponse.de(clientes.save(cliente));
    }

    @Transactional
    public ClienteResponse atualizar(Long id, ClienteRequest dados) {
        Cliente cliente = obter(id);
        String cpf = somenteDigitos(dados.cpf());
        validarCpfUnico(cpf, id);
        Long habilitacaoId = cliente.getHabilitacao() != null ? cliente.getHabilitacao().getId() : null;
        validarCnhUnica(dados.numeroCnh().trim(), habilitacaoId);
        if (cliente.getHabilitacao() == null) {
            cliente.setHabilitacao(new Habilitacao());
        }
        preencher(cliente, dados, cpf);
        return ClienteResponse.de(cliente);
    }

    /** Exclusão lógica: bloqueada se o cliente tiver locação reservada ou ativa. */
    @Transactional
    public void remover(Long id) {
        Cliente cliente = obter(id);
        List<StatusLocacao> ocupantes = LocacaoRepository.STATUS_OCUPANTES;
        boolean emAndamento = locacoes.findByClienteId(id).stream()
                .anyMatch(l -> ocupantes.contains(l.getStatus()));
        if (emAndamento) {
            throw new ConflitoException("Cliente possui locação reservada ou em andamento");
        }
        cliente.setAtivo(false);
    }

    private Cliente obter(Long id) {
        return clientes.findWithHabilitacaoById(id)
                .filter(Cliente::isAtivo)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cliente", id));
    }

    private void validarCpfUnico(String cpf, Long idIgnorado) {
        clientes.findByCpf(cpf)
                .filter(outro -> idIgnorado == null || !Objects.equals(outro.getId(), idIgnorado))
                .ifPresent(outro -> {
                    throw new ConflitoException("Já existe um cliente com o CPF informado");
                });
    }

    private void validarCnhUnica(String numeroCnh, Long habilitacaoIgnorada) {
        habilitacoes.findByNumeroCnh(numeroCnh)
                .filter(outra -> habilitacaoIgnorada == null || !Objects.equals(outra.getId(), habilitacaoIgnorada))
                .ifPresent(outra -> {
                    throw new ConflitoException("Já existe um cliente com a CNH informada");
                });
    }

    private static String somenteDigitos(String valor) {
        return valor == null ? null : valor.replaceAll("\\D", "");
    }

    private static void preencher(Cliente cliente, ClienteRequest dados, String cpf) {
        cliente.setNome(dados.nome().trim());
        cliente.setCpf(cpf);
        cliente.setTelefone(dados.telefone());
        cliente.setEndereco(dados.endereco());
        Habilitacao h = cliente.getHabilitacao();
        h.setNumeroCnh(dados.numeroCnh().trim());
        h.setCategoria(dados.categoriaCnh().trim().toUpperCase());
        h.setValidade(dados.validadeCnh());
    }
}
