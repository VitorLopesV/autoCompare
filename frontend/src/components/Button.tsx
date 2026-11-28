import { forwardRef, type ButtonHTMLAttributes, type ReactNode } from 'react';
import { Icon, type IconName } from './Icon';

export type ButtonVariant = 'primary' | 'secondary' | 'ghost' | 'danger' | 'danger-soft';

type Options = {
  variant?: ButtonVariant;
  size?: 'md' | 'sm';
  block?: boolean;
  iconOnly?: boolean;
};

/** Classes do botão do design system, para usar também em <Link>. */
export function buttonClass(
  { variant = 'secondary', size = 'md', block, iconOnly }: Options = {},
  extra?: string,
) {
  return [
    'btn',
    `btn-${variant}`,
    size === 'sm' && 'btn-sm',
    block && 'btn-block',
    iconOnly && 'btn-icon',
    extra,
  ]
    .filter(Boolean)
    .join(' ');
}

type ButtonProps = ButtonHTMLAttributes<HTMLButtonElement> &
  Options & {
    icon?: IconName;
    /** Mostra o giro de carregamento, desabilita o botão e troca o texto, se `loadingText` vier. */
    loading?: boolean;
    loadingText?: ReactNode;
  };

export const Button = forwardRef<HTMLButtonElement, ButtonProps>(function Button(
  {
    variant,
    size,
    block,
    iconOnly,
    icon,
    loading,
    loadingText,
    className,
    children,
    disabled,
    type = 'button',
    ...rest
  },
  ref,
) {
  const iconSize = size === 'sm' || !iconOnly ? 'sm' : 'md';
  return (
    <button
      ref={ref}
      type={type}
      className={buttonClass({ variant, size, block, iconOnly }, className)}
      disabled={disabled || loading}
      aria-busy={loading || undefined}
      {...rest}
    >
      {loading ? (
        <Icon name="spinner" size="sm" className="spin" />
      ) : (
        icon && <Icon name={icon} size={iconSize} />
      )}
      {loading && loadingText ? loadingText : children}
    </button>
  );
});
