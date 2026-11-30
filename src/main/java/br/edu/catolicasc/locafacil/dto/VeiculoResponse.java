package br.edu.catolicasc.locafacil.dto;

import br.edu.catolicasc.locafacil.entity.StatusVeiculo;
import br.edu.catolicasc.locafacil.entity.Veiculo;

/** "imagemUrl" é o caminho relativo da foto (GET /veiculos/{id}/imagem) ou null se o veículo não tem foto. */
public record VeiculoResponse(Long id, String placa, String marca, String modelo, int ano, int quilometragem,
                              StatusVeiculo status, boolean ativo, CategoriaResponse categoria, FilialResponse filial,
                              String imagemUrl) {

    public static VeiculoResponse de(Veiculo v) {
        String imagemUrl = v.getImagem() == null ? null
                : "/veiculos/" + v.getId() + "/imagem?v=" + v.getImagem();
        return new VeiculoResponse(v.getId(), v.getPlaca(), v.getMarca(), v.getModelo(), v.getAno(),
                v.getQuilometragem(), v.getStatus(), v.isAtivo(),
                CategoriaResponse.de(v.getCategoria()), FilialResponse.de(v.getFilial()), imagemUrl);
    }
}
