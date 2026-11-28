import { useState, type FormEvent } from 'react';
import { Button } from '../../components/Button';
import { Alert } from '../../components/Feedback';
import { Field, TextInput } from '../../components/Field';
import { Modal } from '../../components/Modal';
import { errorMessage } from '../../lib/api';
import { toInputText } from '../../lib/number';
import { useImportarAnuncio } from './api';
import { VeiculoFormModal, type Rascunho } from './VeiculoFormModal';
import { FORM_VAZIO } from './VeiculoForm';
import type { ImportacaoResposta, Veiculo } from './types';

function rascunhoDaImportacao(r: ImportacaoResposta, link: string): Rascunho {
  const d = r.rascunho;
  return {
    valores: {
      ...FORM_VAZIO,
      marca: d.marca ?? '',
      modelo: d.modelo ?? '',
      versao: d.versao ?? '',
      ano: toInputText(d.ano),
      cambio: d.cambio ?? '',
      combustivel: d.combustivel ?? '',
      quilometragem: toInputText(d.quilometragem),
      cor: d.cor ?? '',
      valorAnunciado: toInputText(d.valorAnunciado),
      vendedor: d.vendedor ?? '',
      linkAnuncio: d.linkAnuncio ?? link,
      localizacao: d.localizacao ?? '',
    },
    camposAutomaticos: r.camposAutomaticos,
    fotos: r.fotos,
    aviso: r.avisos.length > 0 ? r.avisos.join(' ') : undefined,
  };
}

/**
 * Importação por link: o usuário cola o link, vê o carregamento e revisa os dados no formulário
 * antes de salvar. Se a leitura falhar, segue no cadastro manual com o link já preenchido.
 */
export function ImportarModal({
  open,
  onClose,
  onSalvo,
}: {
  open: boolean;
  onClose: () => void;
  onSalvo?: (veiculo: Veiculo) => void;
}) {
  const importar = useImportarAnuncio();
  const [link, setLink] = useState('');
  const [erroLink, setErroLink] = useState<string>();
  const [rascunho, setRascunho] = useState<Rascunho | null>(null);

  const fechar = () => {
    setRascunho(null);
    setLink('');
    setErroLink(undefined);
    importar.reset();
    onClose();
  };

  const enviar = (e: FormEvent) => {
    e.preventDefault();
    const url = link.trim();
    if (!/^https?:\/\/\S+$/i.test(url)) {
      setErroLink('Cole o endereço completo do anúncio, começando com http:// ou https://.');
      return;
    }
    setErroLink(undefined);
    importar.mutate(url, {
      onSuccess: (resposta) => setRascunho(rascunhoDaImportacao(resposta, url)),
    });
  };

  const seguirManual = () =>
    setRascunho({
      valores: { ...FORM_VAZIO, linkAnuncio: link.trim() },
      camposAutomaticos: [],
      fotos: [],
    });

  if (rascunho) {
    return <VeiculoFormModal open={open} onClose={fechar} rascunho={rascunho} onSalvo={onSalvo} />;
  }

  return (
    <Modal
      open={open}
      onClose={fechar}
      size="md"
      icon="link"
      tone="blue"
      title="Importar por link"
      description="Cole o link do anúncio para extrair os dados."
      dismissible={!importar.isPending}
    >
      <form onSubmit={enviar} noValidate className="veiculo-form">
        <Field label="Link do anúncio" required error={erroLink}>
          <TextInput
            type="url"
            inputMode="url"
            placeholder="https://..."
            value={link}
            onChange={(e) => setLink(e.target.value)}
            data-autofocus
            disabled={importar.isPending}
          />
        </Field>
        <Alert tone="info">
          Ao colar o link de um anúncio da <strong>OLX</strong> ou da <strong>Napista</strong>, os
          dados do veículo e as fotos são preenchidos automaticamente. Confira tudo antes de salvar.
        </Alert>

        {importar.isError && (
          <Alert tone="warn">
            <strong>Não foi possível ler esse anúncio.</strong> {errorMessage(importar.error)} Você
            pode continuar no cadastro manual: o link já vai preenchido.
          </Alert>
        )}

        <div className="form-actions">
          {importar.isError && (
            <Button variant="secondary" onClick={seguirManual}>
              Cadastrar manualmente
            </Button>
          )}
          <Button
            variant="ghost"
            className="ml-auto"
            onClick={fechar}
            disabled={importar.isPending}
          >
            Cancelar
          </Button>
          <Button
            type="submit"
            variant="primary"
            icon="sparkle"
            loading={importar.isPending}
            loadingText="Lendo o anúncio…"
          >
            Importar dados
          </Button>
        </div>
      </form>
    </Modal>
  );
}
