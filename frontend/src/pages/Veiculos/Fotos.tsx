import { useRef, useState } from 'react';
import { Button } from '../../components/Button';
import { ConfirmModal } from '../../components/ConfirmModal';
import { Icon } from '../../components/Icon';
import { API_BASE } from '../../lib/api';
import { notify } from '../../lib/toast';
import { useEnviarFotos, useRemoverFoto } from './api';
import type { Foto } from './types';

export const urlDaFoto = (fotoId: string) => `${API_BASE}/fotos/${fotoId}`;

/** Galeria do veículo: visualização ampliada, envio de novas fotos e remoção (com confirmação). */
export function Fotos({ veiculoId, fotos }: { veiculoId: string; fotos: Foto[] }) {
  const entrada = useRef<HTMLInputElement>(null);
  const enviar = useEnviarFotos(veiculoId);
  const remover = useRemoverFoto(veiculoId);
  const [atual, setAtual] = useState(0);
  const [removendo, setRemovendo] = useState<Foto | null>(null);

  const indice = Math.min(atual, Math.max(fotos.length - 1, 0));
  const foto = fotos[indice];

  const aoEscolher = (arquivos: FileList | null) => {
    const lista = Array.from(arquivos ?? []);
    if (lista.length === 0) return;
    enviar.mutate(lista, {
      onSuccess: () => notify.success(lista.length === 1 ? 'Foto enviada' : 'Fotos enviadas'),
    });
    if (entrada.current) entrada.current.value = '';
  };

  return (
    <section className="sec" aria-label="Fotos">
      <h3 className="sec-title">
        Fotos <span className="muted num">({fotos.length})</span>
      </h3>

      {foto ? (
        <figure className="galeria">
          <img
            className="galeria-img"
            src={urlDaFoto(foto.id)}
            alt={`Foto ${indice + 1} de ${fotos.length}: ${foto.nomeOriginal}`}
          />
          <figcaption className="galeria-legenda t-cap muted">
            {foto.nomeOriginal} · {indice + 1} de {fotos.length}
          </figcaption>
        </figure>
      ) : (
        <div className="drop">
          <Icon name="car" />
          <span className="muted">Nenhuma foto ainda.</span>
        </div>
      )}

      {fotos.length > 1 && (
        <ul className="galeria-miniaturas" aria-label="Miniaturas">
          {fotos.map((f, i) => (
            <li key={f.id}>
              <button
                type="button"
                className={`galeria-mini${i === indice ? ' is-on' : ''}`}
                aria-label={`Ver foto ${i + 1}`}
                aria-current={i === indice}
                onClick={() => setAtual(i)}
              >
                <img src={urlDaFoto(f.id)} alt="" loading="lazy" />
              </button>
            </li>
          ))}
        </ul>
      )}

      <div className="form-actions">
        <input
          ref={entrada}
          type="file"
          accept="image/*"
          multiple
          hidden
          aria-label="Escolher fotos"
          onChange={(e) => aoEscolher(e.target.files)}
        />
        <Button
          icon="plus"
          onClick={() => entrada.current?.click()}
          loading={enviar.isPending}
          loadingText="Enviando…"
        >
          Enviar fotos
        </Button>
        {foto && (
          <Button variant="danger-soft" onClick={() => setRemovendo(foto)}>
            Remover esta foto
          </Button>
        )}
      </div>

      <ConfirmModal
        open={removendo !== null}
        onClose={() => setRemovendo(null)}
        title="Remover esta foto?"
        confirmLabel="Remover foto"
        loading={remover.isPending}
        onConfirm={() => {
          if (!removendo) return;
          remover.mutate(removendo.id, {
            onSuccess: () => {
              setRemovendo(null);
              setAtual(0);
              notify.success('Foto removida');
            },
          });
        }}
      >
        A foto será apagada do veículo. Os dados do veículo não mudam.
      </ConfirmModal>
    </section>
  );
}
