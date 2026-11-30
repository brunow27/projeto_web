package br.edu.catolicasc.locafacil.dto;

import br.edu.catolicasc.locafacil.entity.Cliente;
import br.edu.catolicasc.locafacil.entity.Habilitacao;
import java.time.LocalDate;

public record ClienteResponse(Long id, String nome, String cpf, String telefone, String endereco, boolean ativo,
                              String numeroCnh, String categoriaCnh, LocalDate validadeCnh, boolean cnhValida) {

    public static ClienteResponse de(Cliente c) {
        Habilitacao h = c.getHabilitacao();
        return new ClienteResponse(c.getId(), c.getNome(), c.getCpf(), c.getTelefone(), c.getEndereco(),
                c.isAtivo(),
                h != null ? h.getNumeroCnh() : null,
                h != null ? h.getCategoria() : null,
                h != null ? h.getValidade() : null,
                c.possuiCnhValida());
    }
}
