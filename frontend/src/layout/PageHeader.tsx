import { useEffect, type ReactNode } from 'react';

/** Cabeçalho de painel: título, resumo e ações (primária por último). Também atualiza o título da aba. */
export function PageHeader({
  title,
  summary,
  actions,
}: {
  title: string;
  summary?: ReactNode;
  actions?: ReactNode;
}) {
  useEffect(() => {
    document.title = `${title} · AutoCompare`;
  }, [title]);

  return (
    <header className="page-head">
      <div className="page-head-text">
        <h1 className="t-page">{title}</h1>
        {summary && <p className="muted">{summary}</p>}
      </div>
      {actions && <div className="page-head-actions">{actions}</div>}
    </header>
  );
}
