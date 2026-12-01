package br.edu.catolicasc.locafacil.service;

import br.edu.catolicasc.locafacil.dto.PagamentoRequest;
import br.edu.catolicasc.locafacil.dto.PagamentoResponse;
import br.edu.catolicasc.locafacil.entity.Locacao;
import br.edu.catolicasc.locafacil.entity.Pagamento;
import br.edu.catolicasc.locafacil.entity.StatusLocacao;
import br.edu.catolicasc.locafacil.exception.RecursoNaoEncontradoException;
import br.edu.catolicasc.locafacil.exception.RegraNegocioException;
import br.edu.catolicasc.locafacil.repository.LocacaoRepository;
import br.edu.catolicasc.locafacil.repository.PagamentoRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PagamentoService {
    private final PagamentoRepository pagamentos;
    private final LocacaoRepository locacoes;

    public PagamentoService(PagamentoRepository pagamentos, LocacaoRepository locacoes) {
        this.pagamentos = pagamentos;
        this.locacoes = locacoes;
    }

    public List<PagamentoResponse> listar(Long locacaoId) {
        if (!locacoes.existsById(locacaoId)) throw new RecursoNaoEncontradoException("Locação", locacaoId);
        return pagamentos.findByLocacaoIdOrderByDataPagamentoAsc(locacaoId).stream()
                .map(PagamentoResponse::de).toList();
    }

    @Transactional
    public PagamentoResponse registrar(Long locacaoId, PagamentoRequest request) {
        Locacao locacao = locacoes.findDetalhadaById(locacaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Locação", locacaoId));
        if (locacao.getStatus() == StatusLocacao.CANCELADA) {
            throw new RegraNegocioException("Não é possível registrar pagamento em uma locação cancelada");
        }
        BigDecimal total = locacao.getValorTotal() == null ? BigDecimal.ZERO : locacao.getValorTotal();
        BigDecimal jaPago = pagamentos.somarPorLocacao(locacaoId);
        BigDecimal saldo = total.subtract(jaPago);
        if (request.valor().compareTo(saldo) > 0) {
            throw new RegraNegocioException("O pagamento excede o saldo devedor de R$ " + saldo);
        }
        Pagamento pagamento = new Pagamento();
        pagamento.setLocacao(locacao);
        pagamento.setValor(request.valor());
        pagamento.setForma(request.forma());
        pagamento.setTipo(request.tipo());
        return PagamentoResponse.de(pagamentos.save(pagamento));
    }
}
