import { NavLink, Outlet } from 'react-router-dom';
import { Icon, type IconName } from '../components/Icon';

/** Os três painéis do AutoCompare. Não há painel de Dashboard. */
export const PANELS: { to: string; label: string; icon: IconName }[] = [
  { to: '/veiculos', label: 'Veículos', icon: 'car' },
  { to: '/financeiro', label: 'Financeiro', icon: 'wallet' },
  { to: '/comparador', label: 'Comparador', icon: 'scale' },
];

/**
 * Estrutura das telas: barra lateral no computador, trilho de ícones no tablet
 * e barra superior no celular (o CSS do design system cuida das três).
 */
export function AppLayout() {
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
        </nav>
      </aside>
      <main className="main">
        <div className="container">
          <Outlet />
        </div>
      </main>
    </div>
  );
}
