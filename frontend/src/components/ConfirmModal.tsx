import type { ReactNode } from 'react';
import { Button } from './Button';
import { Modal } from './Modal';

/** Confirmação de uma ação sem volta (exclusão). Diz o que será feito e deixa cancelar. */
export function ConfirmModal({
  open,
  onClose,
  onConfirm,
  title,
  children,
  confirmLabel = 'Excluir',
  loading,
}: {
  open: boolean;
  onClose: () => void;
  onConfirm: () => void;
  title: ReactNode;
  children: ReactNode;
  confirmLabel?: string;
  loading?: boolean;
}) {
  return (
    <Modal
      open={open}
      onClose={onClose}
      size="sm"
      icon="alertTriangle"
      tone="danger"
      title={title}
      dismissible={!loading}
      footer={
        <>
          <Button variant="ghost" className="ml-auto" onClick={onClose} disabled={loading}>
            Cancelar
          </Button>
          <Button variant="danger" onClick={onConfirm} loading={loading}>
            {confirmLabel}
          </Button>
        </>
      }
    >
      <p className="muted">{children}</p>
    </Modal>
  );
}
