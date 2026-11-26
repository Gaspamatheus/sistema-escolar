import { useState } from 'react';
import Icone from '../../components/Icone';
import Modal, { Confirmacao } from '../../components/Modal';
import StatusBadge from '../../components/StatusBadge';
import { Alerta, CabecalhoPagina, Campo, Card, Conteudo, Vazio } from '../../components/Ui';
import { useApi } from '../../hooks/useApi';
import { useAuth, useToast } from '../../hooks/useAuth';
import { usuarioService } from '../../services/servicos';
import { mensagemErro } from '../../services/api';
import { PERFIS, formatarDataHora } from '../../services/formatadores';

const VAZIO = { nome: '', login: '', email: '', senha: '', perfil: 'DIRETORA' };

export default function UsuariosPage() {
  const { usuario: eu } = useAuth();
  const toast = useToast();
  const [perfil, setPerfil] = useState('');
  const { dados, carregando, erro, recarregar } = useApi(() => usuarioService.listar(perfil), [perfil]);
  const [form, setForm] = useState(null); // { ...campos, id? }
  const [erroForm, setErroForm] = useState(null);
  const [salvando, setSalvando] = useState(false);
  const [senhaDe, setSenhaDe] = useState(null);
  const [novaSenha, setNovaSenha] = useState('');
  const [statusDe, setStatusDe] = useState(null);

  const abrir = (u) => {
    setErroForm(null);
    setForm(u ? { id: u.id, nome: u.nome, login: u.login, email: u.email || '', perfil: u.perfil } : { ...VAZIO });
  };
  const alterar = (campo) => (e) => setForm((f) => ({ ...f, [campo]: e.target.value }));

  const salvar = async (e) => {
    e.preventDefault();
    setSalvando(true);
    setErroForm(null);
    try {
      if (form.id) {
        await usuarioService.atualizar(form.id, { nome: form.nome, login: form.login, email: form.email });
        toast.sucesso('Usuário atualizado.');
      } else {
        await usuarioService.criar(form);
        toast.sucesso('Usuário cadastrado.');
      }
      setForm(null);
      recarregar();
    } catch (err) {
      setErroForm(await mensagemErro(err));
    } finally {
      setSalvando(false);
    }
  };

  const redefinir = async (e) => {
    e.preventDefault();
    setSalvando(true);
    setErroForm(null);
    try {
      await usuarioService.redefinirSenha(senhaDe.id, novaSenha);
      toast.sucesso('Senha redefinida.');
      setSenhaDe(null);
    } catch (err) {
      setErroForm(await mensagemErro(err));
    } finally {
      setSalvando(false);
    }
  };

  const alternarStatus = async () => {
    setSalvando(true);
    try {
      await usuarioService.alterarStatus(statusDe.id, !statusDe.ativo);
      toast.sucesso(statusDe.ativo ? 'Usuário desativado.' : 'Usuário reativado.');
      setStatusDe(null);
      recarregar();
    } catch (err) {
      toast.erro(await mensagemErro(err));
    } finally {
      setSalvando(false);
    }
  };

  return (
    <>
      <CabecalhoPagina titulo="Usuários" descricao="Contas de acesso ao sistema. Professores são cadastrados no módulo Professores.">
        <button className="btn btn-primario" onClick={() => abrir(null)}><Icone nome="mais" tamanho={16} /> Novo usuário</button>
      </CabecalhoPagina>
      <Card semPadding>
        <div className="card-corpo filtros" style={{ borderBottom: '1px solid var(--cor-borda)' }}>
          <Campo rotulo="Perfil">
            <select className="select" value={perfil} onChange={(e) => setPerfil(e.target.value)}>
              <option value="">Todos</option>
              {Object.entries(PERFIS).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
            </select>
          </Campo>
        </div>
        <Conteudo carregando={carregando} erro={erro} aoTentarNovamente={recarregar}>
          {dados?.length === 0 ? <Vazio titulo="Nenhum usuário encontrado" /> : (
            <div className="tabela-container">
              <table className="tabela">
                <thead><tr><th>Nome</th><th>Login</th><th>Perfil</th><th>Status</th><th>Último acesso</th><th /></tr></thead>
                <tbody>
                  {dados?.map((u) => (
                    <tr key={u.id}>
                      <td><div className="negrito">{u.nome}</div><div className="texto-fraco">{u.email || 'sem e-mail'}</div></td>
                      <td>{u.login}</td>
                      <td>{PERFIS[u.perfil]}</td>
                      <td><StatusBadge status={u.ativo ? 'ATIVO' : 'INATIVO'} /></td>
                      <td className="texto-suave">{formatarDataHora(u.ultimoAcesso)}</td>
                      <td>
                        <div className="acoes">
                          <button className="btn btn-secundario btn-pequeno" onClick={() => abrir(u)}><Icone nome="editar" tamanho={14} /> Editar</button>
                          <button className="btn btn-secundario btn-pequeno" onClick={() => { setErroForm(null); setNovaSenha(''); setSenhaDe(u); }}><Icone nome="chave" tamanho={14} /> Senha</button>
                          {u.id !== eu.id && (
                            <button className={`btn btn-pequeno ${u.ativo ? 'btn-fantasma' : 'btn-sucesso'}`} onClick={() => setStatusDe(u)}>
                              {u.ativo ? 'Desativar' : 'Reativar'}
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </Conteudo>
      </Card>

      <Modal aberto={!!form} titulo={form?.id ? 'Editar usuário' : 'Novo usuário'} aoFechar={() => setForm(null)}>
        {form && (
          <form className="form" onSubmit={salvar}>
            {erroForm && <Alerta>{erroForm}</Alerta>}
            <Campo rotulo="Nome completo" obrigatorio><input className="input" value={form.nome} onChange={alterar('nome')} required maxLength={150} /></Campo>
            <div className="form-linha">
              <Campo rotulo="Login" obrigatorio><input className="input" value={form.login} onChange={alterar('login')} required maxLength={60} /></Campo>
              <Campo rotulo="E-mail"><input className="input" type="email" value={form.email} onChange={alterar('email')} maxLength={150} /></Campo>
            </div>
            {!form.id && (
              <div className="form-linha">
                <Campo rotulo="Perfil" obrigatorio>
                  <select className="select" value={form.perfil} onChange={alterar('perfil')}>
                    <option value="DIRETORA">Diretora</option>
                    <option value="ADMIN">Administrador</option>
                  </select>
                </Campo>
                <Campo rotulo="Senha inicial" obrigatorio ajuda="Mínimo de 8 caracteres.">
                  <input className="input" type="password" autoComplete="new-password" value={form.senha} onChange={alterar('senha')} required minLength={8} maxLength={72} />
                </Campo>
              </div>
            )}
            <div className="form-acoes">
              <button type="button" className="btn btn-secundario" onClick={() => setForm(null)}>Cancelar</button>
              <button className="btn btn-primario" disabled={salvando}>{salvando ? 'Salvando...' : 'Salvar'}</button>
            </div>
          </form>
        )}
      </Modal>

      <Modal aberto={!!senhaDe} titulo={`Redefinir senha — ${senhaDe?.nome || ''}`} aoFechar={() => setSenhaDe(null)}>
        <form className="form" onSubmit={redefinir}>
          {erroForm && <Alerta>{erroForm}</Alerta>}
          <Campo rotulo="Nova senha" obrigatorio ajuda="Mínimo de 8 caracteres. Informe-a ao usuário por um canal seguro.">
            <input className="input" type="password" autoComplete="new-password" value={novaSenha} onChange={(e) => setNovaSenha(e.target.value)} required minLength={8} maxLength={72} />
          </Campo>
          <div className="form-acoes">
            <button type="button" className="btn btn-secundario" onClick={() => setSenhaDe(null)}>Cancelar</button>
            <button className="btn btn-primario" disabled={salvando}>{salvando ? 'Salvando...' : 'Redefinir senha'}</button>
          </div>
        </form>
      </Modal>

      <Confirmacao
        aberto={!!statusDe}
        titulo={statusDe?.ativo ? 'Desativar usuário' : 'Reativar usuário'}
        mensagem={statusDe?.ativo ? `${statusDe?.nome} perderá o acesso ao sistema imediatamente.` : `${statusDe?.nome} voltará a ter acesso ao sistema.`}
        textoConfirmar={statusDe?.ativo ? 'Desativar' : 'Reativar'}
        perigo={statusDe?.ativo}
        processando={salvando}
        aoConfirmar={alternarStatus}
        aoFechar={() => setStatusDe(null)}
      />
    </>
  );
}
