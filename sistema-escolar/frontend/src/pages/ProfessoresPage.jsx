import { useState } from 'react';
import { Link } from 'react-router-dom';
import Icone from '../components/Icone';
import Modal from '../components/Modal';
import StatusBadge from '../components/StatusBadge';
import { Alerta, CabecalhoPagina, Campo, Card, Conteudo, SelecaoMultipla, Vazio } from '../components/Ui';
import { useApi } from '../hooks/useApi';
import { useAuth, useToast } from '../hooks/useAuth';
import { useOpcoes } from '../hooks/useOpcoes';
import { professorService } from '../services/servicos';
import { mensagemErro } from '../services/api';

const VAZIO = { nome: '', login: '', email: '', senha: '', matricula: '', telefone: '', disciplina: '', dataAdmissao: '', setorIds: [], ativo: true };

export default function ProfessoresPage() {
  const { usuario } = useAuth();
  const ehAdmin = usuario.perfil === 'ADMIN';
  const toast = useToast();
  const [filtros, setFiltros] = useState({ busca: '', setorId: '', ativo: '' });
  const { dados, carregando, erro, recarregar } = useApi(() => professorService.listar(filtros), [filtros.setorId, filtros.ativo, filtros.busca]);
  const { setores } = useOpcoes({ setores: true });
  const [form, setForm] = useState(null);
  const [erroForm, setErroForm] = useState(null);
  const [salvando, setSalvando] = useState(false);

  const abrir = (p) => {
    setErroForm(null);
    setForm(
      p
        ? { id: p.id, nome: p.nome, login: p.login, email: p.email || '', senha: '', matricula: p.matricula, telefone: p.telefone || '',
            disciplina: p.disciplina || '', dataAdmissao: p.dataAdmissao || '', setorIds: p.setores.map((s) => s.id), ativo: p.ativo }
        : { ...VAZIO },
    );
  };
  const alterar = (campo) => (e) => setForm((f) => ({ ...f, [campo]: e.target.type === 'checkbox' ? e.target.checked : e.target.value }));

  const salvar = async (e) => {
    e.preventDefault();
    setSalvando(true);
    setErroForm(null);
    const corpo = { ...form, dataAdmissao: form.dataAdmissao || null };
    delete corpo.id;
    try {
      if (form.id) {
        await professorService.atualizar(form.id, corpo);
        toast.sucesso('Professor atualizado.');
      } else {
        await professorService.criar(corpo);
        toast.sucesso('Professor cadastrado.');
      }
      setForm(null);
      recarregar();
    } catch (err) {
      setErroForm(await mensagemErro(err));
    } finally {
      setSalvando(false);
    }
  };

  return (
    <>
      <CabecalhoPagina
        titulo="Professores"
        descricao={ehAdmin ? 'Cadastro de professores e vinculação aos setores.' : 'Acompanhe as atividades e pendências de cada professor.'}
      >
        {ehAdmin && <button className="btn btn-primario" onClick={() => abrir(null)}><Icone nome="mais" tamanho={16} /> Novo professor</button>}
      </CabecalhoPagina>
      <Card semPadding>
        <div className="card-corpo filtros" style={{ borderBottom: '1px solid var(--cor-borda)' }}>
          <Campo rotulo="Pesquisar">
            <input className="input" placeholder="Nome, matrícula ou disciplina" value={filtros.busca} onChange={(e) => setFiltros({ ...filtros, busca: e.target.value })} />
          </Campo>
          <Campo rotulo="Setor">
            <select className="select" value={filtros.setorId} onChange={(e) => setFiltros({ ...filtros, setorId: e.target.value })}>
              <option value="">Todos</option>
              {setores.map((s) => <option key={s.id} value={s.id}>{s.nome}</option>)}
            </select>
          </Campo>
          <Campo rotulo="Situação">
            <select className="select" value={filtros.ativo} onChange={(e) => setFiltros({ ...filtros, ativo: e.target.value })}>
              <option value="">Todos</option>
              <option value="true">Ativos</option>
              <option value="false">Inativos</option>
            </select>
          </Campo>
        </div>
        <Conteudo carregando={carregando} erro={erro} aoTentarNovamente={recarregar}>
          {dados?.length === 0 ? <Vazio titulo="Nenhum professor encontrado" icone="usuarios" /> : (
            <div className="tabela-container">
              <table className="tabela">
                <thead><tr><th>Professor(a)</th><th>Matrícula</th><th>Disciplina</th><th>Setores</th><th>Status</th><th /></tr></thead>
                <tbody>
                  {dados?.map((p) => (
                    <tr key={p.id}>
                      <td><div className="negrito">{p.nome}</div><div className="texto-fraco">{p.login}{p.email ? ` · ${p.email}` : ''}</div></td>
                      <td>{p.matricula}</td>
                      <td>{p.disciplina || '—'}</td>
                      <td><div className="chips">{p.setores.length ? p.setores.map((s) => <span key={s.id} className="chip">{s.nome}</span>) : <span className="texto-fraco">Sem setor</span>}</div></td>
                      <td><StatusBadge status={p.ativo ? 'ATIVO' : 'INATIVO'} /></td>
                      <td className="acoes">
                        {ehAdmin ? (
                          <button className="btn btn-secundario btn-pequeno" onClick={() => abrir(p)}><Icone nome="editar" tamanho={14} /> Editar</button>
                        ) : (
                          <Link className="btn btn-secundario btn-pequeno" to={`/professores/${p.id}`}><Icone nome="atividade" tamanho={14} /> Acompanhar</Link>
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

      <Modal aberto={!!form} titulo={form?.id ? 'Editar professor' : 'Novo professor'} aoFechar={() => setForm(null)} tamanho="grande">
        {form && (
          <form className="form" onSubmit={salvar}>
            {erroForm && <Alerta>{erroForm}</Alerta>}
            <Campo rotulo="Nome completo" obrigatorio><input className="input" value={form.nome} onChange={alterar('nome')} required maxLength={150} /></Campo>
            <div className="form-linha">
              <Campo rotulo="Matrícula" obrigatorio><input className="input" value={form.matricula} onChange={alterar('matricula')} required maxLength={30} /></Campo>
              <Campo rotulo="Disciplina"><input className="input" value={form.disciplina} onChange={alterar('disciplina')} maxLength={100} /></Campo>
            </div>
            <div className="form-linha">
              <Campo rotulo="E-mail"><input className="input" type="email" value={form.email} onChange={alterar('email')} maxLength={150} /></Campo>
              <Campo rotulo="Telefone"><input className="input" value={form.telefone} onChange={alterar('telefone')} maxLength={20} /></Campo>
            </div>
            <div className="form-linha">
              <Campo rotulo="Login de acesso" obrigatorio><input className="input" value={form.login} onChange={alterar('login')} required maxLength={60} /></Campo>
              <Campo rotulo={form.id ? 'Nova senha' : 'Senha inicial'} obrigatorio={!form.id} ajuda={form.id ? 'Deixe em branco para manter a senha atual.' : 'Mínimo de 8 caracteres.'}>
                <input className="input" type="password" autoComplete="new-password" value={form.senha} onChange={alterar('senha')} required={!form.id} minLength={8} maxLength={72} />
              </Campo>
            </div>
            <div className="form-linha">
              <Campo rotulo="Data de admissão"><input className="input" type="date" value={form.dataAdmissao} onChange={alterar('dataAdmissao')} /></Campo>
              <Campo rotulo="Situação">
                <label className="checkbox" style={{ marginTop: 8 }}><input type="checkbox" checked={form.ativo} onChange={alterar('ativo')} /> Professor ativo (pode acessar o sistema)</label>
              </Campo>
            </div>
            <Campo rotulo="Setores" ajuda="Os manuais exibidos ao professor dependem dos setores vinculados.">
              <SelecaoMultipla itens={setores} selecionados={form.setorIds} aoMudar={(ids) => setForm((f) => ({ ...f, setorIds: ids }))} vazio="Nenhum setor cadastrado." />
            </Campo>
            <div className="form-acoes">
              <button type="button" className="btn btn-secundario" onClick={() => setForm(null)}>Cancelar</button>
              <button className="btn btn-primario" disabled={salvando}>{salvando ? 'Salvando...' : 'Salvar'}</button>
            </div>
          </form>
        )}
      </Modal>
    </>
  );
}
