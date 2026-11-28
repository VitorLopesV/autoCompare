import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it } from 'vitest';
import { Button } from './Button';
import { TextInput } from './Field';
import { Modal, useDisclosure } from './Modal';

function Harness({ dismissible = true }: { dismissible?: boolean }) {
  const m = useDisclosure();
  return (
    <>
      <Button onClick={m.open}>Abrir</Button>
      <Modal
        open={m.isOpen}
        onClose={m.close}
        title="Novo veículo"
        description="Preencha os dados."
        dismissible={dismissible}
        footer={<Button onClick={m.close}>Salvar</Button>}
      >
        <TextInput aria-label="Marca" />
      </Modal>
    </>
  );
}

describe('Modal', () => {
  it('abre como diálogo acessível e foca o primeiro campo', async () => {
    const user = userEvent.setup();
    render(<Harness />);
    await user.click(screen.getByRole('button', { name: 'Abrir' }));
    const dialog = screen.getByRole('dialog', { name: 'Novo veículo' });
    expect(dialog).toHaveAttribute('aria-modal', 'true');
    expect(dialog).toHaveAccessibleDescription('Preencha os dados.');
    expect(screen.getByLabelText('Marca')).toHaveFocus();
  });

  it('fecha com Esc e devolve o foco para quem abriu', async () => {
    const user = userEvent.setup();
    render(<Harness />);
    const trigger = screen.getByRole('button', { name: 'Abrir' });
    await user.click(trigger);
    await user.keyboard('{Escape}');
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
    expect(trigger).toHaveFocus();
  });

  it('fecha pelo botão Fechar e pelo clique fora', async () => {
    const user = userEvent.setup();
    render(<Harness />);
    await user.click(screen.getByRole('button', { name: 'Abrir' }));
    await user.click(screen.getByRole('button', { name: 'Fechar' }));
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Abrir' }));
    await user.click(document.querySelector('.modal-layer')!);
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });

  it('mantém o foco dentro do modal com Tab', async () => {
    const user = userEvent.setup();
    render(<Harness />);
    await user.click(screen.getByRole('button', { name: 'Abrir' }));
    await user.tab();
    expect(screen.getByRole('button', { name: 'Salvar' })).toHaveFocus();
    await user.tab();
    expect(screen.getByRole('button', { name: 'Fechar' })).toHaveFocus();
    await user.tab({ shift: true });
    expect(screen.getByRole('button', { name: 'Salvar' })).toHaveFocus();
  });

  it('não fecha por Esc quando não pode ser dispensado', async () => {
    const user = userEvent.setup();
    render(<Harness dismissible={false} />);
    await user.click(screen.getByRole('button', { name: 'Abrir' }));
    await user.keyboard('{Escape}');
    expect(screen.getByRole('dialog')).toBeInTheDocument();
  });
});
