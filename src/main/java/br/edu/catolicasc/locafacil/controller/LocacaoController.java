package br.edu.catolicasc.locafacil.controller;

import br.edu.catolicasc.locafacil.dto.*;
import br.edu.catolicasc.locafacil.entity.Perfil;
import br.edu.catolicasc.locafacil.entity.StatusLocacao;
import br.edu.catolicasc.locafacil.service.LocacaoService;
import br.edu.catolicasc.locafacil.service.PagamentoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/locacoes")
@Tag(name = "Locações e pagamentos", description = "Reservas, retirada, devolução, cancelamento e pagamentos")
public class LocacaoController {
    private final LocacaoService locacoes;
    private final PagamentoService pagamentos;

    public LocacaoController(LocacaoService locacoes, PagamentoService pagamentos) {
        this.locacoes = locacoes;
        this.pagamentos = pagamentos;
    }

    @GetMapping
    @Operation(summary = "Lista locações; clientes visualizam somente as próprias")
    public PaginaResponse<LocacaoResponse> listar(Authentication auth,
            @RequestParam(required = false) Long clienteId,
            @RequestParam(required = false) Long veiculoId,
            @RequestParam(required = false) Long filialId,
            @RequestParam(required = false) StatusLocacao status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var conteudo = locacoes.listar(auth.getName(), equipe(auth), clienteId, veiculoId, filialId, status,
                PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100),
                        Sort.by(Sort.Direction.DESC, "retiradaPrevista")));
        return PaginaResponse.de(conteudo);
    }

    @GetMapping("/{id}")
    public LocacaoResponse buscar(@PathVariable Long id, Authentication auth) {
        return locacoes.buscar(id, auth.getName(), equipe(auth));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LocacaoResponse criar(@Valid @RequestBody LocacaoRequest request, Authentication auth) {
        return locacoes.criar(request, auth.getName(), equipe(auth));
    }

    @PatchMapping("/{id}/retirada")
    public LocacaoResponse retirada(@PathVariable Long id, @Valid @RequestBody RetiradaRequest request) {
        return locacoes.retirada(id, request);
    }

    @PatchMapping("/{id}/devolucao")
    public LocacaoResponse devolucao(@PathVariable Long id, @Valid @RequestBody DevolucaoRequest request) {
        return locacoes.devolucao(id, request);
    }

    @PatchMapping("/{id}/cancelamento")
    public LocacaoResponse cancelar(@PathVariable Long id, @Valid @RequestBody CancelamentoRequest request,
                                    Authentication auth) {
        return locacoes.cancelar(id, request.motivo(), auth.getName(), equipe(auth));
    }

    @GetMapping("/cliente/{clienteId}")
    public List<LocacaoResponse> porCliente(@PathVariable Long clienteId, Authentication auth) {
        return locacoes.porCliente(clienteId, auth.getName(), equipe(auth));
    }

    @GetMapping("/veiculo/{veiculoId}/historico")
    public List<LocacaoResponse> porVeiculo(@PathVariable Long veiculoId, Authentication auth) {
        if (!equipe(auth)) throw new org.springframework.security.access.AccessDeniedException("Acesso restrito à equipe");
        return locacoes.porVeiculo(veiculoId);
    }

    @GetMapping("/{id}/pagamentos")
    public List<PagamentoResponse> pagamentos(@PathVariable Long id, Authentication auth) {
        locacoes.buscar(id, auth.getName(), equipe(auth));
        return pagamentos.listar(id);
    }

    @PostMapping("/{id}/pagamentos")
    @ResponseStatus(HttpStatus.CREATED)
    public PagamentoResponse registrarPagamento(@PathVariable Long id,
            @Valid @RequestBody PagamentoRequest request) {
        return pagamentos.registrar(id, request);
    }

    private static boolean equipe(Authentication auth) {
        return auth.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                .anyMatch(a -> a.equals("ROLE_ADMIN") || a.equals("ROLE_ATENDENTE"));
    }
}
