import { useEffect, useMemo, useState } from 'react';
import { Document, Page, pdfjs } from 'react-pdf';
import 'react-pdf/dist/Page/AnnotationLayer.css';
import 'react-pdf/dist/Page/TextLayer.css';
import Modal from './Modal';
import Icone from './Icone';
import { Alerta, Carregando } from './Ui';
import { anexoService } from '../services/servicos';
import { mensagemErro } from '../services/api';
import { useToast } from '../hooks/useAuth';

pdfjs.GlobalWorkerOptions.workerSrc = new URL('pdfjs-dist/build/pdf.worker.min.mjs', import.meta.url).toString();

const ZOOM_MIN = 0.5;
const ZOOM_MAX = 3;

/**
 * Abre um anexo dentro do sistema: PDFs com navegação entre páginas e zoom; imagens com zoom.
 * O arquivo é obtido pela API autenticada (nunca por URL pública).
 */
export default function VisualizadorDocumento({ anexo, aoFechar }) {
  const toast = useToast();
  const [dados, setDados] = useState(null);
  const [urlImagem, setUrlImagem] = useState(null);
  const [erro, setErro] = useState(null);
  const [paginas, setPaginas] = useState(0);
  const [pagina, setPagina] = useState(1);
  const [zoom, setZoom] = useState(1.1);
  const [baixando, setBaixando] = useState(false);

  const ehPdf = anexo?.tipoMime === 'application/pdf' || anexo?.pdf;
  const ehImagem = anexo?.tipoMime?.startsWith('image/');

  useEffect(() => {
    if (!anexo) return undefined;
    let cancelado = false;
    let url = null;
    setDados(null);
    setUrlImagem(null);
    setErro(null);
    setPagina(1);
    setPaginas(0);
    setZoom(ehPdf ? 1.1 : 1);
    anexoService
      .obterBlob(anexo.id)
      .then(async (blob) => {
        if (cancelado) return;
        if (ehPdf) {
          setDados(new Uint8Array(await blob.arrayBuffer()));
        } else {
          url = URL.createObjectURL(blob);
          setUrlImagem(url);
        }
      })
      .catch(async (e) => !cancelado && setErro(await mensagemErro(e, 'Não foi possível abrir o arquivo.')));
    return () => {
      cancelado = true;
      if (url) URL.revokeObjectURL(url);
    };
  }, [anexo, ehPdf]);

  // O objeto "file" precisa ser estável para o react-pdf não recarregar o documento a cada renderização.
  const arquivo = useMemo(() => (dados ? { data: dados.slice() } : null), [dados]);

  const baixar = async () => {
    setBaixando(true);
    try {
      await anexoService.baixar(anexo);
    } catch (e) {
      toast.erro(await mensagemErro(e, 'Falha ao baixar o arquivo.'));
    } finally {
      setBaixando(false);
    }
  };

  const alterarZoom = (delta) => setZoom((z) => Math.min(ZOOM_MAX, Math.max(ZOOM_MIN, +(z + delta).toFixed(2))));

  return (
    <Modal aberto={!!anexo} titulo={anexo?.nomeOriginal || 'Documento'} aoFechar={aoFechar} tamanho="tela" semPadding>
      <div className="pdf-barra">
        <div className="pdf-grupo">
          {ehPdf && (
            <>
              <button className="btn btn-secundario btn-icone" onClick={() => setPagina((p) => Math.max(1, p - 1))} disabled={pagina <= 1} aria-label="Página anterior">
                <Icone nome="esquerda" />
              </button>
              <input
                className="input"
                type="number"
                min={1}
                max={paginas || 1}
                value={pagina}
                aria-label="Página atual"
                onChange={(e) => {
                  const n = Number(e.target.value);
                  if (n >= 1 && n <= paginas) setPagina(n);
                }}
              />
              <span className="texto-suave">de {paginas || '—'}</span>
              <button className="btn btn-secundario btn-icone" onClick={() => setPagina((p) => Math.min(paginas, p + 1))} disabled={pagina >= paginas} aria-label="Próxima página">
                <Icone nome="direita" />
              </button>
            </>
          )}
        </div>
        <div className="pdf-grupo">
          <button className="btn btn-secundario btn-icone" onClick={() => alterarZoom(-0.2)} disabled={zoom <= ZOOM_MIN} aria-label="Reduzir">
            <Icone nome="zoomMenos" />
          </button>
          <span className="texto-suave" style={{ minWidth: 48, textAlign: 'center' }}>{Math.round(zoom * 100)}%</span>
          <button className="btn btn-secundario btn-icone" onClick={() => alterarZoom(0.2)} disabled={zoom >= ZOOM_MAX} aria-label="Ampliar">
            <Icone nome="zoomMais" />
          </button>
          <button className="btn btn-primario" onClick={baixar} disabled={baixando}>
            <Icone nome="baixar" tamanho={16} /> {baixando ? 'Baixando...' : 'Baixar'}
          </button>
        </div>
      </div>

      {erro && (
        <div className="modal-corpo">
          <Alerta>{erro}</Alerta>
        </div>
      )}

      {!erro && ehPdf && (
        <div className="pdf-area">
          {!arquivo ? (
            <Carregando texto="Carregando documento..." />
          ) : (
            <Document
              file={arquivo}
              onLoadSuccess={({ numPages }) => setPaginas(numPages)}
              onLoadError={() => setErro('Não foi possível ler este PDF.')}
              loading={<Carregando texto="Abrindo PDF..." />}
            >
              <Page pageNumber={pagina} scale={zoom} loading={<Carregando texto="Renderizando página..." />} />
            </Document>
          )}
        </div>
      )}

      {!erro && ehImagem && (
        <div className="imagem-area">
          {!urlImagem ? (
            <Carregando texto="Carregando imagem..." />
          ) : (
            <img src={urlImagem} alt={anexo.nomeOriginal} style={{ width: `${zoom * 100}%` }} />
          )}
        </div>
      )}

      {!erro && !ehPdf && !ehImagem && (
        <div className="modal-corpo">
          <Alerta tipo="info">Este tipo de arquivo não pode ser visualizado no navegador. Utilize o botão “Baixar”.</Alerta>
        </div>
      )}
    </Modal>
  );
}
