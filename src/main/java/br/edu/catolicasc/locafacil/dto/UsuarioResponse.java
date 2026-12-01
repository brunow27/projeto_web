package br.edu.catolicasc.locafacil.dto;

import br.edu.catolicasc.locafacil.entity.Usuario;

public record UsuarioResponse(Long id, String nome, String email, String perfil, boolean ativo) {

    public static UsuarioResponse de(Usuario usuario) {
        return de(usuario, usuario.getNome());
    }

    public static UsuarioResponse de(Usuario usuario, String nomeExibicao) {
        String nome = nomeExibicao;
        if (nome == null || nome.isBlank()) {
            nome = usuario.getEmail().substring(0, usuario.getEmail().indexOf('@'));
        }
        return new UsuarioResponse(usuario.getId(), nome, usuario.getEmail(),
                usuario.getPerfil().name(), usuario.isAtivo());
    }
}
