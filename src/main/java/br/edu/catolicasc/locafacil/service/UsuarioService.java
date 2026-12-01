package br.edu.catolicasc.locafacil.service;

import br.edu.catolicasc.locafacil.dto.UsuarioRequest;
import br.edu.catolicasc.locafacil.dto.UsuarioResponse;
import br.edu.catolicasc.locafacil.entity.Usuario;
import br.edu.catolicasc.locafacil.exception.ConflitoException;
import br.edu.catolicasc.locafacil.exception.RecursoNaoEncontradoException;
import br.edu.catolicasc.locafacil.repository.UsuarioRepository;
import br.edu.catolicasc.locafacil.repository.ClienteRepository;
import java.util.List;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class UsuarioService {
    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;
    private final ClienteRepository clientes;

    public UsuarioService(UsuarioRepository usuarios, PasswordEncoder passwordEncoder, ClienteRepository clientes) {
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
        this.clientes = clientes;
    }

    public List<UsuarioResponse> listar() {
        return usuarios.findAll().stream().map(this::resposta).toList();
    }

    public UsuarioResponse buscar(Long id) {
        return resposta(obter(id));
    }

    @Transactional
    public UsuarioResponse criar(UsuarioRequest request) {
        String email = normalizarEmail(request.email());
        if (usuarios.existsByEmailIgnoreCase(email)) {
            throw new ConflitoException("Já existe um usuário com este e-mail");
        }
        validarSenhaObrigatoria(request.senha());
        if (request.perfil() == br.edu.catolicasc.locafacil.entity.Perfil.CLIENTE) {
            throw new IllegalArgumentException("Contas CLIENTE devem ser criadas pelo cadastro público, junto com os dados de cliente e CNH");
        }
        Usuario usuario = new Usuario();
        usuario.setNome(request.nome().trim());
        usuario.setEmail(email);
        usuario.setSenhaHash(passwordEncoder.encode(request.senha()));
        usuario.setPerfil(request.perfil());
        usuario.setAtivo(true);
        return resposta(usuarios.save(usuario));
    }

    @Transactional
    public UsuarioResponse atualizar(Long id, UsuarioRequest request) {
        Usuario usuario = obter(id);
        String email = normalizarEmail(request.email());
        usuarios.findByEmailIgnoreCase(email)
                .filter(outro -> !outro.getId().equals(id))
                .ifPresent(outro -> { throw new ConflitoException("Já existe um usuário com este e-mail"); });
        usuario.setNome(request.nome().trim());
        usuario.setEmail(email);
        if (request.perfil() == br.edu.catolicasc.locafacil.entity.Perfil.CLIENTE
                && clientes.findByUsuarioId(id).isEmpty()) {
            throw new IllegalArgumentException("Perfil CLIENTE exige cadastro de cliente e CNH vinculados");
        }
        usuario.setPerfil(request.perfil());
        if (request.senha() != null && !request.senha().isBlank()) {
            validarSenhaObrigatoria(request.senha());
            usuario.setSenhaHash(passwordEncoder.encode(request.senha()));
        }
        return resposta(usuario);
    }

    @Transactional
    public UsuarioResponse alterarStatus(Long id, boolean ativo) {
        Usuario usuario = obter(id);
        usuario.setAtivo(ativo);
        return resposta(usuario);
    }

    @Transactional
    public void remover(Long id) {
        Usuario usuario = obter(id);
        usuario.setAtivo(false);
    }

    private UsuarioResponse resposta(Usuario usuario) {
        String nome = usuario.getNome();
        if (nome == null || nome.isBlank()) {
            nome = clientes.findByUsuarioId(usuario.getId())
                    .map(cliente -> cliente.getNome())
                    .orElse(null);
        }
        return UsuarioResponse.de(usuario, nome);
    }

    private Usuario obter(Long id) {
        return usuarios.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Usuário", id));
    }

    private static void validarSenhaObrigatoria(String senha) {
        if (senha == null || senha.length() < 8 || senha.length() > 72) {
            throw new IllegalArgumentException("A senha deve ter entre 8 e 72 caracteres");
        }
    }

    private static String normalizarEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
