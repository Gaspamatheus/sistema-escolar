import { useEffect, useState } from 'react';
import Modal from './Modal';
import SeletorArquivos from './SeletorArquivos';
import ListaAnexos from './ListaAnexos';
import StatusBadge from './StatusBadge';
import { Alerta, Campo, Carregando } from './Ui';
import { relatorioService } from '../services/servicos';
import { mensagemErro } from '../services/api';
import { formatarData, formatarDataHora } from '../services/formatadores';
import { useToast } from '../hooks/useAuth';
import { sinalizarNotificacoes } from '../hooks/useNotificacoes';

/** Envio de relatório pelo professor (vinculado a uma solicitação ou avulso). */
export function EnviarRelatorioModal({ aberto, solicitacao, aoFechar, aoEnviar }) {
  const toast = useToast();
  const [titulo, setTitulo] = useState('');
  const [observacao, setObservacao] = useState('');
  const [arquivos, setArquivos] = useState([]);
  const [erro, setErro] = useState(null);
  const [enviando, setEnviando] = useState(false);

  useEffect(() => {
    if (aberto) {
      setTitulo(solicitacao?.titulo || '');
      setObservacao('');
      setArquivos([]);
      setErro(null);
    }
  }, [aberto, solicitacao]);

  const enviar = async (e) => {
    e.preventDefault();
    if (!titulo.trim()) return setErro('Informe o título do relatório.');
    if (!arquivos.length) return setErro('Anexe ao menos um arquivo.');
    setEnviando(true);
    setErro(null);
    try {
      const r = await relatorioService.enviar({ solicitacaoId: solicitacao?.id, titulo, observacao, arquivos });
      toast.sucesso(r.foraDoPrazo ? 'Relatório enviado (fora do prazo).' : 'Relatório enviado com sucesso.');
      aoEnviar?.(r);
      aoFechar();
    } catch (err) {
      setErro(await mensagemErro(err));
    } finally {
      setEnviando(false);
    }
  };

  return (
    <Modal aberto={aberto} titulo={solicitacao ? 'Enviar relatório solicitado' : 'Enviar relatório'} aoFechar={aoFechar} tamanho="grande">
      <form className="form" onSubmit={enviar}>
        {solicitacao && (
          <Alerta tipo={solicitacao.prazoVencido ? 'aviso' : 'info'}>
            <strong>{solicitacao.titulo}</strong> — prazo: {formatarDataHora(solicitacao.prazo)}
            {solicitacao.prazoVencido && '. O prazo já venceu: a entrega será registrada como fora do prazo.'}
          </Alerta>
        )}
        {erro && <Alerta>{erro}</Alerta>}
        <Campo rotulo="Título" obrigatorio>
          <input className="input" value={titulo} maxLength={200} onChange={(e) => setTitulo(e.target.value)} />
        </Campo>
        <Campo rotulo="Observações">
          <textarea className="textarea" value={observacao} maxLength={5000} onChange={(e) => setObservacao(e.target.value)} />
        </Campo>
        <Campo rotulo="Arquivos" obrigatorio>
          <SeletorArquivos multiplo arquivos={arquivos} aoMudar={setArquivos} aoErro={toast.erro} />
        </Campo>
        <div className="form-acoes">
          <button type="button" className="btn btn-secundario" onClick={aoFechar} disabled={enviando}>Cancelar</button>
          <button className="btn btn-primario" disabled={enviando}>{enviando ? 'Enviando...' : 'Enviar relatório'}</button>
        </div>
      </form>
    </Modal>
  );
}

/** Detalhe de um relatório enviado (com anexos visualizáveis). */
export function RelatorioDetalheModal({ relatorioId, aoFechar }) {
  const [relatorio, setRelatorio] = useState(null);
  const [erro, setErro] = useState(null);

  useEffect(() => {
    if (!relatorioId) return;
    setRelatorio(null);
    setErro(null);
    relatorioService.detalhar(relatorioId).then(setRelatorio).catch(async (e) => setErro(await mensagemErro(e)));
  }, [relatorioId]);

  return (
    <Modal aberto={!!relatorioId} titulo="Relatório" aoFechar={aoFechar} tamanho="grande">
      {erro && <Alerta>{erro}</Alerta>}
      {!erro && !relatorio && <Carregando />}
      {relatorio && (
        <div className="form">
          <dl className="detalhes">
            <dt>Título</dt><dd className="negrito">{relatorio.titulo}</dd>
            <dt>Professor(a)</dt><dd>{relatorio.professorNome}</dd>
            <dt>Enviado em</dt>
            <dd>
              {formatarDataHora(relatorio.enviadoEm)}{' '}
              {relatorio.foraDoPrazo && <StatusBadge status="ATRASADO" texto="Fora do prazo" />}
            </dd>
            <dt>Solicitação</dt>
            <dd>{relatorio.solicitacaoTitulo ? `${relatorio.solicitacaoTitulo} (prazo ${formatarDataHora(relatorio.prazo)})` : 'Relatório avulso'}</dd>
            {relatorio.observacao && (<><dt>Observações</dt><dd className="quebra">{relatorio.observacao}</dd></>)}
          </dl>
          <h3>Arquivos</h3>
          <ListaAnexos anexos={relatorio.anexos} />
        </div>
      )}
    </Modal>
  );
}

/**
 * Análise de atestado ou folga pela diretora: mostra os dados e permite aprovar ou reprovar com justificativa.
 * `tipo` = 'atestado' | 'folga'.
 */
export function AnaliseModal({ item, tipo, aoFechar, aoDecidir, podeDecidir }) {
  const toast = useToast();
  const [justificativa, setJustificativa] = useState('');
  const [erro, setErro] = useState(null);
  const [processando, setProcessando] = useState(null);

  useEffect(() => {
    setJustificativa('');
    setErro(null);
  }, [item]);

  if (!item) return null;
  const pendente = item.status === 'PENDENTE';

  const decidir = async (aprovado) => {
    if (!aprovado && !justificativa.trim()) {
      setErro('Informe a justificativa da reprovação.');
      return;
    }
    setProcessando(aprovado ? 'aprovar' : 'reprovar');
    setErro(null);
    try {
      const atualizado = await aoDecidir(item.id, aprovado, justificativa.trim());
      toast.sucesso(aprovado ? 'Solicitação aprovada.' : 'Solicitação reprovada.');
      sinalizarNotificacoes();
      aoFechar(atualizado);
    } catch (e) {
      setErro(await mensagemErro(e));
    } finally {
      setProcessando(null);
    }
  };

  return (
    <Modal
      aberto
      titulo={tipo === 'atestado' ? 'Atestado médico' : 'Solicitação de folga'}
      aoFechar={() => aoFechar()}
      tamanho="grande"
      rodape={
        podeDecidir && pendente ? (
          <>
            <button className="btn btn-perigo" onClick={() => decidir(false)} disabled={!!processando}>
              {processando === 'reprovar' ? 'Reprovando...' : 'Reprovar'}
            </button>
            <button className="btn btn-sucesso" onClick={() => decidir(true)} disabled={!!processando}>
              {processando === 'aprovar' ? 'Aprovando...' : 'Aprovar'}
            </button>
          </>
        ) : null
      }
    >
      <div className="form">
        <dl className="detalhes">
          <dt>Professor(a)</dt><dd className="negrito">{item.professorNome} <span className="texto-fraco">({item.professorMatricula})</span></dd>
          {tipo === 'atestado' ? (
            <>
              <dt>Período</dt><dd>{formatarData(item.dataInicio)} a {formatarData(item.dataFim)}</dd>
              <dt>Enviado em</dt><dd>{formatarDataHora(item.enviadoEm)}</dd>
            </>
          ) : (
            <>
              <dt>Data da folga</dt><dd>{formatarData(item.dataFolga)}</dd>
              <dt>Solicitado em</dt><dd>{formatarDataHora(item.criadoEm)}</dd>
              <dt>Motivo</dt><dd className="quebra">{item.motivo}</dd>
            </>
          )}
          {tipo === 'atestado' && item.observacao && (<><dt>Observação</dt><dd className="quebra">{item.observacao}</dd></>)}
          <dt>Status</dt><dd><StatusBadge status={item.status} /></dd>
          {item.decididoEm && (
            <>
              <dt>Decisão</dt><dd>{formatarDataHora(item.decididoEm)} por {item.decididoPorNome}</dd>
              <dt>Justificativa</dt><dd className="quebra">{item.justificativa || '—'}</dd>
            </>
          )}
        </dl>
        <h3>Documento{tipo === 'folga' ? ' anexo' : ''}</h3>
        <ListaAnexos anexos={item.anexos} vazio="Nenhum documento anexado." />
        {podeDecidir && pendente && (
          <>
            {erro && <Alerta>{erro}</Alerta>}
            <Campo rotulo="Justificativa" ajuda="Obrigatória para reprovação; opcional para aprovação.">
              <textarea className="textarea" value={justificativa} maxLength={2000} onChange={(e) => setJustificativa(e.target.value)} />
            </Campo>
          </>
        )}
      </div>
    </Modal>
  );
}
