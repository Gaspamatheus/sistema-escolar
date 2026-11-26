import { useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import Icone from '../components/Icone';
import { Alerta, Campo } from '../components/Ui';
import { useAuth } from '../hooks/useAuth';
import { mensagemErro } from '../services/api';

export default function LoginPage() {
  const { entrar } = useAuth();
  const navegar = useNavigate();
  const local = useLocation();
  const [login, setLogin] = useState('');
  const [senha, setSenha] = useState('');
  const [erro, setErro] = useState(null);
  const [enviando, setEnviando] = useState(false);

  const enviar = async (e) => {
    e.preventDefault();
    setErro(null);
    if (!login.trim() || !senha) {
      setErro('Informe o usuário e a senha.');
      return;
    }
    setEnviando(true);
    try {
      await entrar(login.trim(), senha);
      // Cada perfil é redirecionado para o seu próprio painel (rota inicial).
      navegar(local.state?.de || '/', { replace: true });
    } catch (err) {
      setErro(await mensagemErro(err, 'Não foi possível entrar.'));
    } finally {
      setEnviando(false);
    }
  };

  return (
    <div className="login-pagina">
      <div className="login-lateral">
        <div style={{ display: 'flex', alignItems: 'center', gap: 10, fontWeight: 650 }}>
          <Icone nome="escola" tamanho={30} /> Gestão Escolar
        </div>
        <div>
          <h1>Comunicação e gestão escolar em um só lugar.</h1>
          <p>Avisos, relatórios, atestados, folgas e manuais centralizados para direção, professores e administração.</p>
          <ul className="login-recursos">
            <li><Icone nome="megafone" /> Avisos com registro de leitura</li>
            <li><Icone nome="relogio" /> Controle automático de prazos de relatórios</li>
            <li><Icone nome="medico" /> Atestados e folgas com aprovação</li>
            <li><Icone nome="livro" /> Manuais organizados por setor</li>
          </ul>
        </div>
        <small style={{ color: '#9fb0dd' }}>Acesso restrito a usuários cadastrados.</small>
      </div>
      <div className="login-form-area">
        <form className="login-card form" onSubmit={enviar} noValidate>
          <div>
            <h2>Entrar</h2>
            <p className="texto-suave" style={{ marginTop: 6 }}>Use o usuário e a senha fornecidos pela administração.</p>
          </div>
          {erro && <Alerta>{erro}</Alerta>}
          <Campo rotulo="Usuário" htmlFor="login">
            <input id="login" className="input" autoComplete="username" autoFocus value={login} onChange={(e) => setLogin(e.target.value)} />
          </Campo>
          <Campo rotulo="Senha" htmlFor="senha">
            <input id="senha" className="input" type="password" autoComplete="current-password" value={senha} onChange={(e) => setSenha(e.target.value)} />
          </Campo>
          <button className="btn btn-primario btn-bloco" type="submit" disabled={enviando} style={{ padding: '10px 15px' }}>
            {enviando ? 'Entrando...' : 'Entrar'}
          </button>
        </form>
      </div>
    </div>
  );
}
