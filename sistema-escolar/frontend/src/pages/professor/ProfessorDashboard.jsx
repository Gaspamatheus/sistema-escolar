import { useState } from 'react';
import { Link } from 'react-router-dom';
import { CabecalhoPagina, Card, CardEstatistica, Conteudo, Vazio } from '../../components/Ui';
import StatusBadge from '../../components/StatusBadge';
import { EnviarRelatorioModal } from '../../components/ModaisColaboracao';
import { useApi } from '../../hooks/useApi';
import { useAuth } from '../../hooks/useAuth';
import { dashboardService } from '../../services/servicos';
import { formatarDataHora, tempoRelativo } from '../../services/formatadores';

export default function ProfessorDashboard() {
  const { usuario } = useAuth();
  const { dados, carregando, erro, recarregar } = useApi(() => dashboardService.professor(), []);
  const [enviarPara, setEnviarPara] = useState(null);

  return (
    <>
      <CabecalhoPagina titulo={`Olá, ${usuario.nome.split(' ')[0]}`} descricao="Seus avisos, solicitações e documentos.">
        <Link to="/atestados?novo=1" className="btn btn-secundario">Enviar atestado</Link>
        <Link to="/folgas?nova=1" className="btn btn-primario">Solicitar folga</Link>
      </CabecalhoPagina>
      <Conteudo carregando={carregando} erro={erro} aoTentarNovamente={recarregar}>
        {dados && (
          <>
            <div className="grid grid-stats mb">
              <CardEstatistica icone="megafone" valor={dados.avisosNaoLidos} rotulo="Avisos não lidos" para="/avisos" />
              <CardEstatistica icone="relogio" tom="amarelo" valor={dados.solicitacoesPendentes} rotulo="Relatórios a entregar" para="/relatorios/solicitacoes" />
              <CardEstatistica icone="alerta" tom="vermelho" destaque={dados.solicitacoesAtrasadas > 0} valor={dados.solicitacoesAtrasadas} rotulo="Relatórios atrasados" para="/relatorios/solicitacoes" />
              <CardEstatistica icone="medico" tom="cinza" valor={dados.atestadosPendentes} rotulo="Atestados em análise" para="/atestados" />
              <CardEstatistica icone="calendario" tom="cinza" valor={dados.folgasPendentes} rotulo="Folgas em análise" para="/folgas" />
              <CardEstatistica icone="livro" tom="verde" valor={dados.manuaisDisponiveis} rotulo="Manuais disponíveis" para="/manuais" />
            </div>

            <Card titulo="Relatórios solicitados" descricao="Entregas em aberto, por prazo" semPadding className="mb"
              acoes={<Link to="/relatorios/solicitacoes" className="btn btn-secundario btn-pequeno">Ver todas</Link>}>
              {dados.solicitacoesAbertas.length === 0 ? (
                <Vazio icone="check" titulo="Nenhuma entrega em aberto" texto="Você está em dia com os relatórios." />
              ) : (
                <div className="tabela-container">
                  <table className="tabela">
                    <thead><tr><th>Solicitação</th><th>Prazo</th><th>Status</th><th /></tr></thead>
                    <tbody>
                      {dados.solicitacoesAbertas.map((s) => (
                        <tr key={s.id} className={s.meuStatus === 'ATRASADO' ? 'linha-atrasada' : ''}>
                          <td><Link to={`/relatorios/solicitacoes/${s.id}`} className="negrito">{s.titulo}</Link></td>
                          <td>{formatarDataHora(s.prazo)}</td>
                          <td><StatusBadge status={s.meuStatus} /></td>
                          <td className="acoes"><button className="btn btn-primario btn-pequeno" onClick={() => setEnviarPara(s)}>Enviar relatório</button></td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </Card>

            <div className="grid grid-3">
              <Card titulo="Avisos recentes" semPadding acoes={<Link to="/avisos" className="btn btn-secundario btn-pequeno">Ver todos</Link>}>
                {dados.avisosRecentes.length === 0 ? <Vazio titulo="Nenhum aviso" /> : (
                  <ul className="lista">
                    {dados.avisosRecentes.map((a) => (
                      <li key={a.id}>
                        <Link to={`/avisos/${a.id}`} className={`lista-item ${a.lido ? '' : 'nao-lido'}`}>
                          <div>
                            <div className="lista-item-titulo">{a.titulo}</div>
                            <div className="lista-item-sub">{formatarDataHora(a.publicadoEm)}</div>
                          </div>
                          <StatusBadge status={a.lido ? 'LIDO' : 'NAO_LIDO'} texto={a.lido ? 'Lido' : 'Novo'} />
                        </Link>
                      </li>
                    ))}
                  </ul>
                )}
              </Card>
              <Card titulo="Documentos enviados" semPadding acoes={<Link to="/documentos" className="btn btn-secundario btn-pequeno">Meus documentos</Link>}>
                {dados.documentosRecentes.length === 0 ? <Vazio titulo="Nenhum documento enviado" /> : (
                  <ul className="lista">
                    {dados.documentosRecentes.map((d, i) => (
                      <li key={i}>
                        <Link to={d.link} className="lista-item">
                          <div>
                            <div className="lista-item-titulo" style={{ fontWeight: 500 }}>{d.descricao}</div>
                            <div className="lista-item-sub">{formatarDataHora(d.dataHora)}</div>
                          </div>
                        </Link>
                      </li>
                    ))}
                  </ul>
                )}
              </Card>
              <Card titulo={`Notificações${dados.notificacoesNaoLidas ? ` (${dados.notificacoesNaoLidas} novas)` : ''}`} semPadding
                acoes={<Link to="/notificacoes" className="btn btn-secundario btn-pequeno">Ver todas</Link>}>
                {dados.notificacoes.length === 0 ? <Vazio titulo="Nenhuma notificação" /> : (
                  <ul className="lista">
                    {dados.notificacoes.map((n) => (
                      <li key={n.id}>
                        <Link to={n.link || '/notificacoes'} className={`lista-item ${n.lida ? '' : 'nao-lido'}`}>
                          <div>
                            <div className="lista-item-titulo">{n.titulo}</div>
                            <div className="lista-item-sub">{tempoRelativo(n.criadoEm)}</div>
                          </div>
                        </Link>
                      </li>
                    ))}
                  </ul>
                )}
              </Card>
            </div>
          </>
        )}
      </Conteudo>
      <EnviarRelatorioModal aberto={!!enviarPara} solicitacao={enviarPara} aoFechar={() => setEnviarPara(null)} aoEnviar={recarregar} />
    </>
  );
}
