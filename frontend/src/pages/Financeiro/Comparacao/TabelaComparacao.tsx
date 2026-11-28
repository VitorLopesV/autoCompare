import { Badge } from '../../../components/Badge';
import { CalcMark, NotInformed } from '../../../components/Values';
import { formatCurrency, formatNumber, formatPercent } from '../../../lib/format';
import { codigoDoRegistro } from '../types';
import type { IndicadorDestaque, ItemComparacao, ResultadoComparacao, Valor } from './api';

type Linha = {
  chave: keyof ItemComparacao;
  rotulo: string;
  formatar: (n: number) => string | null;
  destaque?: { indicador: IndicadorDestaque; rotulo: string };
};

/** Indicadores da seção 4.10. Em cinco deles o menor valor é destacado. */
const LINHAS: Linha[] = [
  { chave: 'valorVeiculo', rotulo: 'Valor do veículo', formatar: formatCurrency },
  {
    chave: 'valorEntrada',
    rotulo: 'Entrada',
    formatar: formatCurrency,
    destaque: { indicador: 'MENOR_ENTRADA', rotulo: 'Menor entrada' },
  },
  { chave: 'valorFinanciado', rotulo: 'Valor financiado', formatar: formatCurrency },
  {
    chave: 'taxaJurosMensal',
    rotulo: 'Taxa de juros mensal',
    formatar: (n) => formatPercent(n, 2),
  },
  {
    chave: 'quantidadeParcelas',
    rotulo: 'Quantidade de parcelas',
    formatar: (n) => `${formatNumber(n)}x`,
    destaque: { indicador: 'MENOR_PRAZO', rotulo: 'Menor prazo' },
  },
  {
    chave: 'valorParcela',
    rotulo: 'Valor da parcela',
    formatar: formatCurrency,
    destaque: { indicador: 'MENOR_PARCELA', rotulo: 'Menor parcela' },
  },
  { chave: 'totalParcelas', rotulo: 'Total das parcelas', formatar: formatCurrency },
  {
    chave: 'totalDesembolsado',
    rotulo: 'Total desembolsado',
    formatar: formatCurrency,
    destaque: { indicador: 'MENOR_DESEMBOLSO_TOTAL', rotulo: 'Menor desembolso total' },
  },
  {
    chave: 'totalJuros',
    rotulo: 'Total de juros',
    formatar: formatCurrency,
    destaque: { indicador: 'MENOR_JUROS', rotulo: 'Menor valor de juros' },
  },
];

function Celula({ valor, formatar }: { valor: Valor; formatar: Linha['formatar'] }) {
  if (valor === null) return <NotInformed />;
  const texto = formatar(valor.valor);
  if (texto === null) return <NotInformed />;
  return valor.origem === 'CALCULADO' ? (
    <span className="calc">
      <span className="calc-val num">{texto}</span>
      <CalcMark title="Calculado pelo sistema" />
    </span>
  ) : (
    <span className="num" title="Informado por você">
      {texto}
    </span>
  );
}

function rotuloDoItem(i: ItemComparacao) {
  return `${codigoDoRegistro(i.registroId)} · ${i.tipo === 'PROPOSTA' ? 'Proposta' : 'Simulação'}`;
}

/**
 * Registros lado a lado. Cada indicador mostra se o valor foi informado ou calculado e, nos cinco
 * indicadores de "menor valor", marca os melhores. Não existe vencedor geral.
 */
export function TabelaComparacao({ resultado }: { resultado: ResultadoComparacao }) {
  const melhores = (indicador?: IndicadorDestaque) =>
    resultado.destaques.find((d) => d.indicador === indicador)?.registroIds ?? [];
  return (
    <div className="table-wrap">
      <table className="table tabela-comparacao">
        <caption className="sr-only">Comparação de registros financeiros</caption>
        <thead>
          <tr>
            <th scope="col">Indicador</th>
            {resultado.itens.map((i) => (
              <th scope="col" key={i.registroId} className="r">
                <div>{rotuloDoItem(i)}</div>
                <div className="muted t-cap">
                  {i.instituicao?.nome ?? 'Sem instituição'}
                  {i.veiculo ? ` · ${i.veiculo.nome}` : ''}
                </div>
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {LINHAS.map((linha) => {
            const ids = melhores(linha.destaque?.indicador);
            return (
              <tr key={linha.chave}>
                <th scope="row">{linha.rotulo}</th>
                {resultado.itens.map((i) => {
                  const destacado = ids.includes(i.registroId);
                  return (
                    <td
                      key={i.registroId}
                      className={`r${destacado ? ' best' : ''}`}
                      data-destaque={destacado || undefined}
                    >
                      <Celula valor={i[linha.chave] as Valor} formatar={linha.formatar} />
                      {destacado && linha.destaque && (
                        <div>
                          <Badge tone="green" icon="check">
                            {linha.destaque.rotulo}
                          </Badge>
                        </div>
                      )}
                    </td>
                  );
                })}
              </tr>
            );
          })}
        </tbody>
      </table>
    </div>
  );
}
