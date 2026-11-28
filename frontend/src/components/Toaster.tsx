import { dismissToast, useToasts, type ToastTone } from '../lib/toast';
import { Button } from './Button';
import { Icon, type IconName } from './Icon';

const look: Record<ToastTone, { icon: IconName; ic: string }> = {
  error: { icon: 'alertCircle', ic: 'ic-rose' },
  success: { icon: 'checkCircle', ic: 'ic-green' },
  info: { icon: 'info', ic: 'ic-blue' },
};

export function Toaster() {
  const toasts = useToasts();
  return (
    <div className="toast-stack" aria-live="polite">
      {toasts.map((t) => (
        <div
          key={t.id}
          className={`toast toast-${t.tone}`}
          role={t.tone === 'error' ? 'alert' : 'status'}
        >
          <span className={`kpi-ic ${look[t.tone].ic}`} style={{ width: 32, height: 32 }}>
            <Icon name={look[t.tone].icon} size="sm" />
          </span>
          <div style={{ flex: 1, minWidth: 0 }}>
            <p className="t-strong" style={{ fontSize: 13 }}>
              {t.title}
            </p>
            {t.message && (
              <p className="t-cap muted" style={{ fontWeight: 400 }}>
                {t.message}
              </p>
            )}
          </div>
          <Button
            variant="ghost"
            size="sm"
            iconOnly
            icon="x"
            aria-label="Fechar aviso"
            onClick={() => dismissToast(t.id)}
          />
        </div>
      ))}
    </div>
  );
}
