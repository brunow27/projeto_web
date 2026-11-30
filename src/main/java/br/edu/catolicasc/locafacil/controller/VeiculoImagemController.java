package br.edu.catolicasc.locafacil.controller;

import br.edu.catolicasc.locafacil.dto.VeiculoResponse;
import br.edu.catolicasc.locafacil.service.VeiculoImagemService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/veiculos/{id}/imagem")
@Tag(name = "Veículos", description = "CRUD da frota (RF06) e consulta de disponibilidade (RF07)")
public class VeiculoImagemController {

    private final VeiculoImagemService service;

    public VeiculoImagemController(VeiculoImagemService service) {
        this.service = service;
    }

    @PutMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Envia ou troca a foto do veículo (JPG, PNG, WEBP ou GIF, até 5 MB)")
    public VeiculoResponse enviar(@PathVariable Long id, @RequestPart("arquivo") MultipartFile arquivo) {
        return service.salvar(id, arquivo);
    }

    @GetMapping
    @Operation(summary = "Retorna a foto do veículo")
    public ResponseEntity<Resource> buscar(@PathVariable Long id) {
        VeiculoImagemService.ImagemArquivo imagem = service.buscar(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(imagem.tipo()))
                .body(new FileSystemResource(imagem.caminho()));
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove a foto do veículo")
    public void remover(@PathVariable Long id) {
        service.remover(id);
    }
}
