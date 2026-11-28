import { useState } from 'react';
import { Badge } from '../../components/Badge';
import { Chip } from '../../components/Controls';
import { NotInformed } from '../../components/Values';
import type { ResultadoDestaques } from './api';
import { formatarValor, LINHA_DO_DESTAQUE } from './formatos';

/**
 * Veículos lado a lado, por categoria. Cada categoria pode ser ocultada; os melhores valores em
 * cada critério comparável ficam destacados. Dado ausente aparece como "Não informado".
 */
export function ViewDestaques({ resultado }: { resultado: ResultadoDestaques }) {
  const [ocultas, setOcultas] = useState<Set<string>>(new Set());
  const alternar = (nome: string) =>
    setOcultas((atual) => {
      const novo = new Set(atual);
      if (!novo.delete(nome)) novo.add(nome);
      return novo;
    });

  const destaqueDe = (linha: string, veiculoId: string) =>
    resultado.destaques.find(
      (d) => LINHA_DO_DESTAQUE[d.chave] === linha && d.veiculoIds.includes(veiculoId),
    );

  return (
    <div className="detalhes">
      <div className="chips" role="group" aria-label="Categorias exibidas">
        {resultado.categorias.map((c) => (
          <Chip
            key={c.nome}
            pressed={!ocultas.has(c.nome)}
            hidden={ocultas.has(c.nome)}
            onClick={() => alternar(c.nome)}
          >
            {c.nome}
          </Chip>
        ))}
      </div>

      <div className="table-wrap">
        <table className="table tabela-comparacao">
          <caption className="sr-only">Comparação de veículos</caption>
          <thead>
            <tr>
              <th scope="col">Critério</th>
              {resultado.veiculos.map((v) => (
                <th scope="col" key={v.id} className="r">
                  {v.descricao}
                </th>
              ))}
            </tr>
          </thead>
          {resultado.categorias
            .filter((c) => !ocultas.has(c.nome))
            .map((c) => (
              <tbody key={c.nome}>
                <tr className="grupo">
                  <th scope="colgroup" colSpan={resultado.veiculos.length + 1}>
                    {c.nome}
                  </th>
                </tr>
                {c.criterios.map((linha) => (
                  <tr key={linha.chave}>
                    <th scope="row">{linha.rotulo}</th>
                    {resultado.veiculos.map((v) => {
                      const valor = linha.valores.find((x) => x.veiculoId === v.id)?.valor ?? null;
                      const texto = formatarValor(linha.chave, valor);
                      const destaque = destaqueDe(linha.chave, v.id);
                      return (
                        <td key={v.id} className={`r${destaque ? ' best' : ''}`}>
                          {texto === null ? <NotInformed /> : <span className="num">{texto}</span>}
                          {destaque && (
                            <div>
                              <Badge tone="green" icon="check">
                                {destaque.rotulo}
                              </Badge>
                            </div>
                          )}
                        </td>
                      );
                    })}
                  </tr>
                ))}
              </tbody>
            ))}
        </table>
      </div>
      {resultado.categorias.every((c) => ocultas.has(c.nome)) && (
        <p className="muted">Todas as categorias estão ocultas. Marque uma acima para exibir.</p>
      )}
    </div>
  );
}
