import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import Icone from '../components/Icone';
import Modal from '../components/Modal';
import StatusBadge from '../components/StatusBadge';
import { EnviarRelatorioModal } from '../components/ModaisColaboracao';
import { Alerta, CabecalhoPagina, Campo, Card, Conteudo, SelecaoMultipla, Vazio } from '../components/Ui';
import { useApi } from '../hooks/useApi';
import { useAuth, useToast } from '../hooks/useAuth';
import { useOpcoes } from '../hooks/useOpcoes';
import { solicitacaoRelatorioService } from '../services/servicos';
import { mensagemErro } from '../services/api';
import { formatarDataHora } from '../services/formatadores';

function agoraLocal(horasAFrente = 0) {
  const d = new Date(Date.now() + horasAFrente * 3600000);
  const p = (n) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}T${p(d.getHours())}:${p(d.getMinutes())}`;
}

export default function SolicitacoesRelatorioPage() {
  const { usuario } = useAuth();
  return usuario.perfil === 'DIRETORA' ? <VisaoDiretora /> : <VisaoProfessor />;
}

function VisaoDiretora() {
  const toast = useToast();
  const [params, setParams] = useSearchParams();
  const { dados, carregando, erro, recarregar } = useApi(() => solicitacaoRelatorioService.listar(), []);
  const atrasos = useApi(() => solicitacaoRelatorioService.atrasos(), []);
  const { professores } = useOpcoes({ professores: true, apenasAtivos: true });
  const [form, setForm] = useState(null);
  const [erroForm, setErroForm] = useState(null);
  const [salvando, setSalvando] = useState(false);

  const abrirNova = () => {
    setErroForm(null);
    setForm({ titulo: '', descricao: '', prazo: agoraLocal(24 * 7), professorIds: [] });
  };

  useEffect(() => {
    if (params.get('nova')) {
      abrirNova();
      setParams({}, { replace: true });
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const salvar = async (e) => {
    e.preventDefault();
    if (!form.professorIds.length) return setErroForm('Selecione ao menos um professor destinatário.');
    setSalvando(true);
    setErroForm(null);
    try {
      await solicitacaoRelatorioService.criar(form);
      toast.sucesso('Solicitação criada. Os professores selecionados foram notificados.');
      setForm(null);
      recarregar();
      atrasos.recarregar();
    } catch (err) {
      setErroForm(await mensagemErro(err));
    } finally {
      setSalvando(false);
    }
  };

  return (
    <>
      <CabecalhoPagina titulo="Solicitações de relatórios" descricao="Defina prazos, destinatários e acompanhe as entregas.">
        <button className="btn btn-primario" onClick={abrirNova}><Icone nome="mais" tamanho={16} /> Nova solicitação</button>
      </CabecalhoPagina>

      {atrasos.dados?.length > 0 && (
        <Card titulo="Entregas atrasadas" descricao="Professores que não enviaram o relatório dentro do prazo" semPadding className="mb">
          <div className="tabela-container">
            <table className="tabela">
              <thead><tr><th>Professor(a)</th><th>Solicitação</th><th>Prazo</th><th>Atraso</th></tr></thead>
              <tbody>
                {atrasos.dados.map((a) => (
                  <tr key={`${a.solicitacaoId}-${a.professorId}`} className="linha-atrasada">
                    <td className="negrito">{a.professorNome}</td>
                    <td><Link to={`/relatorios/solicitacoes/${a.solicitacaoId}`}>{a.solicitacaoTitulo}</Link></td>
                    <td>{formatarDataHora(a.prazo)}</td>
                    <td><StatusBadge status="ATRASADO" texto={a.diasAtraso > 0 ? `${a.diasAtraso} dia(s)` : 'Venceu hoje'} /></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </Card>
      )}

      <Card titulo="Todas as solicitações" semPadding>
        <Conteudo carregando={carregando} erro={erro} aoTentarNovamente={recarregar}>
          {dados?.length === 0 ? <Vazio icone="prancheta" titulo="Nenhuma solicitação criada" /> : (
            <div className="tabela-container">
              <table className="tabela">
                <thead><tr><th>Solicitação</th><th>Prazo</th><th>Entregues</th><th>Pendentes</th><th>Atrasados</th><th>Progresso</th><th /></tr></thead>
                <tbody>
                  {dados?.map((s) => (
                    <tr key={s.id} className={s.totalAtrasados > 0 ? 'linha-atrasada' : ''}>
                      <td><div className="negrito">{s.titulo}</div><div className="texto-fraco">Criada em {formatarDataHora(s.criadoEm)}</div></td>
                      <td>{formatarDataHora(s.prazo)} {s.prazoVencido && <div className="texto-fraco">prazo encerrado</div>}</td>
                      <td><span className="texto-sucesso negrito">{s.totalEntregues}</span></td>
                      <td>{s.totalPendentes}</td>
                      <td>{s.totalAtrasados > 0 ? <StatusBadge status="ATRASADO" texto={String(s.totalAtrasados)} /> : 0}</td>
                      <td style={{ minWidth: 120 }}>
                        <div className="progresso"><div style={{ width: `${s.totalDestinatarios ? (100 * s.totalEntregues) / s.totalDestinatarios : 0}%` }} /></div>
                        <div className="texto-fraco">{s.totalEntregues}/{s.totalDestinatarios}</div>
                      </td>
                      <td className="acoes"><Link className="btn btn-secundario btn-pequeno" to={`/relatorios/solicitacoes/${s.id}`}>Acompanhar</Link></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </Conteudo>
      </Card>

      <Modal aberto={!!form} titulo="Nova solicitação de relatório" aoFechar={() => setForm(null)} tamanho="grande">
        {form && (
          <form className="form" onSubmit={salvar}>
            {erroForm && <Alerta>{erroForm}</Alerta>}
            <Campo rotulo="Título" obrigatorio><input className="input" value={form.titulo} onChange={(e) => setForm({ ...form, titulo: e.target.value })} required maxLength={200} /></Campo>
            <Campo rotulo="Descrição e orientações">
              <textarea className="textarea" value={form.descricao} onChange={(e) => setForm({ ...form, descricao: e.target.value })} maxLength={5000} />
            </Campo>
            <Campo rotulo="Prazo final de entrega" obrigatorio>
              <input className="input" type="datetime-local" min={agoraLocal()} value={form.prazo} onChange={(e) => setForm({ ...form, prazo: e.target.value })} required />
            </Campo>
            <Campo rotulo="Professores destinatários" obrigatorio>
              <SelecaoMultipla
                itens={professores}
                selecionados={form.professorIds}
                aoMudar={(ids) => setForm({ ...form, professorIds: ids })}
                rotulo={(p) => `${p.nome} (${p.matricula})${p.setores.length ? ` — ${p.setores.map((s) => s.nome).join(', ')}` : ''}`}
                vazio="Nenhum professor ativo cadastrado."
              />
            </Campo>
            <div className="form-acoes">
              <button type="button" className="btn btn-secundario" onClick={() => setForm(null)}>Cancelar</button>
              <button className="btn btn-primario" disabled={salvando}>{salvando ? 'Criando...' : 'Criar solicitação'}</button>
            </div>
          </form>
        )}
      </Modal>
    </>
  );
}

function VisaoProfessor() {
  const { dados, carregando, erro, recarregar } = useApi(() => solicitacaoRelatorioService.listar(), []);
  const [enviarPara, setEnviarPara] = useState(null);

  return (
    <>
      <CabecalhoPagina titulo="Relatórios solicitados" descricao="Solicitações da direção direcionadas a você e os respectivos prazos." />
      <Card semPadding>
        <Conteudo carregando={carregando} erro={erro} aoTentarNovamente={recarregar}>
          {dados?.length === 0 ? <Vazio icone="prancheta" titulo="Nenhuma solicitação recebida" /> : (
            <div className="tabela-container">
              <table className="tabela">
                <thead><tr><th>Solicitação</th><th>Prazo</th><th>Situação</th><th /></tr></thead>
                <tbody>
                  {dados?.map((s) => (
                    <tr key={s.id} className={s.meuStatus === 'ATRASADO' ? 'linha-atrasada' : ''}>
                      <td><Link to={`/relatorios/solicitacoes/${s.id}`} className="negrito">{s.titulo}</Link><div className="texto-fraco">Solicitado por {s.criadoPorNome}</div></td>
                      <td>{formatarDataHora(s.prazo)}</td>
                      <td><StatusBadge status={s.meuStatus} /></td>
                      <td className="acoes">
                        {s.meuStatus === 'ENTREGUE' ? (
                          <Link className="btn btn-secundario btn-pequeno" to={`/relatorios/solicitacoes/${s.id}`}>Ver entrega</Link>
                        ) : (
                          <button className="btn btn-primario btn-pequeno" onClick={() => setEnviarPara(s)}>Enviar relatório</button>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </Conteudo>
      </Card>
      <EnviarRelatorioModal aberto={!!enviarPara} solicitacao={enviarPara} aoFechar={() => setEnviarPara(null)} aoEnviar={recarregar} />
    </>
  );
}
