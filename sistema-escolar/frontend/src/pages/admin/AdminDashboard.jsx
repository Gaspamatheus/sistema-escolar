import { Link } from 'react-router-dom';
import { CabecalhoPagina, Card, CardEstatistica, Conteudo, Vazio } from '../../components/Ui';
import StatusBadge from '../../components/StatusBadge';
import { useApi } from '../../hooks/useApi';
import { dashboardService } from '../../services/servicos';
import { formatarDataHora } from '../../services/formatadores';

export default function AdminDashboard() {
  const { dados, carregando, erro, recarregar } = useApi(() => dashboardService.admin(), []);

  return (
    <>
      <CabecalhoPagina titulo="Painel do administrador" descricao="Cadastros de professores, setores, usuários e manuais.">
        <Link to="/professores" className="btn btn-primario">Gerenciar professores</Link>
      </CabecalhoPagina>
      <Conteudo carregando={carregando} erro={erro} aoTentarNovamente={recarregar}>
        {dados && (
          <>
            <div className="grid grid-stats mb">
              <CardEstatistica icone="usuarios" valor={dados.professoresAtivos} rotulo="Professores ativos" para="/professores" />
              <CardEstatistica icone="usuario" tom="cinza" valor={dados.professoresInativos} rotulo="Professores inativos" para="/professores" />
              <CardEstatistica icone="setores" tom="verde" valor={dados.setores} rotulo="Setores" para="/setores" />
              <CardEstatistica icone="livro" tom="amarelo" valor={dados.manuais} rotulo="Manuais" para="/manuais" />
              <CardEstatistica icone="chave" tom="cinza" valor={dados.usuarios} rotulo="Usuários do sistema" para="/usuarios" />
            </div>
            <div className="grid grid-2">
              <Card titulo="Setores" descricao="Professores e manuais vinculados" semPadding acoes={<Link to="/setores" className="btn btn-secundario btn-pequeno">Gerenciar</Link>}>
                {dados.setoresResumo.length === 0 ? (
                  <Vazio titulo="Nenhum setor cadastrado" texto="Cadastre setores para organizar professores e manuais." />
                ) : (
                  <div className="tabela-container">
                    <table className="tabela">
                      <thead><tr><th>Setor</th><th>Professores</th><th>Manuais</th><th>Status</th></tr></thead>
                      <tbody>
                        {dados.setoresResumo.map((s) => (
                          <tr key={s.id}>
                            <td className="negrito">{s.nome}</td>
                            <td>{s.totalProfessores}</td>
                            <td>{s.totalManuais}</td>
                            <td><StatusBadge status={s.ativo ? 'ATIVO' : 'INATIVO'} /></td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}
              </Card>
              <Card titulo="Manuais atualizados recentemente" semPadding acoes={<Link to="/manuais" className="btn btn-secundario btn-pequeno">Ver todos</Link>}>
                {dados.manuaisRecentes.length === 0 ? (
                  <Vazio titulo="Nenhum manual cadastrado" />
                ) : (
                  <ul className="lista">
                    {dados.manuaisRecentes.map((m) => (
                      <li key={m.id} className="lista-item">
                        <div>
                          <div className="lista-item-titulo">{m.titulo}</div>
                          <div className="lista-item-sub">{m.categoria} · {m.setores.map((s) => s.nome).join(', ')}</div>
                        </div>
                        <span className="texto-fraco">{formatarDataHora(m.atualizadoEm || m.criadoEm)}</span>
                      </li>
                    ))}
                  </ul>
                )}
              </Card>
            </div>
          </>
        )}
      </Conteudo>
    </>
  );
}
