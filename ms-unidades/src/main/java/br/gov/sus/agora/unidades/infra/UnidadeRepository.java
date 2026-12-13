package br.gov.sus.agora.unidades.infra;

import br.gov.sus.agora.unidades.domain.Unidade;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UnidadeRepository extends JpaRepository<Unidade, UUID> {

    Optional<Unidade> findByCodigoCnes(String codigoCnes);

    boolean existsByCodigoCnes(String codigoCnes);
}
