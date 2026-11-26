import { useState } from 'react';
import { Alerta, CabecalhoPagina, Campo, Card } from '../components/Ui';
import { useAuth, useToast } from '../hooks/useAuth';
import { authService } from '../services/servicos';
import { mensagemErro } from '../services/api';
import { PERFIS } from '../services/formatadores';

export default function PerfilPage() {
  const { usuario } = useAuth();
  const toast = useToast();
  const [form, setForm] = useState({ senhaAtual: '', novaSenha: '', confirmacao: '' });
  const [erro, setErro] = useState(null);
  const [salvando, setSalvando] = useState(false);

  const salvar = async (e) => {
    e.preventDefault();
    if (form.novaSenha !== form.confirmacao) return setErro('A confirmação não confere com a nova senha.');
    setSalvando(true);
    setErro(null);
    try {
      await authService.alterarSenha(form.senhaAtual, form.novaSenha);
      toast.sucesso('Senha alterada com sucesso.');
      setForm({ senhaAtual: '', novaSenha: '', confirmacao: '' });
    } catch (err) {
      setErro(await mensagemErro(err));
    } finally {
      setSalvando(false);
    }
  };

  return (
    <>
      <CabecalhoPagina titulo="Meu perfil" />
      <div className="grid grid-2">
        <Card titulo="Dados da conta">
          <dl className="detalhes">
            <dt>Nome</dt><dd>{usuario.nome}</dd>
            <dt>Login</dt><dd>{usuario.login}</dd>
            <dt>E-mail</dt><dd>{usuario.email || '—'}</dd>
            <dt>Perfil</dt><dd>{PERFIS[usuario.perfil]}</dd>
          </dl>
          <p className="texto-fraco mt">Para alterar seus dados cadastrais, procure a administração.</p>
        </Card>
        <Card titulo="Alterar senha">
          <form className="form" onSubmit={salvar}>
            {erro && <Alerta>{erro}</Alerta>}
            <Campo rotulo="Senha atual" obrigatorio>
              <input className="input" type="password" autoComplete="current-password" value={form.senhaAtual} onChange={(e) => setForm({ ...form, senhaAtual: e.target.value })} required />
            </Campo>
            <Campo rotulo="Nova senha" obrigatorio ajuda="Mínimo de 8 caracteres.">
              <input className="input" type="password" autoComplete="new-password" minLength={8} maxLength={72} value={form.novaSenha} onChange={(e) => setForm({ ...form, novaSenha: e.target.value })} required />
            </Campo>
            <Campo rotulo="Confirmar nova senha" obrigatorio>
              <input className="input" type="password" autoComplete="new-password" value={form.confirmacao} onChange={(e) => setForm({ ...form, confirmacao: e.target.value })} required />
            </Campo>
            <div className="form-acoes"><button className="btn btn-primario" disabled={salvando}>{salvando ? 'Salvando...' : 'Alterar senha'}</button></div>
          </form>
        </Card>
      </div>
    </>
  );
}
