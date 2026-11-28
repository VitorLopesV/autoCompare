package br.com.autocompare.financeiro;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface RegistroFinanceiroRepository
    extends JpaRepository<RegistroFinanceiro, UUID>, JpaSpecificationExecutor<RegistroFinanceiro> {}
