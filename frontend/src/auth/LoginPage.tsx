import { useMutation } from '@tanstack/react-query';
import { useState, type FormEvent } from 'react';
import { Navigate, useLocation, useNavigate } from 'react-router-dom';
import { Button } from '../components/Button';
import { Alert } from '../components/Feedback';
import { Field, TextInput } from '../components/Field';
import { errorMessage } from '../lib/api';
import { useAuth } from './AuthContext';

type FromState = { from?: string; expired?: boolean } | null;

export function LoginPage() {
  const auth = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const fromState = location.state as FromState;
  const from = fromState?.from && fromState.from !== '/login' ? fromState.from : '/veiculos';

  const [email, setEmail] = useState('');
  const [senha, setSenha] = useState('');
  const [showSenha, setShowSenha] = useState(false);
  const [touched, setTouched] = useState(false);

  const mutation = useMutation({
    mutationFn: () => auth.login(email.trim(), senha),
    meta: { silent: true },
    onSuccess: () => navigate(from, { replace: true }),
  });

  if (auth.status === 'authenticated') return <Navigate to={from} replace />;

  const emailError =
    touched && !/^\S+@\S+\.\S+$/.test(email.trim()) ? 'Informe um e-mail válido.' : undefined;
  const senhaError = touched && !senha ? 'Informe a senha.' : undefined;

  function submit(e: FormEvent) {
    e.preventDefault();
    setTouched(true);
    if (!/^\S+@\S+\.\S+$/.test(email.trim()) || !senha) return;
    mutation.mutate();
  }

  return (
    <div className="login-page scrim">
      <main className="login-card card fade-in" aria-labelledby="login-title">
        <div className="login-brand">
          <span className="logo" aria-hidden="true">
            <span className="logo-full">
              Auto<span>Compare</span>
            </span>
          </span>
          <h1 id="login-title" className="t-page">
            Entrar
          </h1>
          <p className="muted">
            Acompanhe os carros que você está considerando, simule o financiamento e compare.
          </p>
        </div>

        {fromState?.expired && !mutation.isError && (
          <Alert tone="warn">Sua sessão expirou. Entre de novo para continuar de onde parou.</Alert>
        )}
        {mutation.isError && <Alert tone="err">{errorMessage(mutation.error)}</Alert>}

        <form className="login-form" onSubmit={submit} noValidate>
          <Field label="E-mail" required error={emailError}>
            <TextInput
              type="email"
              name="email"
              autoComplete="email"
              inputMode="email"
              prefixIcon="mail"
              placeholder="voce@exemplo.com"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              autoFocus
            />
          </Field>
          <div className="login-pass">
            <Field label="Senha" required error={senhaError}>
              <TextInput
                type={showSenha ? 'text' : 'password'}
                name="senha"
                autoComplete="current-password"
                prefixIcon="lock"
                value={senha}
                onChange={(e) => setSenha(e.target.value)}
              />
            </Field>
            <Button
              variant="ghost"
              size="sm"
              iconOnly
              icon={showSenha ? 'eyeOff' : 'eye'}
              className="login-eye"
              aria-label={showSenha ? 'Ocultar senha' : 'Mostrar senha'}
              aria-pressed={showSenha}
              onClick={() => setShowSenha((v) => !v)}
            />
          </div>
          <Button
            type="submit"
            variant="primary"
            block
            loading={mutation.isPending}
            loadingText="Entrando…"
          >
            Entrar
          </Button>
        </form>

        {import.meta.env.VITE_API_MOCK === 'true' && (
          <p className="t-cap subtle login-note">
            Modo de demonstração: a API é simulada no navegador e qualquer e-mail com senha entra.
          </p>
        )}
      </main>
    </div>
  );
}
