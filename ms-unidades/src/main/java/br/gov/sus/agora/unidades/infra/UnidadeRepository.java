package br.gov.sus.agora.unidades.infra;

import br.gov.sus.agora.unidades.domain.Unidade;
import br.gov.sus.agora.unidades.domain.TipoUnidade;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface UnidadeRepository extends JpaRepository<Unidade, UUID> {

    Optional<Unidade> findByCodigoCnes(String codigoCnes);

    boolean existsByCodigoCnes(String codigoCnes);

    @Query("""
            select u from Unidade u
            where (:tipo is null or u.tipo = :tipo)
              and (:uf is null or u.uf = :uf)
              and (:codigoIbge is null or u.codigoIbge = :codigoIbge)
              and (:especialidade is null or exists (
                  select e.id from Unidade unidade join unidade.especialidades e
                  where unidade = u and e.codigo = :especialidade))
            """)
    Page<Unidade> buscar(@Param("tipo") TipoUnidade tipo, @Param("uf") String uf,
                         @Param("codigoIbge") String codigoIbge, @Param("especialidade") String especialidade,
                         Pageable pageable);
}
