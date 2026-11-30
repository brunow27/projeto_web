package br.edu.catolicasc.locafacil.controller;

import br.edu.catolicasc.locafacil.dto.PaginaResponse;
import br.edu.catolicasc.locafacil.dto.VeiculoRequest;
import br.edu.catolicasc.locafacil.dto.VeiculoResponse;
import br.edu.catolicasc.locafacil.service.VeiculoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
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
@RequestMapping("/veiculos")
@Tag(name = "Veículos", description = "CRUD da frota (RF06) e consulta de disponibilidade (RF07)")
public class VeiculoController {

    private final VeiculoService service;

    public VeiculoController(VeiculoService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Lista os veículos ativos (paginado)")
    public PaginaResponse<VeiculoResponse> listar(
            @ParameterObject @PageableDefault(size = 20, sort = "placa") Pageable pageable) {
        return service.listar(pageable);
    }

    @GetMapping("/disponiveis")
    @Operation(summary = "Veículos livres em um período, com filtros opcionais")
    public PaginaResponse<VeiculoResponse> disponiveis(
            @Parameter(example = "2026-12-01T10:00:00") @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime inicio,
            @Parameter(example = "2026-12-04T10:00:00") @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fim,
            @RequestParam(required = false) Long filialId,
            @RequestParam(required = false) Long categoriaId,
            @RequestParam(required = false) BigDecimal precoMin,
            @RequestParam(required = false) BigDecimal precoMax,
            @ParameterObject @PageableDefault(size = 20) Pageable pageable) {
        return service.disponiveis(inicio, fim, filialId, categoriaId, precoMin, precoMax, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca um veículo pelo id")
    public VeiculoResponse buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cadastra um veículo")
    public VeiculoResponse criar(@Valid @RequestBody VeiculoRequest dados) {
        return service.criar(dados);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza um veículo")
    public VeiculoResponse atualizar(@PathVariable Long id, @Valid @RequestBody VeiculoRequest dados) {
        return service.atualizar(id, dados);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove (exclusão lógica) um veículo")
    public void remover(@PathVariable Long id) {
        service.remover(id);
    }
}
