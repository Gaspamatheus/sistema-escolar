import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import Icone from '../components/Icone';
import Modal from '../components/Modal';
import SeletorArquivos from '../components/SeletorArquivos';
import StatusBadge from '../components/StatusBadge';
import { AnaliseModal } from '../components/ModaisColaboracao';
import { Abas, Alerta, CabecalhoPagina, Campo, Card, Conteudo, Vazio } from '../components/Ui';
import { useApi } from '../hooks/useApi';
import { useAuth, useToast } from '../hooks/useAuth';
import { useOpcoes } from '../hooks/useOpcoes';
import { atestadoService } from '../services/servicos';
import { mensagemErro } from '../services/api';
import { formatarData, formatarDataHora } from '../services/formatadores';

export default function AtestadosPage() {
  const { usuario } = useAuth();
  const ehDiretora = usuario.perfil === 'DIRETORA';
  const toast = useToast();
  const [params, setParams] = useSearchParams();
  const [filtros, setFiltros] = useState({ status: params.get('status') || '', professorId: '', inicio: '', fim: '' });
  const { dados, carregando, erro, recarregar } = useApi(
    () => atestadoService.listar(filtros),
    [filtros.status, filtros.professorId, filtros.inicio, filtros.fim],
  );
  const { professores } = useOpcoes({ professores: ehDiretora });
  const [selecionado, setSelecionado] = useState(null);
  const [form, setForm] = useState(null);
  const [erroForm, setErroForm] = useState(null);
  const [salvando, setSalvando] = useState(false);

  const abrirNovo = () => {
    setErroForm(null);
    setForm({ dataInicio: '', dataFim: '', observacao: '', arquivo: [] });
  };

  useEffect(() => {
    const id = Number(params.get('id'));
    if (id) {
      atestadoService.detalhar(id).then(setSelecionado).catch(async (e) => toast.erro(await mensagemErro(e)));
    }
    if (params.get('novo') && !ehDiretora) abrirNovo();
    if (id || params.get('novo')) setParams(filtros.status ? { status: filtros.status } : {}, { replace: true });
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const enviar = async (e) => {
    e.preventDefault();
    if (!form.arquivo.length) return setErroForm('Anexe o documento do atestado.');
    setSalvando(true);
    setErroForm(null);
    try {
      await atestadoService.enviar({ ...form, arquivo: form.arquivo[0] });
      toast.sucesso('Atestado enviado para análise da direção.');
      setForm(null);
      recarregar();
    } catch (err) {
      setErroForm(await mensagemErro(err));
    } finally {
      setSalvando(false);
    }
  };

  const alterar = (campo) => (e) => setFiltros({ ...filtros, [campo]: e.target.value });

  return (
    <>
      <CabecalhoPagina
        titulo="Atestados médicos"
        descricao={ehDiretora ? 'Análise dos atestados enviados pelos professores. Documentos de acesso restrito.' : 'Envie seus atestados e acompanhe a análise.'}
      >
        {!ehDiretora && <button className="btn btn-primario" onClick={abrirNovo}><Icone nome="upload" tamanho={16} /> Enviar atestado</button>}
      </CabecalhoPagina>
      <Card semPadding>
        <div style={{ padding: '0 20px' }}>
          <Abas
            ativa={filtros.status}
            aoMudar={(s) => setFiltros({ ...filtros, status: s })}
            abas={[
              { id: '', rotulo: 'Todos' },
              { id: 'PENDENTE', rotulo: 'Pendentes' },
              { id: 'APROVADO', rotulo: 'Aprovados' },
              { id: 'REPROVADO', rotulo: 'Reprovados' },
            ]}
          />
        </div>
        {ehDiretora && (
          <div className="card-corpo filtros" style={{ paddingTop: 0, borderBottom: '1px solid var(--cor-borda)' }}>
            <Campo rotulo="Professor(a)">
              <select className="select" value={filtros.professorId} onChange={alterar('professorId')}>
                <option value="">Todos</option>
                {professores.map((p) => <option key={p.id} value={p.id}>{p.nome}</option>)}
              </select>
            </Campo>
            <Campo rotulo="Enviado de"><input className="input" type="date" value={filtros.inicio} onChange={alterar('inicio')} /></Campo>
            <Campo rotulo="até"><input className="input" type="date" value={filtros.fim} onChange={alterar('fim')} /></Campo>
          </div>
        )}
        <Conteudo carregando={carregando} erro={erro} aoTentarNovamente={recarregar}>
          {dados?.length === 0 ? <Vazio icone="medico" titulo="Nenhum atestado encontrado" /> : (
            <div className="tabela-container">
              <table className="tabela">
                <thead>
                  <tr>{ehDiretora && <th>Professor(a)</th>}<th>Período</th><th>Enviado em</th><th>Status</th><th>Decisão</th><th /></tr>
                </thead>
                <tbody>
                  {dados?.map((a) => (
                    <tr key={a.id}>
                      {ehDiretora && <td className="negrito">{a.professorNome}</td>}
                      <td>{formatarData(a.dataInicio)} a {formatarData(a.dataFim)}</td>
                      <td>{formatarDataHora(a.enviadoEm)}</td>
                      <td><StatusBadge status={a.status} /></td>
                      <td>
                        {a.decididoEm ? (
                          <>
                            <div>{formatarDataHora(a.decididoEm)}</div>
                            {a.justificativa && <div className="texto-fraco" title={a.justificativa}>{a.justificativa.slice(0, 60)}{a.justificativa.length > 60 ? '…' : ''}</div>}
                          </>
                        ) : <span className="texto-fraco">Aguardando</span>}
                      </td>
                      <td className="acoes">
                        <button className={`btn btn-pequeno ${ehDiretora && a.status === 'PENDENTE' ? 'btn-primario' : 'btn-secundario'}`} onClick={() => setSelecionado(a)}>
                          {ehDiretora && a.status === 'PENDENTE' ? 'Analisar' : 'Detalhes'}
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </Conteudo>
      </Card>

      <AnaliseModal
        item={selecionado}
        tipo="atestado"
        podeDecidir={ehDiretora}
        aoDecidir={atestadoService.decidir}
        aoFechar={(atualizado) => {
          setSelecionado(null);
          if (atualizado) recarregar();
        }}
      />

      <Modal aberto={!!form} titulo="Enviar atestado médico" aoFechar={() => setForm(null)} tamanho="grande">
        {form && (
          <form className="form" onSubmit={enviar}>
            {erroForm && <Alerta>{erroForm}</Alerta>}
            <div className="form-linha">
              <Campo rotulo="Início do afastamento" obrigatorio><input className="input" type="date" value={form.dataInicio} onChange={(e) => setForm({ ...form, dataInicio: e.target.value })} required /></Campo>
              <Campo rotulo="Fim do afastamento" obrigatorio><input className="input" type="date" min={form.dataInicio || undefined} value={form.dataFim} onChange={(e) => setForm({ ...form, dataFim: e.target.value })} required /></Campo>
            </div>
            <Campo rotulo="Observação"><textarea className="textarea" value={form.observacao} onChange={(e) => setForm({ ...form, observacao: e.target.value })} maxLength={2000} /></Campo>
            <Campo rotulo="Documento do atestado" obrigatorio>
              <SeletorArquivos aceitar=".pdf,.jpg,.jpeg,.png" arquivos={form.arquivo} aoMudar={(a) => setForm({ ...form, arquivo: a })} aoErro={toast.erro} />
            </Campo>
            <Alerta tipo="info">O documento é confidencial: apenas você e a direção têm acesso.</Alerta>
            <div className="form-acoes">
              <button type="button" className="btn btn-secundario" onClick={() => setForm(null)}>Cancelar</button>
              <button className="btn btn-primario" disabled={salvando}>{salvando ? 'Enviando...' : 'Enviar atestado'}</button>
            </div>
          </form>
        )}
      </Modal>
    </>
  );
}
