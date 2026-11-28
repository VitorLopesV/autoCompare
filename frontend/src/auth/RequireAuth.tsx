import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { ScanBar } from '../components/Feedback';
import { useAuth } from './AuthContext';

/** Protege as rotas internas: sem sessão, leva ao login e volta para a página pedida depois. */
export function RequireAuth() {
  const auth = useAuth();
  const location = useLocation();

  if (auth.status === 'checking') {
    return (
      <div className="boot" role="status" aria-label="Verificando sessão">
        <span className="logo">
          <span className="logo-full">
            Auto<span>Compare</span>
          </span>
        </span>
        <ScanBar label="Verificando sessão" />
      </div>
    );
  }

  if (auth.status === 'anonymous') {
    return (
      <Navigate
        to="/login"
        replace
        state={{ from: location.pathname + location.search, expired: auth.expired }}
      />
    );
  }

  return <Outlet />;
}
