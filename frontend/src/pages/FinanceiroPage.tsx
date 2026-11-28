import { Button } from '../components/Button';
import { Alert, EmptyState } from '../components/Feedback';
import { Modal, useDisclosure } from '../components/Modal';
import { PageHeader } from '../layout/PageHeader';

/** Painel Financeiro. Registros e instituições chegam na #14; comparação financeira na #15. */
export function FinanceiroPage() {
  const simulacao = useDisclosure();
  const proposta = useDisclosure();

  return (
    <div className="page">
      <PageHeader
        title="Financeiro"
        summary="Simulações e propostas de financiamento em uma lista só."
        actions={
          <>
            <Button icon="mail" onClick={proposta.open}>
              Registrar proposta
            </Button>
            <Button variant="primary" icon="calculator" onClick={simulacao.open}>
              Nova simulação
            </Button>
          </>
        }
      />
      <EmptyState
        hero
        icon="calculator"
        title="Simule um financiamento"
        actions={
          <>
            <Button onClick={proposta.open}>Registrar proposta</Button>
            <Button variant="primary" onClick={simulacao.open}>
              Nova simulação
            </Button>
          </>
        }
      >
        Ou registre a proposta que você recebeu do banco. O veículo é opcional.
      </EmptyState>

      <Modal
        open={simulacao.isOpen}
        onClose={simulacao.close}
        icon="calculator"
        title="Nova simulação"
        description="Informe os dados e veja os resultados calculados."
        size="lg"
        footer={
          <Button variant="ghost" className="ml-auto" onClick={simulacao.close}>
            Fechar
          </Button>
        }
      >
        <Alert tone="info">A simulação própria será implementada na issue #14.</Alert>
      </Modal>
      <Modal
        open={proposta.isOpen}
        onClose={proposta.close}
        icon="mail"
        title="Registrar proposta recebida"
        size="lg"
        footer={
          <Button variant="ghost" className="ml-auto" onClick={proposta.close}>
            Fechar
          </Button>
        }
      >
        <Alert tone="info">O registro de propostas será implementado na issue #14.</Alert>
      </Modal>
    </div>
  );
}
