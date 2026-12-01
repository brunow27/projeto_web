package br.edu.catolicasc.locafacil.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.List;

public record LocacaoRequest(
        Long clienteId,
        @NotNull Long veiculoId,
        @NotNull Long filialRetiradaId,
        Long filialDevolucaoId,
        @NotNull LocalDateTime retiradaPrevista,
        @NotNull LocalDateTime devolucaoPrevista,
        List<@Valid LocacaoOpcionalRequest> opcionais) {
}
