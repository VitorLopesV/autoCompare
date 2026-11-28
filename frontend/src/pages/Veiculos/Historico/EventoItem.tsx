import { NotInformed, OriginIcon, OriginTag } from '../../../components/Values';
import { formatDateTime } from '../../../lib/format';
import type { EventoHistorico } from '../types';

/** Um evento do histórico: o que mudou, de quê para quê, quando e quem mudou (manual ou bot). */
export function EventoItem({
  evento,
  mostrarVeiculo = true,
  onAbrirVeiculo,
}: {
  evento: EventoHistorico;
  mostrarVeiculo?: boolean;
  onAbrirVeiculo?: (veiculoId: string) => void;
}) {
  const origem = evento.origem === 'BOT' ? 'bot' : 'manual';
  const removido = evento.veiculoId === null;
  return (
    <li className="tl-item" data-origem={origem}>
      <OriginIcon origin={origem} />
      <div className="tl-body">
        <div className="tl-top">
          {mostrarVeiculo &&
            (evento.veiculoId && onAbrirVeiculo ? (
              <button
                type="button"
                className="link-btn t-strong"
                onClick={() => onAbrirVeiculo(evento.veiculoId!)}
              >
                {evento.veiculo}
              </button>
            ) : (
              <span className="t-strong">
                {evento.veiculo}
                {removido && <span className="muted"> (veículo excluído)</span>}
              </span>
            ))}
          <OriginTag origin={origem} live={false} />
        </div>
        <div className="tl-change">
          <span className="muted">{evento.campo}:</span>
          <span className="old">{evento.valorAnterior ?? <NotInformed icon={false} />}</span>
          <span aria-hidden="true">→</span>
          <span className="new">{evento.novoValor ?? <NotInformed icon={false} />}</span>
        </div>
        <time className="t-cap muted" dateTime={evento.ocorridoEm}>
          {formatDateTime(evento.ocorridoEm)}
        </time>
      </div>
    </li>
  );
}
