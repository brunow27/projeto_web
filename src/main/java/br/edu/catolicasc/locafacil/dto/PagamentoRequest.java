package br.edu.catolicasc.locafacil.dto;

import br.edu.catolicasc.locafacil.entity.FormaPagamento;
import br.edu.catolicasc.locafacil.entity.TipoPagamento;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record PagamentoRequest(
        @NotNull @DecimalMin(value = "0.00", inclusive = false) BigDecimal valor,
        @NotNull FormaPagamento forma,
        @NotNull TipoPagamento tipo) {
}
