import { Button } from '../components/Button';
import { Alert, EmptyState } from '../components/Feedback';
import { Modal, useDisclosure } from '../components/Modal';
import { PageHeader } from '../layout/PageHeader';

/** Painel Veículos. Listagem, cadastro, importação e detalhes chegam na #12; histórico geral na #13. */
export function VeiculosPage() {
  const cadastro = useDisclosure();
  const importacao = useDisclosure();

  const actions = (
    <>
      <Button icon="link" onClick={importacao.open}>
        Importar por link
      </Button>
      <Button variant="primary" icon="plus" onClick={cadastro.open}>
        Novo veículo
      </Button>
    </>
  );

  return (
    <div className="page">
      <PageHeader
        title="Veículos"
        summary="Os carros que você está considerando."
        actions={actions}
      />
      <EmptyState
        hero
        icon="car"
        title="Nenhum veículo por aqui ainda"
        actions={
          <>
            <Button onClick={cadastro.open}>Cadastro manual</Button>
            <Button variant="primary" icon="link" onClick={importacao.open}>
              Importar por link
            </Button>
          </>
        }
      >
        Cadastre o primeiro carro que você está considerando. Cole o link do anúncio ou preencha à
        mão: os campos são os mesmos.
      </EmptyState>

      <Modal
        open={cadastro.isOpen}
        onClose={cadastro.close}
        icon="plus"
        title="Novo veículo"
        description="Preencha os dados do anúncio."
        footer={
          <Button variant="ghost" className="ml-auto" onClick={cadastro.close}>
            Fechar
          </Button>
        }
      >
        <Alert tone="info">O formulário de cadastro manual será implementado na issue #12.</Alert>
      </Modal>
      <Modal
        open={importacao.isOpen}
        onClose={importacao.close}
        icon="link"
        tone="blue"
        title="Importar por link"
        description="Cole o link do anúncio para extrair os dados."
        footer={
          <Button variant="ghost" className="ml-auto" onClick={importacao.close}>
            Fechar
          </Button>
        }
      >
        <Alert tone="info">A importação por link será implementada na issue #12.</Alert>
      </Modal>
    </div>
  );
}
