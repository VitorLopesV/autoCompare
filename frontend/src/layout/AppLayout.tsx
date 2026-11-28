import { NavLink, Outlet } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';
import { Button } from '../components/Button';
import { Icon, type IconName } from '../components/Icon';

/** Os três painéis do AutoCompare. Não há painel de Dashboard. */
export const PANELS: { to: string; label: string; icon: IconName }[] = [
  { to: '/veiculos', label: 'Veículos', icon: 'car' },
  { to: '/financeiro', label: 'Financeiro', icon: 'wallet' },
  { to: '/comparador', label: 'Comparador', icon: 'scale' },
];

function initials(nome: string) {
  const parts = nome.trim().split(/\s+/);
  return (
    ((parts[0]?.[0] ?? '') + (parts.length > 1 ? parts[parts.length - 1][0] : '')).toUpperCase() ||
    '?'
  );
}

/**
 * Estrutura das telas internas: barra lateral no computador, trilho de ícones no tablet
 * e barra superior no celular (o CSS do design system cuida das três).
 */
export function AppLayout() {
  const auth = useAuth();
  const user = auth.status === 'authenticated' ? auth.user : null;

  return (
    <div className="app">
      <aside className="side">
        <NavLink to="/veiculos" className="logo" aria-label="AutoCompare, painel Veículos">
          <span className="logo-full">
            Auto<span>Compare</span>
          </span>
          <span className="logo-short" aria-hidden="true">
            AC
          </span>
        </NavLink>
        <nav className="nav" aria-label="Painéis">
          {PANELS.map((p) => (
            <NavLink
              key={p.to}
              to={p.to}
              className={({ isActive }) => `nav-item${isActive ? ' is-active' : ''}`}
              title={p.label}
            >
              <Icon name={p.icon} />
              <span className="nav-text">{p.label}</span>
            </NavLink>
          ))}
          <Button
            variant="ghost"
            iconOnly
            icon="logOut"
            className="show-sm"
            aria-label="Sair"
            onClick={() => void auth.logout()}
          />
        </nav>
        <div className="side-foot">
          {user && (
            <div className="side-user">
              <span className="avatar" aria-hidden="true">
                {initials(user.nome)}
              </span>
              <div className="side-user-text">
                <p className="t-strong ellipsis" style={{ fontSize: 13 }}>
                  {user.nome}
                </p>
                <p className="t-cap subtle ellipsis">{user.email}</p>
              </div>
              <Button
                variant="ghost"
                size="sm"
                iconOnly
                icon="logOut"
                aria-label="Sair"
                title="Sair"
                onClick={() => void auth.logout()}
              />
            </div>
          )}
        </div>
      </aside>
      <main className="main">
        <div className="container">
          <Outlet />
        </div>
      </main>
    </div>
  );
}
