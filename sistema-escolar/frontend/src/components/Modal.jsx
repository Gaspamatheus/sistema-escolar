import { useEffect } from 'react';
import Icone from './Icone';

export default function Modal({ titulo, aberto, aoFechar, children, rodape, tamanho = '', semPadding = false }) {
  useEffect(() => {
    if (!aberto) return undefined;
    const aoTeclar = (e) => e.key === 'Escape' && aoFechar?.();
    document.addEventListener('keydown', aoTeclar);
    const overflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    return () => {
      document.removeEventListener('keydown', aoTeclar);
      document.body.style.overflow = overflow;
    };
  }, [aberto, aoFechar]);

  if (!aberto) return null;
  return (
    <div className="modal-fundo" onMouseDown={(e) => e.target === e.currentTarget && aoFechar?.()}>
      <div className={`modal ${tamanho ? `modal-${tamanho}` : ''}`} role="dialog" aria-modal="true" aria-label={titulo}>
        <div className="modal-cabecalho">
          <h2>{titulo}</h2>
          <button className="btn btn-fantasma btn-icone" onClick={aoFechar} aria-label="Fechar">
            <Icone nome="fechar" />
          </button>
        </div>
        {semPadding ? children : <div className="modal-corpo">{children}</div>}
        {rodape && <div className="modal-rodape">{rodape}</div>}
      </div>
    </div>
  );
}

/** Diálogo de confirmação para ações destrutivas ou irreversíveis. */
export function Confirmacao({ aberto, titulo, mensagem, textoConfirmar = 'Confirmar', perigo = false, processando, aoConfirmar, aoFechar }) {
  return (
    <Modal
      aberto={aberto}
      titulo={titulo}
      aoFechar={aoFechar}
      rodape={
        <>
          <button className="btn btn-secundario" onClick={aoFechar} disabled={processando}>
            Cancelar
          </button>
          <button className={`btn ${perigo ? 'btn-perigo' : 'btn-primario'}`} onClick={aoConfirmar} disabled={processando}>
            {processando ? 'Processando...' : textoConfirmar}
          </button>
        </>
      }
    >
      <p>{mensagem}</p>
    </Modal>
  );
}
