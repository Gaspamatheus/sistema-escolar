import { useState } from 'react';
import Icone from './Icone';
import VisualizadorDocumento from './VisualizadorDocumento';
import { formatarTamanho } from '../services/formatadores';
import { anexoService } from '../services/servicos';
import { mensagemErro } from '../services/api';
import { useToast } from '../hooks/useAuth';

export function podeVisualizar(anexo) {
  return anexo?.pdf || anexo?.tipoMime === 'application/pdf' || anexo?.tipoMime?.startsWith('image/');
}

/** Lista de anexos com ações de visualizar (PDF/imagem) e baixar. */
export default function ListaAnexos({ anexos = [], vazio = 'Nenhum arquivo anexado.' }) {
  const toast = useToast();
  const [aberto, setAberto] = useState(null);
  const [baixando, setBaixando] = useState(null);

  const baixar = async (a) => {
    setBaixando(a.id);
    try {
      await anexoService.baixar(a);
    } catch (e) {
      toast.erro(await mensagemErro(e, 'Falha ao baixar o arquivo.'));
    } finally {
      setBaixando(null);
    }
  };

  if (!anexos.length) return <p className="texto-fraco">{vazio}</p>;

  return (
    <>
      <div className="anexos">
        {anexos.map((a) => (
          <div className="anexo" key={a.id}>
            <div className="anexo-info">
              <Icone nome="arquivo" tamanho={18} />
              <div style={{ minWidth: 0 }}>
                <div className="anexo-nome" title={a.nomeOriginal}>{a.nomeOriginal}</div>
                <div className="anexo-tamanho">{formatarTamanho(a.tamanhoBytes)}</div>
              </div>
            </div>
            <div className="anexo-acoes">
              {podeVisualizar(a) && (
                <button className="btn btn-secundario btn-pequeno" onClick={() => setAberto(a)}>
                  <Icone nome="olho" tamanho={15} /> Visualizar
                </button>
              )}
              <button className="btn btn-secundario btn-pequeno" onClick={() => baixar(a)} disabled={baixando === a.id}>
                <Icone nome="baixar" tamanho={15} /> {baixando === a.id ? '...' : 'Baixar'}
              </button>
            </div>
          </div>
        ))}
      </div>
      <VisualizadorDocumento anexo={aberto} aoFechar={() => setAberto(null)} />
    </>
  );
}
