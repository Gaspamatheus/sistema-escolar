import { useEffect, useMemo, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import Icone from '../components/Icone';
import Modal, { Confirmacao } from '../components/Modal';
import SeletorArquivos from '../components/SeletorArquivos';
import ListaAnexos from '../components/ListaAnexos';
import { Alerta, CabecalhoPagina, Campo, Card, Conteudo, SelecaoMultipla, Vazio } from '../components/Ui';
import { useApi } from '../hooks/useApi';
import { useAuth, useToast } from '../hooks/useAuth';
import { useOpcoes } from '../hooks/useOpcoes';
import { manualService } from '../services/servicos';
import { mensagemErro } from '../services/api';
import { formatarDataHora } from '../services/formatadores';

export default function ManuaisPage() {
  const { usuario } = useAuth();
  const ehAdmin = usuario.perfil === 'ADMIN';
  const toast = useToast();
  const [params] = useSearchParams();
  const [filtros, setFiltros] = useState({ categoria: '', setorId: '', busca: '' });
  const { dados, carregando, erro, recarregar } = useApi(() => manualService.listar(filtros), [filtros.categoria, filtros.setorId, filtros.busca]);
  const categoriasApi = useApi(() => manualService.categorias(), []);
  const { setores } = useOpcoes({ setores: true });
  const [form, setForm] = useState(null);
  const [erroForm, setErroForm] = useState(null);
  const [salvando, setSalvando] = useState(false);
  const [excluir, setExcluir] = useState(null);

  // Abertura direta a partir de notificação (?id=)
  const destaqueId = Number(params.get('id')) || null;
  useEffect(() => {
    if (destaqueId && dados) {
      document.getElementById(`manual-${destaqueId}`)?.scrollIntoView({ behavior: 'smooth', block: 'center' });
    }
  }, [destaqueId, dados]);

  const porCategoria = useMemo(() => {
    const grupos = {};
    (dados || []).forEach((m) => {
      (grupos[m.categoria] ||= []).push(m);
    });
    return Object.entries(grupos);
  }, [dados]);

  const abrir = (m) => {
    setErroForm(null);
    setForm(m
      ? { id: m.id, titulo: m.titulo, descricao: m.descricao || '', categoria: m.categoria, setorIds: m.setores.map((s) => s.id), arquivo: [], arquivoAtual: m.arquivo }
      : { titulo: '', descricao: '', categoria: '', setorIds: [], arquivo: [] });
  };

  const salvar = async (e) => {
    e.preventDefault();
    if (!form.setorIds.length) return setErroForm('Selecione ao menos um setor.');
    if (!form.id && !form.arquivo.length) return setErroForm('Anexe o arquivo do manual.');
    setSalvando(true);
    setErroForm(null);
    const corpo = { titulo: form.titulo, descricao: form.descricao, categoria: form.categoria, setorIds: form.setorIds, arquivo: form.arquivo[0] };
    try {
      if (form.id) await manualService.atualizar(form.id, corpo);
      else await manualService.criar(corpo);
      toast.sucesso('Manual salvo.');
      setForm(null);
      recarregar();
      categoriasApi.recarregar();
    } catch (err) {
      setErroForm(await mensagemErro(err));
    } finally {
      setSalvando(false);
    }
  };

  const confirmarExclusao = async () => {
    setSalvando(true);
    try {
      await manualService.excluir(excluir.id);
      toast.sucesso('Manual excluído.');
      setExcluir(null);
      recarregar();
      categoriasApi.recarregar();
    } catch (err) {
      toast.erro(await mensagemErro(err));
    } finally {
      setSalvando(false);
    }
  };

  return (
    <>
      <CabecalhoPagina
        titulo="Manuais"
        descricao={usuario.perfil === 'PROFESSOR' ? 'Manuais disponibilizados para os seus setores.' : 'Manuais organizados por categoria e setor.'}
      >
        {ehAdmin && <button className="btn btn-primario" onClick={() => abrir(null)}><Icone nome="mais" tamanho={16} /> Novo manual</button>}
      </CabecalhoPagina>

      <Card className="mb">
        <div className="filtros">
          <Campo rotulo="Pesquisar"><input className="input" placeholder="Título ou descrição" value={filtros.busca} onChange={(e) => setFiltros({ ...filtros, busca: e.target.value })} /></Campo>
          <Campo rotulo="Categoria">
            <select className="select" value={filtros.categoria} onChange={(e) => setFiltros({ ...filtros, categoria: e.target.value })}>
              <option value="">Todas</option>
              {(categoriasApi.dados || []).map((c) => <option key={c} value={c}>{c}</option>)}
            </select>
          </Campo>
          <Campo rotulo="Setor">
            <select className="select" value={filtros.setorId} onChange={(e) => setFiltros({ ...filtros, setorId: e.target.value })}>
              <option value="">Todos</option>
              {setores.map((s) => <option key={s.id} value={s.id}>{s.nome}</option>)}
            </select>
          </Campo>
        </div>
      </Card>

      <Conteudo carregando={carregando} erro={erro} aoTentarNovamente={recarregar}>
        {porCategoria.length === 0 ? (
          <Card><Vazio icone="livro" titulo="Nenhum manual encontrado" texto={usuario.perfil === 'PROFESSOR' ? 'Não há manuais vinculados aos seus setores.' : undefined} /></Card>
        ) : (
          porCategoria.map(([categoria, manuais]) => (
            <Card key={categoria} titulo={categoria} descricao={`${manuais.length} manual(is)`} semPadding>
              <ul className="lista">
                {manuais.map((m) => (
                  <li key={m.id} id={`manual-${m.id}`} className="lista-item" style={{ alignItems: 'flex-start', flexWrap: 'wrap', background: destaqueId === m.id ? 'var(--cor-primaria-clara)' : undefined }}>
                    <div style={{ flex: '1 1 320px', minWidth: 0 }}>
                      <div className="lista-item-titulo">{m.titulo}</div>
                      {m.descricao && <div className="lista-item-sub quebra">{m.descricao}</div>}
                      <div className="chips" style={{ marginTop: 6 }}>{m.setores.map((s) => <span key={s.id} className="chip">{s.nome}</span>)}</div>
                      <div className="texto-fraco" style={{ marginTop: 4 }}>Atualizado em {formatarDataHora(m.atualizadoEm || m.criadoEm)}</div>
                    </div>
                    <div style={{ flex: '1 1 300px', display: 'flex', flexDirection: 'column', gap: 8 }}>
                      <ListaAnexos anexos={m.arquivo ? [m.arquivo] : []} />
                      {ehAdmin && (
                        <div className="acoes" style={{ display: 'flex', gap: 6, justifyContent: 'flex-end' }}>
                          <button className="btn btn-secundario btn-pequeno" onClick={() => abrir(m)}><Icone nome="editar" tamanho={14} /> Editar</button>
                          <button className="btn btn-fantasma btn-pequeno" onClick={() => setExcluir(m)}><Icone nome="lixeira" tamanho={14} /> Excluir</button>
                        </div>
                      )}
                    </div>
                  </li>
                ))}
              </ul>
            </Card>
          ))
        )}
      </Conteudo>

      <Modal aberto={!!form} titulo={form?.id ? 'Editar manual' : 'Novo manual'} aoFechar={() => setForm(null)} tamanho="grande">
        {form && (
          <form className="form" onSubmit={salvar}>
            {erroForm && <Alerta>{erroForm}</Alerta>}
            <div className="form-linha">
              <Campo rotulo="Título" obrigatorio><input className="input" value={form.titulo} onChange={(e) => setForm({ ...form, titulo: e.target.value })} required maxLength={200} /></Campo>
              <Campo rotulo="Categoria" obrigatorio ajuda="Escolha uma existente ou digite uma nova.">
                <input className="input" list="categorias-manuais" value={form.categoria} onChange={(e) => setForm({ ...form, categoria: e.target.value })} required maxLength={80} />
                <datalist id="categorias-manuais">{(categoriasApi.dados || []).map((c) => <option key={c} value={c} />)}</datalist>
              </Campo>
            </div>
            <Campo rotulo="Descrição"><textarea className="textarea" value={form.descricao} onChange={(e) => setForm({ ...form, descricao: e.target.value })} /></Campo>
            <Campo rotulo="Setores que podem visualizar" obrigatorio>
              <SelecaoMultipla itens={setores} selecionados={form.setorIds} aoMudar={(ids) => setForm({ ...form, setorIds: ids })} vazio="Cadastre setores primeiro." />
            </Campo>
            <Campo rotulo={form.id ? 'Substituir arquivo' : 'Arquivo do manual'} obrigatorio={!form.id}
              ajuda={form.arquivoAtual ? `Arquivo atual: ${form.arquivoAtual.nomeOriginal}. Envie outro apenas para substituí-lo.` : undefined}>
              <SeletorArquivos arquivos={form.arquivo} aoMudar={(a) => setForm({ ...form, arquivo: a })} aoErro={toast.erro} />
            </Campo>
            <div className="form-acoes">
              <button type="button" className="btn btn-secundario" onClick={() => setForm(null)}>Cancelar</button>
              <button className="btn btn-primario" disabled={salvando}>{salvando ? 'Salvando...' : 'Salvar manual'}</button>
            </div>
          </form>
        )}
      </Modal>

      <Confirmacao
        aberto={!!excluir}
        titulo="Excluir manual"
        mensagem={`Excluir o manual "${excluir?.titulo}" e o arquivo associado? Esta ação não pode ser desfeita.`}
        textoConfirmar="Excluir"
        perigo
        processando={salvando}
        aoConfirmar={confirmarExclusao}
        aoFechar={() => setExcluir(null)}
      />
    </>
  );
}
