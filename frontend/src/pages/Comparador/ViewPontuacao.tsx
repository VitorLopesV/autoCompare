import { Badge } from '../../components/Badge';
import { NotInformed } from '../../components/Values';
import { formatNumber } from '../../lib/format';
import type { ResultadoPontuacao } from './api';
import { nota, textoDaClassificacao, textoDoRanking } from './formatos';

const ROTULOS_PESOS: Record<string, string> = {
  DOCUMENTACAO: 'Documentação',
  ESTADO_CONSERVACAO: 'Estado de conservação',
  HISTORICO_ACIDENTES: 'Histórico de acidentes',
  HISTORICO_MANUTENCAO: 'Histórico de manutenção',
  PROPRIETARIOS: 'Quantidade de proprietários',
  PRECO_FIPE: 'Preço em relação à FIPE',
  QUILOMETRAGEM: 'Quilometragem',
  ANO: 'Ano do veículo',
};

export const CRITERIOS = Object.keys(ROTULOS_PESOS);
export const rotuloDoCriterio = (chave: string) => ROTULOS_PESOS[chave] ?? chave;

/** Ranking por nota. Empates dividem a mesma posição; critério sem dado fica fora da nota. */
export function ViewPontuacao({ resultado }: { resultado: ResultadoPontuacao }) {
  return (
    <div className="detalhes">
      <section aria-label="Pesos usados">
        <h3 className="t-h4">
          {resultado.modo === 'PADRAO' ? 'Pesos padrão' : 'Pesos personalizados (normalizados)'}
        </h3>
        <ul className="pesos-lista">
          {CRITERIOS.map((c) => (
            <li key={c}>
              <span>{rotuloDoCriterio(c)}</span>
              <strong className="num">{formatNumber(resultado.pesos[c] ?? 0, 1)}%</strong>
            </li>
          ))}
        </ul>
        {resultado.modo === 'PERSONALIZADO' && (
          <p className="muted t-cap">Os pesos informados foram ajustados para somar 100%.</p>
        )}
      </section>

      <ol className="ranking" aria-label="Ranking">
        {resultado.ranking.map((item) => {
          const empatado =
            item.posicao !== null &&
            resultado.ranking.filter((r) => r.posicao === item.posicao).length > 1;
          return (
            <li key={item.veiculoId} className="ranking-item">
              <header className="ranking-topo">
                <span className="ranking-pos num">
                  {item.posicao === null ? '—' : `${item.posicao}º`}
                </span>
                <strong>{item.descricao}</strong>
                {empatado && <Badge tone="blue">Empate</Badge>}
                <span className="ranking-nota num">
                  {item.nota === null ? (
                    <NotInformed>Sem nota</NotInformed>
                  ) : (
                    `${nota(item.nota)} pts`
                  )}
                </span>
              </header>
              {item.nota === null && (
                <p className="muted t-cap">
                  Nenhum critério pôde ser avaliado: faltam informações neste veículo.
                </p>
              )}
              <table className="table">
                <caption className="sr-only">Critérios de {item.descricao}</caption>
                <thead>
                  <tr>
                    <th scope="col">Critério</th>
                    <th scope="col">Valor</th>
                    <th scope="col" className="r">
                      Pontos
                    </th>
                    <th scope="col" className="r">
                      Peso
                    </th>
                    <th scope="col" className="r">
                      Contribuição
                    </th>
                  </tr>
                </thead>
                <tbody>
                  {item.criterios.map((c) => (
                    <tr key={c.chave}>
                      <th scope="row">{c.rotulo}</th>
                      {c.avaliado ? (
                        <>
                          <td>
                            {textoDoRanking(c.chave, c.valor)}
                            {textoDaClassificacao(c.chave, c.classificacao) && (
                              <span className="muted t-cap">
                                {' '}
                                · {textoDaClassificacao(c.chave, c.classificacao)}
                              </span>
                            )}
                          </td>
                          <td className="r num">{formatNumber(c.pontos, 0)}</td>
                          <td className="r num">{formatNumber(c.pesoEfetivo, 1)}%</td>
                          <td className="r num">{formatNumber(c.contribuicao, 1)}</td>
                        </>
                      ) : (
                        <td colSpan={4}>
                          <NotInformed>Não informado — fora da nota</NotInformed>
                        </td>
                      )}
                    </tr>
                  ))}
                </tbody>
              </table>
            </li>
          );
        })}
      </ol>
    </div>
  );
}
