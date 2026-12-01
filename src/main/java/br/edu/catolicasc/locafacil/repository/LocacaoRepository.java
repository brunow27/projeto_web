package br.edu.catolicasc.locafacil.repository;

import br.edu.catolicasc.locafacil.entity.Locacao;
import br.edu.catolicasc.locafacil.entity.StatusLocacao;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LocacaoRepository extends JpaRepository<Locacao, Long> {
    List<StatusLocacao> STATUS_OCUPANTES = List.of(StatusLocacao.RESERVADA, StatusLocacao.ATIVA);

    List<Locacao> findByClienteId(Long clienteId);
    List<Locacao> findByClienteIdOrderByRetiradaPrevistaDesc(Long clienteId);
    List<Locacao> findByVeiculoIdOrderByRetiradaPrevistaDesc(Long veiculoId);
    List<Locacao> findByStatus(StatusLocacao status);
    boolean existsByVeiculoIdAndStatusIn(Long veiculoId, Collection<StatusLocacao> status);
    boolean existsByFilialRetiradaIdOrFilialDevolucaoId(Long filialRetiradaId, Long filialDevolucaoId);

    @EntityGraph(attributePaths = {"cliente", "veiculo", "veiculo.categoria", "filialRetirada", "filialDevolucao"})
    @Query("""
            select l from Locacao l
            where (:clienteId is null or l.cliente.id = :clienteId)
              and (:veiculoId is null or l.veiculo.id = :veiculoId)
              and (:filialId is null or l.filialRetirada.id = :filialId or l.filialDevolucao.id = :filialId)
              and (:status is null or l.status = :status)
            """)
    Page<Locacao> pesquisar(@Param("clienteId") Long clienteId,
                            @Param("veiculoId") Long veiculoId,
                            @Param("filialId") Long filialId,
                            @Param("status") StatusLocacao status,
                            Pageable pageable);

    @EntityGraph(attributePaths = {"cliente", "veiculo", "veiculo.categoria", "filialRetirada", "filialDevolucao"})
    Optional<Locacao> findDetalhadaById(Long id);

    @Query("""
            select case when count(l) > 0 then true else false end
            from Locacao l
            where l.veiculo.id = :veiculoId
              and l.status in :status
              and l.retiradaPrevista < :fim
              and l.devolucaoPrevista > :inicio
            """)
    boolean existeConflito(@Param("veiculoId") Long veiculoId,
                           @Param("inicio") LocalDateTime inicio,
                           @Param("fim") LocalDateTime fim,
                           @Param("status") List<StatusLocacao> status);

    default boolean existeConflito(Long veiculoId, LocalDateTime inicio, LocalDateTime fim) {
        return existeConflito(veiculoId, inicio, fim, STATUS_OCUPANTES);
    }
}
