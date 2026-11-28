package br.com.autocompare.veiculo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** Campos editáveis do veículo: nomes públicos, rótulos do histórico e cópia entre objetos. */
public final class VeiculoCampos {

  /** Chave pública do campo → rótulo mostrado no histórico. */
  public static final Map<String, String> ROTULOS = new LinkedHashMap<>();

  static {
    ROTULOS.put("marca", "Marca");
    ROTULOS.put("modelo", "Modelo");
    ROTULOS.put("versao", "Versão");
    ROTULOS.put("ano", "Ano");
    ROTULOS.put("cambio", "Câmbio");
    ROTULOS.put("combustivel", "Combustível");
    ROTULOS.put("quilometragem", "Quilometragem");
    ROTULOS.put("cor", "Cor");
    ROTULOS.put("valorAnunciado", "Valor anunciado");
    ROTULOS.put("vendedor", "Vendedor");
    ROTULOS.put("linkAnuncio", "Link do anúncio");
    ROTULOS.put("valorDesejado", "Valor desejado");
    ROTULOS.put("localizacao", "Localização");
    ROTULOS.put("estadoConservacao", "Estado de conservação");
    ROTULOS.put("historicoManutencao", "Histórico de manutenção");
    ROTULOS.put("historicoAcidentes", "Histórico de acidentes");
    ROTULOS.put("quantidadeProprietarios", "Proprietários");
    ROTULOS.put("documentacao", "Documentação");
    ROTULOS.put("observacoes", "Observações");
  }

  private VeiculoCampos() {}

  /** Valores atuais dos campos, já normalizados para comparação (dinheiro com 2 casas). */
  public static Map<String, Object> valores(Veiculo v) {
    Map<String, Object> m = new LinkedHashMap<>();
    m.put("marca", v.getMarca());
    m.put("modelo", v.getModelo());
    m.put("versao", v.getVersao());
    m.put("ano", v.getAno());
    m.put("cambio", v.getCambio());
    m.put("combustivel", v.getCombustivel());
    m.put("quilometragem", v.getQuilometragem());
    m.put("cor", v.getCor());
    m.put("valorAnunciado", dinheiro(v.getValorAnunciado()));
    m.put("vendedor", v.getVendedor());
    m.put("linkAnuncio", v.getLinkAnuncio());
    m.put("valorDesejado", dinheiro(v.getValorDesejado()));
    m.put("localizacao", v.getLocalizacao());
    m.put("estadoConservacao", v.getEstadoConservacao());
    m.put("historicoManutencao", v.getHistoricoManutencao());
    m.put("historicoAcidentes", v.getHistoricoAcidentes());
    m.put("quantidadeProprietarios", v.getQuantidadeProprietarios());
    m.put("documentacao", v.getDocumentacao());
    m.put("observacoes", v.getObservacoes());
    return m;
  }

  /** Copia os dados do cadastro para o veículo; texto em branco vira {@code null}. */
  public static void aplicar(Veiculo v, VeiculoEntrada e) {
    v.setMarca(texto(e.marca()));
    v.setModelo(texto(e.modelo()));
    v.setVersao(texto(e.versao()));
    v.setAno(e.ano());
    v.setCambio(e.cambio());
    v.setCombustivel(e.combustivel());
    v.setQuilometragem(e.quilometragem());
    v.setCor(texto(e.cor()));
    v.setValorAnunciado(dinheiro(e.valorAnunciado()));
    v.setVendedor(texto(e.vendedor()));
    v.setLinkAnuncio(texto(e.linkAnuncio()));
    v.setValorDesejado(dinheiro(e.valorDesejado()));
    v.setLocalizacao(texto(e.localizacao()));
    v.setEstadoConservacao(e.estadoConservacao());
    v.setHistoricoManutencao(e.historicoManutencao());
    v.setHistoricoAcidentes(e.historicoAcidentes());
    v.setQuantidadeProprietarios(e.quantidadeProprietarios());
    v.setDocumentacao(e.documentacao());
    v.setObservacoes(texto(e.observacoes()));
  }

  public static boolean iguais(Object a, Object b) {
    return Objects.equals(a, b);
  }

  /** Texto do valor para o histórico ({@code null} fica {@code null}). */
  public static String comoTexto(Object valor) {
    if (valor == null) {
      return null;
    }
    if (valor instanceof BigDecimal d) {
      return d.toPlainString();
    }
    if (valor instanceof Enum<?> e) {
      return e.name();
    }
    return valor.toString();
  }

  private static BigDecimal dinheiro(BigDecimal d) {
    return d == null ? null : d.setScale(2, RoundingMode.HALF_UP);
  }

  private static String texto(String s) {
    if (s == null) {
      return null;
    }
    String t = s.trim();
    return t.isEmpty() ? null : t;
  }
}
