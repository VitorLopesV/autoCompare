package br.com.autocompare.financeiro.comparacao;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ComparacaoFinanceiraRepository extends JpaRepository<ComparacaoFinanceira, UUID> {}
