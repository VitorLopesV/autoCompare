import { VEHICLE_STATES, FipeBadge, type VehicleState } from '../../components/Badge';
import { Button } from '../../components/Button';
import { Select } from '../../components/Field';
import { Icon } from '../../components/Icon';
import { NotInformed, Value } from '../../components/Values';
import { formatCurrency, formatKm } from '../../lib/format';
import type { Pagina } from '../../lib/paging';
import { useTrocarEstado } from './api';
import { urlDaFoto } from './Fotos';
import { CAMBIOS, descricaoVeiculo, rotulo } from './labels';
import type { Modo } from './useListaParams';
import type { Veiculo } from './types';

/** Estado do veículo, alterável direto na listagem sem abrir o formulário de edição. */
function SeletorEstado({ veiculo }: { veiculo: Veiculo }) {
  const trocar = useTrocarEstado();
  return (
    <Select
      aria-label={`Estado de ${descricaoVeiculo(veiculo)}`}
      inputSize="sm"
      value={veiculo.estado}
      disabled={trocar.isPending}
      onChange={(e) => trocar.mutate({ id: veiculo.id, estado: e.target.value as VehicleState })}
    >
      {(Object.keys(VEHICLE_STATES) as VehicleState[]).map((e) => (
        <option key={e} value={e}>
          {VEHICLE_STATES[e].label}
        </option>
      ))}
    </Select>
  );
}

function Miniatura({ veiculo }: { veiculo: Veiculo }) {
  const foto = veiculo.fotos[0];
  return foto ? (
    <img className="thumb thumb-img" src={urlDaFoto(foto.id)} alt="" loading="lazy" />
  ) : (
    <span className="ph thumb" aria-hidden="true">
      <Icon name="car" />
    </span>
  );
}

function CardVeiculo({
  veiculo,
  onAbrir,
  onEditar,
}: {
  veiculo: Veiculo;
  onAbrir: (id: string) => void;
  onEditar: (v: Veiculo) => void;
}) {
  const foto = veiculo.fotos[0];
  const apagado = veiculo.estado === 'DESCARTADO' || veiculo.estado === 'VENDIDO_INDISPONIVEL';
  return (
    <article className={`card vcard lift${apagado ? ' is-muted' : ''}`}>
      {foto ? (
        <img className="ph vcard-foto" src={urlDaFoto(foto.id)} alt="" loading="lazy" />
      ) : (
        <span className="ph" aria-hidden="true">
          <Icon name="car" />
        </span>
      )}
      <div className="vc-body">
        <h3 className="t-strong ellipsis">
          <button type="button" className="link-btn" onClick={() => onAbrir(veiculo.id)}>
            {descricaoVeiculo({ ...veiculo, versao: null })}
          </button>
        </h3>
        <div className="meta muted t-cap">
          <span>{veiculo.versao ?? <NotInformed icon={false}>Sem versão</NotInformed>}</span>
          <span className="num">{formatKm(veiculo.quilometragem)}</span>
          <span>{rotulo(CAMBIOS, veiculo.cambio)}</span>
        </div>
        <div className="price num">{formatCurrency(veiculo.valorAnunciado)}</div>
        <FipeBadge diffPercent={veiculo.fipe.diferencaPercentual} />
        <div className="vc-foot">
          <SeletorEstado veiculo={veiculo} />
          <div className="vc-actions">
            <Button
              size="sm"
              variant="ghost"
              iconOnly
              icon="edit"
              aria-label={`Editar ${descricaoVeiculo(veiculo)}`}
              onClick={() => onEditar(veiculo)}
            />
          </div>
        </div>
      </div>
    </article>
  );
}

function CabecalhoOrdenavel({
  campo,
  rotuloColuna,
  ordem,
  onOrdenar,
}: {
  campo: string;
  rotuloColuna: string;
  ordem: string;
  onOrdenar: (valor: string) => void;
}) {
  const [campoAtual, direcao] = ordem.split(',');
  const ativo = campoAtual === campo;
  const proxima = ativo && direcao === 'asc' ? `${campo},desc` : `${campo},asc`;
  return (
    <th aria-sort={ativo ? (direcao === 'asc' ? 'ascending' : 'descending') : 'none'} className="r">
      <button
        type="button"
        className={`th-sort${ativo ? ' th-on' : ''}`}
        onClick={() => onOrdenar(proxima)}
      >
        {rotuloColuna}
        {ativo && <Icon name={direcao === 'asc' ? 'arrowUp' : 'arrowDown'} size="xs" />}
      </button>
    </th>
  );
}

function TabelaVeiculos({
  veiculos,
  ordem,
  onOrdenar,
  onAbrir,
  onEditar,
}: {
  veiculos: Veiculo[];
  ordem: string;
  onOrdenar: (valor: string) => void;
  onAbrir: (id: string) => void;
  onEditar: (v: Veiculo) => void;
}) {
  return (
    <div className="table-wrap">
      <table className="table">
        <thead>
          <tr>
            <th scope="col">Veículo</th>
            <CabecalhoOrdenavel
              campo="ano"
              rotuloColuna="Ano"
              ordem={ordem}
              onOrdenar={onOrdenar}
            />
            <CabecalhoOrdenavel
              campo="quilometragem"
              rotuloColuna="Quilometragem"
              ordem={ordem}
              onOrdenar={onOrdenar}
            />
            <CabecalhoOrdenavel
              campo="valorAnunciado"
              rotuloColuna="Preço"
              ordem={ordem}
              onOrdenar={onOrdenar}
            />
            <th scope="col">FIPE</th>
            <th scope="col">Estado</th>
            <th scope="col">
              <span className="sr-only">Ações</span>
            </th>
          </tr>
        </thead>
        <tbody>
          {veiculos.map((v) => (
            <tr key={v.id}>
              <td>
                <div className="linha-veiculo">
                  <Miniatura veiculo={v} />
                  <button type="button" className="link-btn" onClick={() => onAbrir(v.id)}>
                    {descricaoVeiculo({ ...v, ano: v.ano, versao: v.versao })}
                  </button>
                </div>
              </td>
              <td className="r num">{v.ano}</td>
              <td className="r">
                <Value value={v.quilometragem} format={formatKm} />
              </td>
              <td className="r">
                <Value value={v.valorAnunciado} format={formatCurrency} />
              </td>
              <td>
                <FipeBadge diffPercent={v.fipe.diferencaPercentual} />
              </td>
              <td>
                <SeletorEstado veiculo={v} />
              </td>
              <td>
                <Button
                  size="sm"
                  variant="ghost"
                  iconOnly
                  icon="edit"
                  aria-label={`Editar ${descricaoVeiculo(v)}`}
                  onClick={() => onEditar(v)}
                />
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

function Paginador({ pagina, onIr }: { pagina: Pagina<Veiculo>; onIr: (p: number) => void }) {
  const total = Math.max(1, Math.ceil(pagina.total / pagina.tamanho));
  if (total <= 1) return null;
  return (
    <nav className="pager" aria-label="Páginas">
      <Button
        size="sm"
        variant="ghost"
        disabled={pagina.pagina === 0}
        onClick={() => onIr(pagina.pagina - 1)}
      >
        Anterior
      </Button>
      <span className="muted t-cap num">
        Página {pagina.pagina + 1} de {total}
      </span>
      <Button
        size="sm"
        variant="ghost"
        disabled={pagina.pagina + 1 >= total}
        onClick={() => onIr(pagina.pagina + 1)}
      >
        Próxima
      </Button>
    </nav>
  );
}

/** Veículos em cards ou em tabela, com troca de estado direto e paginação. */
export function ListaVeiculos({
  pagina,
  modo,
  ordem,
  onOrdenar,
  onAbrir,
  onEditar,
  onIrParaPagina,
}: {
  pagina: Pagina<Veiculo>;
  modo: Modo;
  ordem: string;
  onOrdenar: (valor: string) => void;
  onAbrir: (id: string) => void;
  onEditar: (v: Veiculo) => void;
  onIrParaPagina: (p: number) => void;
}) {
  return (
    <>
      <p className="muted t-cap" aria-live="polite">
        {pagina.total} {pagina.total === 1 ? 'veículo' : 'veículos'}
      </p>
      {modo === 'tabela' ? (
        <TabelaVeiculos
          veiculos={pagina.itens}
          ordem={ordem}
          onOrdenar={onOrdenar}
          onAbrir={onAbrir}
          onEditar={onEditar}
        />
      ) : (
        <div className="grade-cards">
          {pagina.itens.map((v) => (
            <CardVeiculo key={v.id} veiculo={v} onAbrir={onAbrir} onEditar={onEditar} />
          ))}
        </div>
      )}
      <Paginador pagina={pagina} onIr={onIrParaPagina} />
    </>
  );
}
