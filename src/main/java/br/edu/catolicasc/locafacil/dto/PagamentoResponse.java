package br.edu.catolicasc.locafacil.dto;

import br.edu.catolicasc.locafacil.entity.Pagamento;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PagamentoResponse(Long id, Long locacaoId, BigDecimal valor,
                                LocalDateTime dataPagamento, String forma, String tipo) {
    public static PagamentoResponse de(Pagamento p) {
        return new PagamentoResponse(p.getId(), p.getLocacao().getId(), p.getValor(),
                p.getDataPagamento(), p.getForma().name(), p.getTipo().name());
    }
}
