package br.edu.catolicasc.locafacil.dto;

import br.edu.catolicasc.locafacil.entity.Locacao;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record LocacaoResponse(
        Long id, Long clienteId, String clienteNome,
        Long veiculoId, String veiculoDescricao, String placa,
        Long filialRetiradaId, String filialRetirada,
        Long filialDevolucaoId, String filialDevolucao,
        LocalDateTime retiradaPrevista, LocalDateTime devolucaoPrevista,
        LocalDateTime retiradaReal, LocalDateTime devolucaoReal,
        Integer kmInicial, Integer kmFinal, String status,
        BigDecimal valorTotal, String motivoCancelamento) {

    public static LocacaoResponse de(Locacao l) {
        String veiculo = l.getVeiculo().getMarca() + " " + l.getVeiculo().getModelo();
        return new LocacaoResponse(l.getId(), l.getCliente().getId(), l.getCliente().getNome(),
                l.getVeiculo().getId(), veiculo, l.getVeiculo().getPlaca(),
                l.getFilialRetirada().getId(), l.getFilialRetirada().getNome(),
                l.getFilialDevolucao() == null ? null : l.getFilialDevolucao().getId(),
                l.getFilialDevolucao() == null ? null : l.getFilialDevolucao().getNome(),
                l.getRetiradaPrevista(), l.getDevolucaoPrevista(), l.getRetiradaReal(),
                l.getDevolucaoReal(), l.getKmInicial(), l.getKmFinal(), l.getStatus().name(),
                l.getValorTotal(), l.getMotivoCancelamento());
    }
}
