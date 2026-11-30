package br.edu.catolicasc.locafacil.controller;

import br.edu.catolicasc.locafacil.dto.ManutencaoRequest;
import br.edu.catolicasc.locafacil.dto.ManutencaoResponse;
import br.edu.catolicasc.locafacil.dto.PaginaResponse;
import br.edu.catolicasc.locafacil.service.ManutencaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/manutencoes")
@Tag(name = "Manutenções", description = "Manutenções de veículos (RF14)")
public class ManutencaoController {

    private final ManutencaoService service;

    public ManutencaoController(ManutencaoService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Lista manutenções, opcionalmente filtrando por veículo")
    public PaginaResponse<ManutencaoResponse> listar(@RequestParam(required = false) Long veiculoId,
            @ParameterObject @PageableDefault(size = 20, sort = "dataInicio") Pageable pageable) {
        return service.listar(veiculoId, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca uma manutenção pelo id")
    public ManutencaoResponse buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registra uma manutenção")
    public ManutencaoResponse criar(@Valid @RequestBody ManutencaoRequest dados) {
        return service.criar(dados);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza uma manutenção")
    public ManutencaoResponse atualizar(@PathVariable Long id, @Valid @RequestBody ManutencaoRequest dados) {
        return service.atualizar(id, dados);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove uma manutenção")
    public void remover(@PathVariable Long id) {
        service.remover(id);
    }
}
