import {
  cloneElement,
  forwardRef,
  isValidElement,
  useId,
  type InputHTMLAttributes,
  type ReactElement,
  type ReactNode,
  type SelectHTMLAttributes,
  type TextareaHTMLAttributes,
} from 'react';
import { Icon, type IconName } from './Icon';
import { CalcMark, SourceHint, type DataSource } from './Values';

type FieldProps = {
  label: ReactNode;
  required?: boolean;
  /** Texto de ajuda abaixo do campo. */
  hint?: ReactNode;
  /** Mensagem de erro; substitui a ajuda e marca o campo como inválido. */
  error?: ReactNode;
  /** De onde veio o dado: digitado pelo usuário, obtido do anúncio ou calculado pelo sistema. */
  source?: DataSource | 'calc';
  /** Um único controle (<TextInput>, <Select>, <TextArea>). Recebe id, aria e estado de erro. */
  children: ReactElement<ControlProps>;
};

type ControlProps = {
  id?: string;
  invalid?: boolean;
  source?: DataSource | 'calc';
  'aria-describedby'?: string;
  'aria-required'?: boolean;
};

export function Field({ label, required, hint, error, source, children }: FieldProps) {
  const id = useId();
  const helpId = `${id}-help`;
  const hasHelp = Boolean(error || hint);
  const control = isValidElement(children)
    ? cloneElement(children, {
        id: children.props.id ?? id,
        invalid: Boolean(error) || children.props.invalid,
        source: children.props.source ?? source,
        'aria-describedby': hasHelp ? helpId : undefined,
        'aria-required': required || undefined,
      })
    : children;
  const controlId = (isValidElement(children) && children.props.id) || id;

  return (
    <div className="field">
      <label className="label" htmlFor={controlId}>
        {label}
        {required && (
          <span className="req" aria-hidden="true">
            *
          </span>
        )}
        {source === 'calc' && <CalcMark />}
        {(source === 'user' || source === 'auto') && <SourceHint source={source} />}
      </label>
      {control}
      {hasHelp && (
        <p id={helpId} className={`help${error ? ' is-err' : source === 'auto' ? ' is-auto' : ''}`}>
          {error && <Icon name="alertCircle" size="xs" />}
          {error || hint}
        </p>
      )}
    </div>
  );
}

function inputClass(
  opts: { invalid?: boolean; source?: DataSource | 'calc'; size?: 'md' | 'sm'; active?: boolean },
  extra?: string,
) {
  return [
    'input',
    opts.size === 'sm' && 'input-sm',
    opts.invalid && 'is-error',
    opts.source === 'auto' && 'is-auto',
    opts.source === 'calc' && 'is-calc',
    opts.active && 'is-active',
    extra,
  ]
    .filter(Boolean)
    .join(' ');
}

type CommonControl = {
  invalid?: boolean;
  source?: DataSource | 'calc';
  inputSize?: 'md' | 'sm';
  /** Destaca o controle quando ele aplica um filtro. */
  active?: boolean;
};

type TextInputProps = Omit<InputHTMLAttributes<HTMLInputElement>, 'size'> &
  CommonControl & {
    /** Texto antes do valor (ex.: "R$"). */
    prefix?: string;
    /** Ícone antes do valor (ex.: busca). */
    prefixIcon?: IconName;
    /** Texto depois do valor (ex.: "km", "%"). */
    suffix?: ReactNode;
  };

export const TextInput = forwardRef<HTMLInputElement, TextInputProps>(function TextInput(
  { invalid, source, inputSize, active, prefix, prefixIcon, suffix, className, readOnly, ...rest },
  ref,
) {
  const hasPrefix = Boolean(prefix || prefixIcon);
  const input = (
    <input
      ref={ref}
      className={inputClass({ invalid, source, size: inputSize, active }, className)}
      aria-invalid={invalid || undefined}
      readOnly={readOnly ?? source === 'calc'}
      {...rest}
    />
  );
  if (!hasPrefix && !suffix) return input;
  return (
    <div className="affix">
      {hasPrefix && (
        <span className="pre">{prefixIcon ? <Icon name={prefixIcon} size="sm" /> : prefix}</span>
      )}
      {input}
      {suffix && <span className="post">{suffix}</span>}
    </div>
  );
});

type SelectProps = Omit<SelectHTMLAttributes<HTMLSelectElement>, 'size'> & CommonControl;

export const Select = forwardRef<HTMLSelectElement, SelectProps>(function Select(
  { invalid, source, inputSize, active, className, children, ...rest },
  ref,
) {
  return (
    <div className="select">
      <select
        ref={ref}
        className={inputClass({ invalid, source, size: inputSize, active }, className)}
        aria-invalid={invalid || undefined}
        {...rest}
      >
        {children}
      </select>
      <Icon name="chevronDown" size="sm" className="chev" />
    </div>
  );
});

type TextAreaProps = TextareaHTMLAttributes<HTMLTextAreaElement> & CommonControl;

export const TextArea = forwardRef<HTMLTextAreaElement, TextAreaProps>(function TextArea(
  { invalid, source, inputSize: _size, active, className, ...rest },
  ref,
) {
  void _size;
  return (
    <textarea
      ref={ref}
      className={inputClass({ invalid, source, active }, className)}
      aria-invalid={invalid || undefined}
      {...rest}
    />
  );
});
