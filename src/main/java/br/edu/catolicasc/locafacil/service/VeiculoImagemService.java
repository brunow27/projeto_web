package br.edu.catolicasc.locafacil.service;

import br.edu.catolicasc.locafacil.dto.VeiculoResponse;
import br.edu.catolicasc.locafacil.entity.Veiculo;
import br.edu.catolicasc.locafacil.exception.RecursoNaoEncontradoException;
import br.edu.catolicasc.locafacil.exception.RegraNegocioException;
import br.edu.catolicasc.locafacil.repository.VeiculoRepository;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * Fotos dos veículos. O arquivo fica em disco (pasta configurada em locafacil.uploads)
 * e o veículo guarda só o nome do arquivo, gerado pelo sistema.
 */
@Service
@Transactional(readOnly = true)
public class VeiculoImagemService {

    /** Tipos aceitos e a extensão usada no arquivo salvo. */
    static final Map<String, String> TIPOS = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp",
            "image/gif", "gif");

    private static final Map<String, String> TIPO_POR_EXTENSAO = Map.of(
            "jpg", "image/jpeg",
            "png", "image/png",
            "webp", "image/webp",
            "gif", "image/gif");

    private final VeiculoRepository veiculos;
    private final Path pasta;

    public VeiculoImagemService(VeiculoRepository veiculos,
                                @Value("${locafacil.uploads:uploads}") String pastaUploads) {
        this.veiculos = veiculos;
        this.pasta = Path.of(pastaUploads, "veiculos").toAbsolutePath().normalize();
    }

    @Transactional
    public VeiculoResponse salvar(Long veiculoId, MultipartFile arquivo) {
        Veiculo veiculo = obter(veiculoId);
        if (arquivo == null || arquivo.isEmpty()) {
            throw new RegraNegocioException("Envie um arquivo de imagem");
        }
        String extensao = TIPOS.get(arquivo.getContentType());
        if (extensao == null) {
            throw new RegraNegocioException("Formato de imagem não suportado. Use JPG, PNG, WEBP ou GIF");
        }
        String nome = veiculoId + "-" + System.currentTimeMillis() + "." + extensao;
        try (InputStream entrada = arquivo.getInputStream()) {
            Files.createDirectories(pasta);
            Files.copy(entrada, pasta.resolve(nome), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível salvar a imagem", e);
        }
        apagarArquivo(veiculo.getImagem());
        veiculo.setImagem(nome);
        return VeiculoResponse.de(veiculo);
    }

    /** Arquivo da foto e seu content-type. */
    public ImagemArquivo buscar(Long veiculoId) {
        Veiculo veiculo = obter(veiculoId);
        if (veiculo.getImagem() == null) {
            throw new RecursoNaoEncontradoException("Imagem do veículo", veiculoId);
        }
        Path arquivo = pasta.resolve(veiculo.getImagem());
        if (!Files.exists(arquivo)) {
            throw new RecursoNaoEncontradoException("Imagem do veículo", veiculoId);
        }
        String extensao = veiculo.getImagem().substring(veiculo.getImagem().lastIndexOf('.') + 1);
        return new ImagemArquivo(arquivo, TIPO_POR_EXTENSAO.getOrDefault(extensao, "application/octet-stream"));
    }

    @Transactional
    public void remover(Long veiculoId) {
        Veiculo veiculo = obter(veiculoId);
        apagarArquivo(veiculo.getImagem());
        veiculo.setImagem(null);
    }

    private void apagarArquivo(String nome) {
        if (nome == null) {
            return;
        }
        try {
            Files.deleteIfExists(pasta.resolve(nome));
        } catch (IOException ignorado) {
            // arquivo antigo que não pôde ser apagado não impede a operação
        }
    }

    private Veiculo obter(Long id) {
        return veiculos.findById(id)
                .filter(Veiculo::isAtivo)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Veículo", id));
    }

    public record ImagemArquivo(Path caminho, String tipo) {
    }
}
