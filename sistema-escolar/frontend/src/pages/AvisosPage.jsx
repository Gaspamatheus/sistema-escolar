import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import Icone from '../components/Icone';
import Modal from '../components/Modal';
import SeletorArquivos from '../components/SeletorArquivos';
import StatusBadge from '../components/StatusBadge';
import { Alerta, CabecalhoPagina, Campo, Card, Conteudo, Vazio } from '../components/Ui';
import { useApi } from '../hooks/useApi';
import { useAuth, useToast } from '../hooks/useAuth';
import { avisoService } from '../services/servicos';
import { mensagemErro } from '../services/api';
import { formatarDataHora } from '../services/formatadores';

export default function AvisosPage() {
  const { usuario } = useAuth();
  const ehDiretora = usuario.perfil === 'DIRETORA';
  const toast = useToast();
  const [params, setParams] = useSearchParams();
  const [busca, setBusca] = useState('');
  const { dados, carregando, erro, recarregar } = useApi(() => avisoService.listar(busca), [busca]);
  const [novo, setNovo] = useState(false);
  const [form, setForm] = useState({ titulo: '', conteudo: '', arquivos: [] });
  const [erroForm, setErroForm] = useState(null);
  const [salvando, setSalvando] = useState(false);

  useEffect(() => {
    if (ehDiretora && params.get('novo')) {
      abrirNovo();
      setParams({}, { replace: true });
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  function abrirNovo() {
    setForm({ titulo: '', conteudo: '', arquivos: [] });
    setErroForm(null);
    setNovo(true);
  }

  const publicar = async (e) => {
    e.preventDefault();
    setSalvando(true);
    setErroForm(null);
    try {
      await avisoService.publicar(form);
      toast.sucesso('Aviso publicado. Os professores ativos foram notificados.');
      setNovo(false);
      recarregar();
    } catch (err) {
      setErroForm(await mensagemErro(err));
    } finally {
      setSalvando(false);
    }
  };

  return (
    <>
      <CabecalhoPagina titulo="Avisos" descricao={ehDiretora ? 'Comunicados publicados para todos os professores ativos.' : 'Comunicados da direção. Abra um aviso para lê-lo.'}>
        {ehDiretora && <button className="btn btn-primario" onClick={abrirNovo}><Icone nome="mais" tamanho={16} /> Novo aviso</button>}
      </CabecalhoPagina>
      <Card semPadding>
        <div className="card-corpo" style={{ borderBottom: '1px solid var(--cor-borda)' }}>
          <input className="input" placeholder="Pesquisar avisos por título ou conteúdo..." value={busca} onChange={(e) => setBusca(e.target.value)} />
        </div>
        <Conteudo carregando={carregando} erro={erro} aoTentarNovamente={recarregar}>
          {dados?.length === 0 ? <Vazio icone="megafone" titulo="Nenhum aviso encontrado" /> : (
            <div>
              {dados?.map((a) => (
                <Link key={a.id} to={`/avisos/${a.id}`} className={`aviso-card ${!ehDiretora && !a.lido ? 'nao-lido' : ''}`}>
                  <div className="aviso-card-topo">
                    <h3 className="lista-item-titulo">{a.titulo}</h3>
                    {ehDiretora ? (
                      <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexShrink: 0 }}>
                        <span className="texto-fraco">{a.totalVisualizacoes}/{a.totalProfessores} visualizaram</span>
                        <div className="progresso" style={{ width: 90 }}>
                          <div style={{ width: `${a.totalProfessores ? (100 * a.totalVisualizacoes) / a.totalProfessores : 0}%` }} />
                        </div>
                      </div>
                    ) : (
                      <StatusBadge status={a.lido ? 'LIDO' : 'NAO_LIDO'} texto={a.lido ? 'Lido' : 'Não lido'} />
                    )}
                  </div>
                  <p className="aviso-card-resumo">{a.conteudo}</p>
                  <div className="aviso-meta">
                    <span>Publicado em {formatarDataHora(a.publicadoEm)}</span>
                    <span>por {a.autorNome}</span>
                    {a.anexos.length > 0 && <span>{a.anexos.length} anexo(s)</span>}
                  </div>
                </Link>
              ))}
            </div>
          )}
        </Conteudo>
      </Card>

      <Modal aberto={novo} titulo="Publicar aviso" aoFechar={() => setNovo(false)} tamanho="grande">
        <form className="form" onSubmit={publicar}>
          {erroForm && <Alerta>{erroForm}</Alerta>}
          <Campo rotulo="Título" obrigatorio><input className="input" value={form.titulo} onChange={(e) => setForm({ ...form, titulo: e.target.value })} required maxLength={200} /></Campo>
          <Campo rotulo="Conteúdo" obrigatorio>
            <textarea className="textarea" style={{ minHeight: 180 }} value={form.conteudo} onChange={(e) => setForm({ ...form, conteudo: e.target.value })} required maxLength={20000} />
          </Campo>
          <Campo rotulo="Anexos (opcional)">
            <SeletorArquivos multiplo arquivos={form.arquivos} aoMudar={(a) => setForm({ ...form, arquivos: a })} aoErro={toast.erro} />
          </Campo>
          <Alerta tipo="info">O aviso ficará visível para todos os professores ativos, que receberão uma notificação.</Alerta>
          <div className="form-acoes">
            <button type="button" className="btn btn-secundario" onClick={() => setNovo(false)}>Cancelar</button>
            <button className="btn btn-primario" disabled={salvando}>{salvando ? 'Publicando...' : 'Publicar aviso'}</button>
          </div>
        </form>
      </Modal>
    </>
  );
}
