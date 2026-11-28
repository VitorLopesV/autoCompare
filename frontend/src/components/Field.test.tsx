import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { Field, Select, TextInput } from './Field';

describe('campos', () => {
  it('liga o rótulo ao controle e mostra o erro', () => {
    render(
      <Field label="Quilometragem" required error="Use apenas números.">
        <TextInput suffix="km" />
      </Field>,
    );
    const input = screen.getByLabelText(/Quilometragem/);
    expect(input).toHaveAttribute('aria-invalid', 'true');
    expect(input).toHaveAttribute('aria-required', 'true');
    expect(input).toHaveAccessibleDescription('Use apenas números.');
    expect(input).toHaveClass('is-error');
  });

  it('marca campo calculado como somente leitura e campo do anúncio com estilo próprio', () => {
    render(
      <>
        <Field label="Parcela" source="calc">
          <TextInput defaultValue="R$ 2.623,45" />
        </Field>
        <Field label="Cor" source="auto">
          <Select defaultValue="Preto">
            <option>Preto</option>
          </Select>
        </Field>
      </>,
    );
    const parcela = screen.getByLabelText(/Parcela/);
    expect(parcela).toHaveAttribute('readonly');
    expect(parcela).toHaveClass('is-calc');
    expect(screen.getByLabelText(/Cor/)).toHaveClass('is-auto');
    expect(screen.getByText('do anúncio')).toBeInTheDocument();
  });
});
