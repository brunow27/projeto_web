package br.edu.catolicasc.locafacil.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import br.edu.catolicasc.locafacil.dto.VeiculoResponse;
import br.edu.catolicasc.locafacil.entity.Categoria;
import br.edu.catolicasc.locafacil.entity.Filial;
import br.edu.catolicasc.locafacil.entity.Veiculo;
import br.edu.catolicasc.locafacil.exception.RecursoNaoEncontradoException;
import br.edu.catolicasc.locafacil.exception.RegraNegocioException;
import br.edu.catolicasc.locafacil.repository.VeiculoRepository;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class VeiculoImagemServiceTest {

    @Mock VeiculoRepository veiculos;
    @TempDir Path pasta;
    VeiculoImagemService service;
    Veiculo veiculo;

    @BeforeEach
    void preparar() {
        service = new VeiculoImagemService(veiculos, pasta.toString());
        veiculo = new Veiculo();
        ReflectionTestUtils.setField(veiculo, "id", 7L);
        veiculo.setPlaca("ABC1D23");
        Categoria c = new Categoria();
        c.setNome("SUV");
        c.setValorDiaria(new BigDecimal("200.00"));
        veiculo.setCategoria(c);
        Filial f = new Filial();
        f.setNome("Centro");
        veiculo.setFilial(f);
        when(veiculos.findById(7L)).thenReturn(Optional.of(veiculo));
    }

    @Test
    void salvar_gravaArquivoEDevolveUrl() throws Exception {
        VeiculoResponse resposta = service.salvar(7L,
                new MockMultipartFile("arquivo", "carro.png", "image/png", new byte[] {1, 2, 3}));

        assertThat(veiculo.getImagem()).startsWith("7-").endsWith(".png");
        assertThat(resposta.imagemUrl()).startsWith("/veiculos/7/imagem");
        Path salvo = pasta.resolve("veiculos").resolve(veiculo.getImagem());
        assertThat(Files.readAllBytes(salvo)).containsExactly(1, 2, 3);
        assertThat(service.buscar(7L).tipo()).isEqualTo("image/png");
    }

    @Test
    void salvar_comTipoNaoSuportado_lancaRegraNegocio() {
        assertThatThrownBy(() -> service.salvar(7L,
                new MockMultipartFile("arquivo", "x.pdf", "application/pdf", new byte[] {1})))
                .isInstanceOf(RegraNegocioException.class);
        assertThat(veiculo.getImagem()).isNull();
    }

    @Test
    void remover_apagaArquivoELimpaCampo() {
        service.salvar(7L, new MockMultipartFile("arquivo", "c.jpg", "image/jpeg", new byte[] {9}));
        Path salvo = pasta.resolve("veiculos").resolve(veiculo.getImagem());

        service.remover(7L);

        assertThat(veiculo.getImagem()).isNull();
        assertThat(Files.exists(salvo)).isFalse();
        assertThatThrownBy(() -> service.buscar(7L)).isInstanceOf(RecursoNaoEncontradoException.class);
    }
}
