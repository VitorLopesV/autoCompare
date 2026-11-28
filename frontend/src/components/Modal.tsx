import {
  useCallback,
  useEffect,
  useId,
  useRef,
  useState,
  type KeyboardEvent as ReactKeyboardEvent,
  type ReactNode,
} from 'react';
import { createPortal } from 'react-dom';
import { Button } from './Button';
import { Icon, type IconName } from './Icon';

export type ModalSize = 'sm' | 'md' | 'lg' | 'xl';

type ModalProps = {
  open: boolean;
  onClose: () => void;
  title: ReactNode;
  /** Uma linha dizendo o que acontece aqui. */
  description?: ReactNode;
  icon?: IconName;
  /** Cor do ícone do cabeçalho: marca (padrão), perigo, azul (automático) ou âmbar (aviso). */
  tone?: 'brand' | 'danger' | 'blue' | 'amber';
  /** sm 480 · md 640 (cadastro) · lg 880 · xl 1200 (janelas de detalhes e comparação). */
  size?: ModalSize;
  /** Rodapé: contexto à esquerda e ações à direita (primária por último). */
  footer?: ReactNode;
  /** Impede fechar por Esc ou clique fora (ex.: enquanto salva). */
  dismissible?: boolean;
  children: ReactNode;
};

const FOCUSABLE =
  'a[href], button:not([disabled]), input:not([disabled]):not([type="hidden"]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])';

let openCount = 0;

/**
 * Modal e janela de detalhes reutilizável: fundo escurecido, foco preso dentro dele,
 * Esc e clique fora fecham, e o foco volta para quem abriu.
 */
export function Modal({
  open,
  onClose,
  title,
  description,
  icon,
  tone = 'brand',
  size = 'md',
  footer,
  dismissible = true,
  children,
}: ModalProps) {
  const titleId = useId();
  const descId = useId();
  const panelRef = useRef<HTMLDivElement>(null);
  const onCloseRef = useRef(onClose);
  useEffect(() => {
    onCloseRef.current = onClose;
  });

  // Foco inicial, retorno do foco e bloqueio da rolagem da página.
  useEffect(() => {
    if (!open) return;
    const previous = document.activeElement as HTMLElement | null;
    const panel = panelRef.current;
    const first =
      panel?.querySelector<HTMLElement>('[data-autofocus]') ??
      panel?.querySelector('.modal-body')?.querySelector<HTMLElement>(FOCUSABLE) ??
      panel;
    first?.focus();
    openCount += 1;
    document.body.style.overflow = 'hidden';
    return () => {
      openCount -= 1;
      if (openCount === 0) document.body.style.overflow = '';
      previous?.focus?.();
    };
  }, [open]);

  const handleKeyDown = useCallback(
    (e: ReactKeyboardEvent<HTMLDivElement>) => {
      if (e.key === 'Escape' && dismissible) {
        e.stopPropagation();
        onCloseRef.current();
        return;
      }
      if (e.key !== 'Tab' || !panelRef.current) return;
      const items = Array.from(panelRef.current.querySelectorAll<HTMLElement>(FOCUSABLE));
      if (items.length === 0) {
        e.preventDefault();
        return;
      }
      const first = items[0];
      const last = items[items.length - 1];
      if (
        e.shiftKey &&
        (document.activeElement === first || document.activeElement === panelRef.current)
      ) {
        e.preventDefault();
        last.focus();
      } else if (!e.shiftKey && document.activeElement === last) {
        e.preventDefault();
        first.focus();
      }
    },
    [dismissible],
  );

  if (!open) return null;

  return createPortal(
    <div
      className="modal-layer scrim-layer"
      onMouseDown={(e) => {
        if (dismissible && e.target === e.currentTarget) onCloseRef.current();
      }}
    >
      <div
        ref={panelRef}
        className={`modal modal-${size}`}
        role="dialog"
        aria-modal="true"
        aria-labelledby={titleId}
        aria-describedby={description ? descId : undefined}
        tabIndex={-1}
        onKeyDown={handleKeyDown}
      >
        <header className="modal-head">
          {icon && (
            <span
              className={`modal-ic${tone === 'brand' ? '' : tone === 'danger' ? ' ic-danger' : ` ic-${tone}`}`}
            >
              <Icon name={icon} />
            </span>
          )}
          <div className="modal-titles">
            <h2 id={titleId} className="modal-title">
              {title}
            </h2>
            {description && (
              <p id={descId} className="muted">
                {description}
              </p>
            )}
          </div>
          <Button
            variant="ghost"
            iconOnly
            icon="x"
            aria-label="Fechar"
            className="modal-close"
            onClick={() => onCloseRef.current()}
            disabled={!dismissible}
          />
        </header>
        <div className="modal-body">{children}</div>
        {footer && <footer className="modal-foot">{footer}</footer>}
      </div>
    </div>,
    document.body,
  );
}

/** Estado de abrir e fechar um modal. */
export function useDisclosure(initial = false) {
  const [isOpen, setOpen] = useState(initial);
  const open = useCallback(() => setOpen(true), []);
  const close = useCallback(() => setOpen(false), []);
  const toggle = useCallback(() => setOpen((v) => !v), []);
  return { isOpen, open, close, toggle };
}

/** Modal de confirmação (excluir, descartar...). */
export function ConfirmModal({
  open,
  onClose,
  onConfirm,
  title,
  children,
  confirmLabel = 'Confirmar',
  danger,
  loading,
}: {
  open: boolean;
  onClose: () => void;
  onConfirm: () => void;
  title: ReactNode;
  children?: ReactNode;
  confirmLabel?: ReactNode;
  danger?: boolean;
  loading?: boolean;
}) {
  return (
    <Modal
      open={open}
      onClose={onClose}
      title={title}
      icon={danger ? 'alertTriangle' : 'info'}
      tone={danger ? 'danger' : 'brand'}
      size="sm"
      dismissible={!loading}
      footer={
        <>
          <Button variant="ghost" className="ml-auto" onClick={onClose} disabled={loading}>
            Cancelar
          </Button>
          <Button
            variant={danger ? 'danger' : 'primary'}
            onClick={onConfirm}
            loading={loading}
            data-autofocus
          >
            {confirmLabel}
          </Button>
        </>
      }
    >
      {children}
    </Modal>
  );
}
