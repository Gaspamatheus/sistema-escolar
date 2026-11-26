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
import { folgaService } from '../services/servicos';
import { mensagemErro } from '../services/api';
import { formatarData, formatarDataHora, hojeISO } from '../services/formatadores';

export default function FolgasPage() {
  const { usuario } = useAuth();
  const ehDiretora = usuario.perfil === 'DIRETORA';
  const toast = useToast();
  const [params, setParams] = useSearchParams();
  const [filtros, setFiltros] = useState({ status: params.get('status') || '', professorId: '', inicio: '', fim: '' });
  const { dados, carregando, erro, recarregar } = useApi(
    () => folgaService.listar(filtros),
    [filtros.status, filtros.professorId, filtros.inicio, filtros.fim],
  );
  const { professores } = useOpcoes({ professores: ehDiretora });
  const [selecionado, setSelecionado] = useState(null);
  const [form, setForm] = useState(null);
  const [erroForm, setErroForm] = useState(null);
  const [salvando, setSalvando] = useState(false);

  const abrirNova = () => {
    setErroForm(null);
    setForm({ dataFolga: '', motivo: '', arquivo: [] });
  };

  useEffect(() => {
    const id = Number(params.get('id'));
    if (id) {
      folgaService.detalhar(id).then(setSelecionado).catch(async (e) => toast.erro(await mensagemErro(e)));
    }
    if (params.get('nova') && !ehDiretora) abrirNova();
    if (id || params.get('nova')) setParams(filtros.status ? { status: filtros.status } : {}, { replace: true });
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const enviar = async (e) => {
    e.preventDefault();
    setSalvando(true);
    setErroForm(null);
    try {
      await folgaService.solicitar({ ...form, arquivo: form.arquivo[0] });
      toast.sucesso('Solicitação de folga enviada.');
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
        titulo="Solicitações de folga"
        descricao={ehDiretora ? 'Analise os pedidos de folga e consulte o histórico de decisões.' : 'Solicite folgas e acompanhe o resultado.'}
      >
        {!ehDiretora && <button className="btn btn-primario" onClick={abrirNova}><Icone nome="mais" tamanho={16} /> Solicitar folga</button>}
      </CabecalhoPagina>
      <Card semPadding>
        <div style={{ padding: '0 20px' }}>
          <Abas
            ativa={filtros.status}
            aoMudar={(s) => setFiltros({ ...filtros, status: s })}
            abas={[
              { id: '', rotulo: 'Todas' },
              { id: 'PENDENTE', rotulo: 'Pendentes' },
              { id: 'APROVADA', rotulo: 'Aprovadas' },
              { id: 'REPROVADA', rotulo: 'Reprovadas' },
            ]}
          />
        </div>
        <div className="card-corpo filtros" style={{ paddingTop: 0, borderBottom: '1px solid var(--cor-borda)' }}>
          {ehDiretora && (
            <Campo rotulo="Professor(a)">
              <select className="select" value={filtros.professorId} onChange={alterar('professorId')}>
                <option value="">Todos</option>
                {professores.map((p) => <option key={p.id} value={p.id}>{p.nome}</option>)}
              </select>
            </Campo>
          )}
          <Campo rotulo="Data da folga de"><input className="input" type="date" value={filtros.inicio} onChange={alterar('inicio')} /></Campo>
          <Campo rotulo="até"><input className="input" type="date" value={filtros.fim} onChange={alterar('fim')} /></Campo>
        </div>
        <Conteudo carregando={carregando} erro={erro} aoTentarNovamente={recarregar}>
          {dados?.length === 0 ? <Vazio icone="calendario" titulo="Nenhuma solicitação encontrada" /> : (
            <div className="tabela-container">
              <table className="tabela">
                <thead>
                  <tr>{ehDiretora && <th>Professor(a)</th>}<th>Data da folga</th><th>Motivo</th><th>Solicitado em</th><th>Status</th><th /></tr>
                </thead>
                <tbody>
                  {dados?.map((f) => (
                    <tr key={f.id}>
                      {ehDiretora && <td className="negrito">{f.professorNome}</td>}
                      <td className="negrito">{formatarData(f.dataFolga)}</td>
                      <td title={f.motivo}>{f.motivo.slice(0, 70)}{f.motivo.length > 70 ? '…' : ''}</td>
                      <td>{formatarDataHora(f.criadoEm)}</td>
                      <td><StatusBadge status={f.status} /></td>
                      <td className="acoes">
                        <button className={`btn btn-pequeno ${ehDiretora && f.status === 'PENDENTE' ? 'btn-primario' : 'btn-secundario'}`} onClick={() => setSelecionado(f)}>
                          {ehDiretora && f.status === 'PENDENTE' ? 'Analisar' : 'Detalhes'}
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
        tipo="folga"
        podeDecidir={ehDiretora}
        aoDecidir={folgaService.decidir}
        aoFechar={(atualizado) => {
          setSelecionado(null);
          if (atualizado) recarregar();
        }}
      />

      <Modal aberto={!!form} titulo="Solicitar folga" aoFechar={() => setForm(null)} tamanho="grande">
        {form && (
          <form className="form" onSubmit={enviar}>
            {erroForm && <Alerta>{erroForm}</Alerta>}
            <Campo rotulo="Data desejada" obrigatorio>
              <input className="input" type="date" min={hojeISO()} value={form.dataFolga} onChange={(e) => setForm({ ...form, dataFolga: e.target.value })} required />
            </Campo>
            <Campo rotulo="Motivo" obrigatorio><textarea className="textarea" value={form.motivo} onChange={(e) => setForm({ ...form, motivo: e.target.value })} required maxLength={2000} /></Campo>
            <Campo rotulo="Documento anexo (quando necessário)">
              <SeletorArquivos arquivos={form.arquivo} aoMudar={(a) => setForm({ ...form, arquivo: a })} aoErro={toast.erro} />
            </Campo>
            <div className="form-acoes">
              <button type="button" className="btn btn-secundario" onClick={() => setForm(null)}>Cancelar</button>
              <button className="btn btn-primario" disabled={salvando}>{salvando ? 'Enviando...' : 'Enviar solicitação'}</button>
            </div>
          </form>
        )}
      </Modal>
    </>
  );
}
