import { useState } from 'react';
import { Outlet } from 'react-router-dom';
import Sidebar from './Sidebar';
import SinoNotificacoes from './SinoNotificacoes';
import Icone from './Icone';
import { useAuth } from '../hooks/useAuth';
import { PERFIS, iniciais } from '../services/formatadores';

export default function Layout() {
  const { usuario, sair } = useAuth();
  const [menuAberto, setMenuAberto] = useState(false);

  return (
    <div className="app-layout">
      <Sidebar perfil={usuario.perfil} aberta={menuAberto} aoNavegar={() => setMenuAberto(false)} />
      <div className={`sidebar-fundo ${menuAberto ? 'visivel' : ''}`} onClick={() => setMenuAberto(false)} />
      <div className="conteudo-principal">
        <header className="topbar">
          <div className="topbar-esquerda">
            <button className="btn btn-fantasma btn-icone botao-menu" onClick={() => setMenuAberto(true)} aria-label="Abrir menu">
              <Icone nome="menu" />
            </button>
          </div>
          <div className="topbar-direita">
            <SinoNotificacoes />
            <div className="topbar-perfil">
              <div className="topbar-perfil-texto">
                <strong>{usuario.nome}</strong>
                <span>{PERFIS[usuario.perfil]}</span>
              </div>
              <div className="avatar" aria-hidden>{iniciais(usuario.nome)}</div>
            </div>
            <button className="btn btn-fantasma btn-icone" onClick={sair} aria-label="Sair" title="Sair">
              <Icone nome="sair" />
            </button>
          </div>
        </header>
        <main className="pagina">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
