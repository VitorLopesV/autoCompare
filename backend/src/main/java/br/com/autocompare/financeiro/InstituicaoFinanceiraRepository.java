package br.com.autocompare.financeiro;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InstituicaoFinanceiraRepository
    extends JpaRepository<InstituicaoFinanceira, UUID> {}
