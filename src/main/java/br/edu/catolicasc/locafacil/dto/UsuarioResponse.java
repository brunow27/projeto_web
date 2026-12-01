package br.edu.catolicasc.locafacil.dto;

import br.edu.catolicasc.locafacil.entity.Usuario;

public record UsuarioResponse(Long id, String email, String perfil, boolean ativo) {
    public static UsuarioResponse de(Usuario usuario) {
        return new UsuarioResponse(usuario.getId(), usuario.getEmail(),
                usuario.getPerfil().name(), usuario.isAtivo());
    }
}
