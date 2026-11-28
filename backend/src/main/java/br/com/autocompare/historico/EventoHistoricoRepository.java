package br.com.autocompare.historico;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface EventoHistoricoRepository
    extends JpaRepository<EventoHistorico, UUID>, JpaSpecificationExecutor<EventoHistorico> {}
