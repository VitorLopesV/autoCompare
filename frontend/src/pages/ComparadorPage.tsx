import { Link } from 'react-router-dom';
import { buttonClass } from '../components/Button';
import { EmptyState } from '../components/Feedback';
import { PageHeader } from '../layout/PageHeader';

/** Painel Comparador. Seleção, comparação e ranking chegam na #16. */
export function ComparadorPage() {
  return (
    <div className="page">
      <PageHeader
        title="Comparador"
        summary="Compare veículos lado a lado, com destaques ou pontuação."
      />
      <EmptyState
        hero
        icon="scale"
        title="Escolha os veículos para comparar"
        actions={
          <Link to="/veiculos" className={buttonClass({ variant: 'primary' })}>
            Ver veículos
          </Link>
        }
      >
        A comparação começa com 2 veículos. Não há limite máximo.
      </EmptyState>
    </div>
  );
}
