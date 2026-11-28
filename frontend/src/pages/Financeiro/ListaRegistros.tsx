import { Badge } from '../../components/Badge';
import { Button } from '../../components/Button';
import { Select } from '../../components/Field';
import { CalculatedValue, NotInformed, Value } from '../../components/Values';
import { formatCurrency, formatDate } from '../../lib/format';
import type { Pagina } from '../../lib/paging';
import { useTrocarStatus } from './api';
import { STATUS_PROPOSTA, codigoDoRegistro, type Registro, type StatusProposta } from './types';

/** Status só existe em propostas e pode ser trocado direto na lista. Simulações não têm status. */
function CelulaStatus({ registro }: { registro: Registro }) {
  const trocar = useTrocarStatus();
  if (registro.tipo !== 'PROPOSTA' || registro.status === null) {
    return <span className="muted">—</span>;
  }
  return (
    <Select
      aria-label={`Status da proposta ${codigoDoRegistro(registro.id)}`}
      inputSize="sm"
      value={registro.status}
      disabled={trocar.isPending}
      onChange={(e) => trocar.mutate({ id: registro.id, status: e.target.value as StatusProposta })}
    >
      {STATUS_PROPOSTA.map((s) => (
        <option key={s.value} value={s.value}>
          {s.label}
        </option>
      ))}
    </Select>
  );
}

type Acoes = {
  onEditar: (r: Registro) => void;
  onDuplicar: (r: Registro) => void;
  onExcluir: (r: Registro) => void;
  onVincular: (r: Registro) => void;
};

/**
 * Lista única de simulações e propostas. Na simulação, financiado e parcela são calculados (ƒx);
 * na proposta, são os valores informados, sem recalcular.
 */
export function ListaRegistros({
  pagina,
  acoes,
  selecionados,
  onAlternarSelecao,
  onIrParaPagina,
}: {
  pagina: Pagina<Registro>;
  acoes: Acoes;
  /** Quando vem, a lista mostra a seleção para comparar. */
  selecionados?: ReadonlySet<string>;
  onAlternarSelecao?: (id: string) => void;
  onIrParaPagina: (p: number) => void;
}) {
  const totalPaginas = Math.max(1, Math.ceil(pagina.total / pagina.tamanho));
  return (
    <>
      <div className="table-wrap">
        <table className="table">
          <thead>
            <tr>
              {selecionados && (
                <th scope="col">
                  <span className="sr-only">Selecionar</span>
                </th>
              )}
              <th scope="col">ID</th>
              <th scope="col">Tipo</th>
              <th scope="col">Instituição</th>
              <th scope="col">Veículo</th>
              <th scope="col" className="r">
                Valor do veículo
              </th>
              <th scope="col" className="r">
                Entrada
              </th>
              <th scope="col" className="r">
                Financiado
              </th>
              <th scope="col" className="r">
                Parcelas
              </th>
              <th scope="col" className="r">
                Valor da parcela
              </th>
              <th scope="col">Status</th>
              <th scope="col">Criado em</th>
              <th scope="col">
                <span className="sr-only">Ações</span>
              </th>
            </tr>
          </thead>
          <tbody>
            {pagina.itens.map((r) => {
              const simulacao = r.tipo === 'SIMULACAO';
              const codigo = codigoDoRegistro(r.id);
              return (
                <tr key={r.id} className={selecionados?.has(r.id) ? 'is-sel' : undefined}>
                  {selecionados && (
                    <td>
                      <input
                        type="checkbox"
                        className="cb"
                        aria-label={`Selecionar ${codigo} para comparar`}
                        checked={selecionados.has(r.id)}
                        onChange={() => onAlternarSelecao?.(r.id)}
                      />
                    </td>
                  )}
                  <td className="num">{codigo}</td>
                  <td>
                    <Badge tone={simulacao ? 'blue' : 'indigo'}>
                      {simulacao ? 'Simulação' : 'Proposta'}
                    </Badge>
                  </td>
                  <td>{r.instituicao?.nome ?? <NotInformed icon={false} />}</td>
                  <td>
                    {r.veiculo ? (
                      <Button size="sm" variant="ghost" onClick={() => acoes.onVincular(r)}>
                        {r.veiculo.nome}
                      </Button>
                    ) : (
                      <Button
                        size="sm"
                        variant="ghost"
                        icon="link"
                        onClick={() => acoes.onVincular(r)}
                      >
                        Associar veículo
                      </Button>
                    )}
                  </td>
                  <td className="r">
                    <Value value={r.valorVeiculo} format={formatCurrency} />
                  </td>
                  <td className="r">
                    <Value value={r.valorEntrada} format={formatCurrency} />
                  </td>
                  <td className="r">
                    {simulacao ? (
                      <CalculatedValue
                        value={r.calculado.valorFinanciado}
                        format={formatCurrency}
                      />
                    ) : (
                      <Value value={r.valorFinanciado} format={formatCurrency} />
                    )}
                  </td>
                  <td className="r">
                    <Value value={r.quantidadeParcelas} />
                  </td>
                  <td className="r">
                    {simulacao ? (
                      <CalculatedValue value={r.calculado.valorParcela} format={formatCurrency} />
                    ) : (
                      <Value value={r.valorParcela} format={formatCurrency} />
                    )}
                  </td>
                  <td>
                    <CelulaStatus registro={r} />
                  </td>
                  <td>{formatDate(r.criadoEm)}</td>
                  <td>
                    <div className="acoes-linha">
                      <Button
                        size="sm"
                        variant="ghost"
                        icon="edit"
                        aria-label={`Editar ${codigo}`}
                        onClick={() => acoes.onEditar(r)}
                      >
                        Editar
                      </Button>
                      <Button
                        size="sm"
                        variant="ghost"
                        aria-label={`Duplicar ${codigo}`}
                        onClick={() => acoes.onDuplicar(r)}
                      >
                        Duplicar
                      </Button>
                      <Button
                        size="sm"
                        variant="danger-soft"
                        aria-label={`Excluir ${codigo}`}
                        onClick={() => acoes.onExcluir(r)}
                      >
                        Excluir
                      </Button>
                    </div>
                  </td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>
      {totalPaginas > 1 && (
        <nav className="pager" aria-label="Páginas">
          <Button
            size="sm"
            variant="ghost"
            disabled={pagina.pagina === 0}
            onClick={() => onIrParaPagina(pagina.pagina - 1)}
          >
            Anterior
          </Button>
          <span className="muted t-cap num">
            Página {pagina.pagina + 1} de {totalPaginas}
          </span>
          <Button
            size="sm"
            variant="ghost"
            disabled={pagina.pagina + 1 >= totalPaginas}
            onClick={() => onIrParaPagina(pagina.pagina + 1)}
          >
            Próxima
          </Button>
        </nav>
      )}
    </>
  );
}
