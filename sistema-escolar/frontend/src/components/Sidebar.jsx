import { NavLink } from 'react-router-dom';
import Icone from './Icone';

/** Menus por perfil: cada perfil vê apenas o que pode utilizar. */
export const MENUS = {
  ADMIN: [
    { secao: 'Geral', itens: [{ para: '/', rotulo: 'Painel', icone: 'inicio' }] },
    {
      secao: 'Cadastros',
      itens: [
        { para: '/professores', rotulo: 'Professores', icone: 'usuarios' },
        { para: '/setores', rotulo: 'Setores', icone: 'setores' },
        { para: '/usuarios', rotulo: 'Usuários', icone: 'usuario' },
      ],
    },
    {
      secao: 'Documentos',
      itens: [
        { para: '/manuais', rotulo: 'Manuais', icone: 'livro' },
        { para: '/documentos', rotulo: 'Pesquisar documentos', icone: 'busca' },
      ],
    },
  ],
  DIRETORA: [
    { secao: 'Geral', itens: [{ para: '/', rotulo: 'Painel', icone: 'inicio' }] },
    { secao: 'Comunicação', itens: [{ para: '/avisos', rotulo: 'Avisos', icone: 'megafone' }] },
    {
      secao: 'Relatórios',
      itens: [
        { para: '/relatorios/solicitacoes', rotulo: 'Solicitações e prazos', icone: 'prancheta' },
        { para: '/relatorios', rotulo: 'Relatórios recebidos', icone: 'relatorio', fim: true },
      ],
    },
    {
      secao: 'Solicitações',
      itens: [
        { para: '/atestados', rotulo: 'Atestados médicos', icone: 'medico' },
        { para: '/folgas', rotulo: 'Folgas', icone: 'calendario' },
      ],
    },
    {
      secao: 'Equipe e documentos',
      itens: [
        { para: '/professores', rotulo: 'Professores', icone: 'usuarios' },
        { para: '/manuais', rotulo: 'Manuais', icone: 'livro' },
        { para: '/documentos', rotulo: 'Pesquisar documentos', icone: 'busca' },
      ],
    },
  ],
  PROFESSOR: [
    { secao: 'Geral', itens: [{ para: '/', rotulo: 'Painel', icone: 'inicio' }] },
    { secao: 'Comunicação', itens: [{ para: '/avisos', rotulo: 'Avisos', icone: 'megafone' }] },
    {
      secao: 'Colaboração',
      itens: [
        { para: '/relatorios/solicitacoes', rotulo: 'Relatórios solicitados', icone: 'prancheta' },
        { para: '/relatorios', rotulo: 'Meus relatórios', icone: 'relatorio', fim: true },
        { para: '/atestados', rotulo: 'Atestados médicos', icone: 'medico' },
        { para: '/folgas', rotulo: 'Folgas', icone: 'calendario' },
        { para: '/manuais', rotulo: 'Manuais', icone: 'livro' },
        { para: '/documentos', rotulo: 'Meus documentos', icone: 'pasta' },
      ],
    },
  ],
};

export default function Sidebar({ perfil, aberta, aoNavegar }) {
  const menu = MENUS[perfil] || [];
  return (
    <aside className={`sidebar ${aberta ? 'aberta' : ''}`}>
      <div className="sidebar-marca">
        <Icone nome="escola" tamanho={28} />
        <div>
          Gestão Escolar
          <small>Comunicação interna</small>
        </div>
      </div>
      <nav className="sidebar-nav" aria-label="Menu principal">
        {menu.map((grupo) => (
          <div key={grupo.secao}>
            <div className="sidebar-secao">{grupo.secao}</div>
            {grupo.itens.map((item) => (
              <NavLink
                key={item.para}
                to={item.para}
                end={item.para === '/' || item.fim}
                className={({ isActive }) => `sidebar-link ${isActive ? 'ativo' : ''}`}
                onClick={aoNavegar}
              >
                <Icone nome={item.icone} />
                {item.rotulo}
              </NavLink>
            ))}
          </div>
        ))}
        <div className="sidebar-secao">Conta</div>
        <NavLink to="/notificacoes" className={({ isActive }) => `sidebar-link ${isActive ? 'ativo' : ''}`} onClick={aoNavegar}>
          <Icone nome="sino" /> Notificações
        </NavLink>
        <NavLink to="/perfil" className={({ isActive }) => `sidebar-link ${isActive ? 'ativo' : ''}`} onClick={aoNavegar}>
          <Icone nome="chave" /> Meu perfil
        </NavLink>
      </nav>
      <div className="sidebar-rodape">© {new Date().getFullYear()} Gestão Escolar</div>
    </aside>
  );
}
