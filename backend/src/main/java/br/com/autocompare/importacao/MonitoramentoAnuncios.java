package br.com.autocompare.importacao;

import br.com.autocompare.historico.HistoricoService;
import br.com.autocompare.historico.OrigemAlteracao;
import br.com.autocompare.veiculo.AnuncioStatus;
import br.com.autocompare.veiculo.Veiculo;
import br.com.autocompare.veiculo.VeiculoRepository;
import java.math.BigDecimal;
import java.net.URI;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Confere um anúncio já cadastrado. Só atualiza o valor anunciado e a disponibilidade do anúncio
 * (ver docs/DECISOES.md); nunca exclui o veículo nem muda o estado dele.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MonitoramentoAnuncios {

  private final VeiculoRepository veiculos;
  private final java.util.List<Extrator> extratores;
  private final BaixadorDePagina baixador;
  private final HistoricoService historico;

  /**
   * @return {@code false} se não foi possível verificar agora (rede, bloqueio, plataforma
   *     desconhecida): nesse caso nada é alterado, nem presumido
   */
  @Transactional
  public boolean verificar(UUID veiculoId) {
    Veiculo v = veiculos.findById(veiculoId).orElse(null);
    if (v == null || v.getLinkAnuncio() == null) {
      return false;
    }
    URI uri;
    try {
      uri = URI.create(v.getLinkAnuncio());
    } catch (IllegalArgumentException e) {
      return false;
    }
    Extrator extrator = extratores.stream().filter(e -> e.suporta(uri)).findFirst().orElse(null);
    if (extrator == null) {
      return false;
    }

    RespostaPagina resposta;
    try {
      resposta = baixador.baixar(v.getLinkAnuncio());
    } catch (FalhaDeAcessoException e) {
      log.warn("Anúncio de {} não verificado: {}", v.descricao(), e.getMessage());
      return false;
    }

    boolean removido;
    Document pagina = null;
    if (resposta.status() == 404 || resposta.status() == 410) {
      removido = true;
    } else if (resposta.status() >= 400) {
      return false; // bloqueio ou erro do site: não dá para saber
    } else {
      pagina = Jsoup.parse(resposta.html(), v.getLinkAnuncio());
      removido = extrator.anuncioRemovido(pagina);
    }

    if (removido) {
      marcar(v, AnuncioStatus.REMOVIDO);
    } else {
      marcar(v, AnuncioStatus.ATIVO);
      atualizarValor(v, extrator.extrair(pagina, v.getLinkAnuncio()).valorAnunciado());
    }
    veiculos.save(v);
    return true;
  }

  private void marcar(Veiculo v, AnuncioStatus novo) {
    AnuncioStatus anterior = v.getAnuncioStatus();
    if (anterior == novo) {
      return;
    }
    v.setAnuncioStatus(novo);
    // Primeira verificação com anúncio ativo: só passa a constar; não é uma mudança.
    if (anterior == null && novo == AnuncioStatus.ATIVO) {
      return;
    }
    historico.registrar(
        v,
        "Anúncio",
        anterior == AnuncioStatus.REMOVIDO ? "Removido" : "Ativo",
        novo == AnuncioStatus.REMOVIDO ? "Removido" : "Ativo",
        OrigemAlteracao.BOT);
  }

  private void atualizarValor(Veiculo v, BigDecimal encontrado) {
    if (encontrado == null || v.getValorAnunciado().compareTo(encontrado) == 0) {
      return;
    }
    BigDecimal anterior = v.getValorAnunciado();
    v.setValorAnunciado(encontrado);
    if (!v.getCamposAutomaticos().contains("valorAnunciado")) {
      v.getCamposAutomaticos().add("valorAnunciado");
    }
    historico.registrar(
        v,
        "Valor anunciado",
        anterior.toPlainString(),
        encontrado.toPlainString(),
        OrigemAlteracao.BOT);
  }
}
