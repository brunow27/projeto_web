package br.edu.catolicasc.locafacil.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.edu.catolicasc.locafacil.dto.ClienteRequest;
import br.edu.catolicasc.locafacil.dto.ClienteResponse;
import br.edu.catolicasc.locafacil.entity.Cliente;
import br.edu.catolicasc.locafacil.entity.Habilitacao;
import br.edu.catolicasc.locafacil.entity.Locacao;
import br.edu.catolicasc.locafacil.entity.StatusLocacao;
import br.edu.catolicasc.locafacil.exception.ConflitoException;
import br.edu.catolicasc.locafacil.exception.RecursoNaoEncontradoException;
import br.edu.catolicasc.locafacil.repository.ClienteRepository;
import br.edu.catolicasc.locafacil.repository.HabilitacaoRepository;
import br.edu.catolicasc.locafacil.repository.LocacaoRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ClienteServiceTest {

    @Mock ClienteRepository clientes;
    @Mock HabilitacaoRepository habilitacoes;
    @Mock LocacaoRepository locacoes;
    @InjectMocks ClienteService service;

    @Test
    void criar_normalizaCpfECriaHabilitacao() {
        when(clientes.save(any(Cliente.class))).thenAnswer(i -> i.getArgument(0));

        ClienteResponse resposta = service.criar(request("390.533.447-05"));

        assertThat(resposta.cpf()).isEqualTo("39053344705");
        assertThat(resposta.categoriaCnh()).isEqualTo("B");
        assertThat(resposta.cnhValida()).isTrue();
    }

    @Test
    void criar_comCpfJaCadastrado_lancaConflito() {
        when(clientes.findByCpf("39053344705")).thenReturn(Optional.of(cliente(9L)));

        assertThatThrownBy(() -> service.criar(request("39053344705"))).isInstanceOf(ConflitoException.class);
        verify(clientes, never()).save(any());
    }

    @Test
    void criar_comCnhJaCadastrada_lancaConflito() {
        Habilitacao existente = new Habilitacao();
        ReflectionTestUtils.setField(existente, "id", 5L);
        when(habilitacoes.findByNumeroCnh("04512345678")).thenReturn(Optional.of(existente));

        assertThatThrownBy(() -> service.criar(request("39053344705"))).isInstanceOf(ConflitoException.class);
    }

    @Test
    void buscar_clienteInativo_lancaNaoEncontrado() {
        Cliente c = cliente(1L);
        c.setAtivo(false);
        when(clientes.findWithHabilitacaoById(1L)).thenReturn(Optional.of(c));

        assertThatThrownBy(() -> service.buscar(1L)).isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void remover_semLocacaoEmAndamento_fazExclusaoLogica() {
        Cliente c = cliente(1L);
        when(clientes.findWithHabilitacaoById(1L)).thenReturn(Optional.of(c));

        service.remover(1L);

        assertThat(c.isAtivo()).isFalse();
        verify(clientes, never()).delete(any());
    }

    @Test
    void remover_comLocacaoReservada_lancaConflito() {
        Cliente c = cliente(1L);
        Locacao l = new Locacao();
        l.setStatus(StatusLocacao.RESERVADA);
        when(clientes.findWithHabilitacaoById(1L)).thenReturn(Optional.of(c));
        when(locacoes.findByClienteId(1L)).thenReturn(List.of(l));

        assertThatThrownBy(() -> service.remover(1L)).isInstanceOf(ConflitoException.class);
        assertThat(c.isAtivo()).isTrue();
    }

    private static ClienteRequest request(String cpf) {
        return new ClienteRequest("Ana Souza", cpf, "(47) 99123-4567", "Rua A, 1",
                "04512345678", "b", LocalDate.now().plusYears(2));
    }

    private static Cliente cliente(Long id) {
        Cliente c = new Cliente();
        c.setNome("Ana");
        c.setCpf("39053344705");
        ReflectionTestUtils.setField(c, "id", id);
        return c;
    }
}
