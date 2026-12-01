package br.edu.catolicasc.locafacil;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class FluxoAutenticacaoLocacaoIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    @Test
    void autenticaRegistraClienteCriaReservaECancela() throws Exception {
        mvc.perform(get("/veiculos"))
                .andExpect(status().isUnauthorized());

        MvcResult login = mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"admin@locafacil.local","senha":"Admin@123456"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        String tokenAdmin = mapper.readTree(login.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .get("accessToken").asText();

        mvc.perform(get("/usuarios").header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk());

        mvc.perform(post("/usuarios")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome":"Atendente de Teste",
                                  "email":"atendente.integracao@locafacil.test",
                                  "senha":"Atendente@123",
                                  "perfil":"ATENDENTE"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("Atendente de Teste"));

        MvcResult registro = mvc.perform(post("/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome":"Cliente Integração",
                                  "cpf":"11223344556",
                                  "telefone":"47999990000",
                                  "endereco":"Rua de Testes, 100",
                                  "email":"cliente.integracao@locafacil.test",
                                  "senha":"Cliente@123",
                                  "numeroCnh":"INTEGRACAO123",
                                  "categoriaCnh":"B",
                                  "validadeCnh":"2040-12-31"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String tokenCliente = mapper.readTree(registro.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .get("accessToken").asText();

        mvc.perform(get("/usuarios").header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isForbidden());

        MvcResult respostaVeiculos = mvc.perform(get("/veiculos?size=10")
                        .header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode veiculo = mapper.readTree(respostaVeiculos.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .get("conteudo").get(0);
        long veiculoId = veiculo.get("id").asLong();
        long filialId = veiculo.get("filial").get("id").asLong();

        MvcResult reserva = mvc.perform(post("/locacoes")
                        .header("Authorization", "Bearer " + tokenCliente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "clienteId":null,
                                  "veiculoId":%d,
                                  "filialRetiradaId":%d,
                                  "filialDevolucaoId":%d,
                                  "retiradaPrevista":"2035-12-01T10:00:00",
                                  "devolucaoPrevista":"2035-12-04T10:00:00",
                                  "opcionais":[]
                                }
                                """.formatted(veiculoId, filialId, filialId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("RESERVADA"))
                .andReturn();
        long locacaoId = mapper.readTree(reserva.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .get("id").asLong();

        mvc.perform(patch("/locacoes/{id}/cancelamento", locacaoId)
                        .header("Authorization", "Bearer " + tokenCliente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"motivo":"Teste automatizado de integração"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADA"));
    }
}
