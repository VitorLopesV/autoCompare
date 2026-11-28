package br.com.autocompare.comparador;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ComparacaoVeiculosRepository extends JpaRepository<ComparacaoVeiculos, UUID> {}
