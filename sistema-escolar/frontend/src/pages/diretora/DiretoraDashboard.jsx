import { useState } from 'react';
import { Link } from 'react-router-dom';
import { CabecalhoPagina, Card, CardEstatistica, Conteudo, Vazio } from '../../components/Ui';
import StatusBadge from '../../components/StatusBadge';
import { AnaliseModal, RelatorioDetalheModal } from '../../components/ModaisColaboracao';
import { useApi } from '../../hooks/useApi';
import { atestadoService, dashboardService, folgaService } from '../../services/servicos';
import { formatarData, formatarDataHora, tempoRelativo } from '../../services/formatadores';

export default function DiretoraDashboard() {
  const { dados, carregando, erro, recarregar } = useApi(() => dashboardService.diretora(), []);
  const [relatorioId, setRelatorioId] = useState(null);
  const [analise, setAnalise] = useState(null); // { item, tipo }

  const fecharAnalise = (atualizado) => {
    setAnalise(null);
    if (atualizado) recarregar();
  };

  return (
    <>
      <CabecalhoPagina titulo="Painel da direção" descricao="Pendências, prazos e atividades dos professores.">
        <Link to="/avisos?novo=1" className="btn btn-secundario">Publicar aviso</Link>
        <Link to="/relatorios/solicitacoes?nova=1" className="btn btn-primario">Solicitar relatório</Link>
      </CabecalhoPagina>
      <Conteudo carregando={carregando} erro={erro} aoTentarNovamente={recarregar}>
        {dados && (
          <>
            <div className="grid grid-stats mb">
              <CardEstatistica icone="relatorio" tom="verde" valor={dados.relatoriosRecebidos} rotulo="Relatórios recebidos" para="/relatorios" />
              <CardEstatistica icone="relogio" tom="amarelo" valor={dados.relatoriosPendentes} rotulo="Entregas pendentes (no prazo)" para="/relatorios/solicitacoes" />
              <CardEstatistica icone="alerta" tom="vermelho" destaque={dados.relatoriosAtrasados > 0} valor={dados.relatoriosAtrasados} rotulo="Entregas atrasadas" para="/relatorios/solicitacoes" />
              <CardEstatistica icone="medico" tom="azul" valor={dados.atestadosPendentes} rotulo="Atestados aguardando análise" para="/atestados?status=PENDENTE" />
              <CardEstatistica icone="calendario" tom="azul" valor={dados.folgasPendentes} rotulo="Folgas pendentes" para="/folgas?status=PENDENTE" />
              <CardEstatistica icone="megafone" tom="cinza" valor={dados.totalAvisos} rotulo="Avisos publicados" para="/avisos" />
            </div>

            <Card
              titulo="Relatórios atrasados"
              descricao="Professores que não entregaram dentro do prazo definido"
              semPadding
              className="mb"
              acoes={<Link to="/relatorios/solicitacoes" className="btn btn-secundario btn-pequeno">Controle de prazos</Link>}
            >
              {dados.atrasos.length === 0 ? (
                <Vazio icone="check" titulo="Nenhuma entrega atrasada" texto="Todos os professores estão em dia." />
              ) : (
                <div className="tabela-container">
                  <table className="tabela">
                    <thead><tr><th>Professor(a)</th><th>Solicitação</th><th>Prazo</th><th>Atraso</th><th /></tr></thead>
                    <tbody>
                      {dados.atrasos.map((a) => (
                        <tr key={`${a.solicitacaoId}-${a.professorId}`} className="linha-atrasada">
                          <td className="negrito">{a.professorNome}</td>
                          <td>{a.solicitacaoTitulo}</td>
                          <td>{formatarDataHora(a.prazo)}</td>
                          <td><StatusBadge status="ATRASADO" texto={a.diasAtraso > 0 ? `${a.diasAtraso} dia(s)` : 'Hoje'} /></td>
                          <td className="acoes"><Link className="btn btn-secundario btn-pequeno" to={`/relatorios/solicitacoes/${a.solicitacaoId}`}>Ver</Link></td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </Card>

            <div className="grid grid-2 mb">
              <Card titulo="Atestados aguardando análise" semPadding acoes={<Link to="/atestados?status=PENDENTE" className="btn btn-secundario btn-pequeno">Ver todos</Link>}>
                {dados.atestadosAguardando.length === 0 ? <Vazio icone="check" titulo="Nenhum atestado pendente" /> : (
                  <ul className="lista">
                    {dados.atestadosAguardando.map((a) => (
                      <li key={a.id} className="lista-item">
                        <div>
                          <div className="lista-item-titulo">{a.professorNome}</div>
                          <div className="lista-item-sub">{formatarData(a.dataInicio)} a {formatarData(a.dataFim)} · enviado {tempoRelativo(a.enviadoEm)}</div>
                        </div>
                        <button className="btn btn-primario btn-pequeno" onClick={() => setAnalise({ item: a, tipo: 'atestado' })}>Analisar</button>
                      </li>
                    ))}
                  </ul>
                )}
              </Card>
              <Card titulo="Folgas pendentes" semPadding acoes={<Link to="/folgas?status=PENDENTE" className="btn btn-secundario btn-pequeno">Ver todas</Link>}>
                {dados.folgasAguardando.length === 0 ? <Vazio icone="check" titulo="Nenhuma folga pendente" /> : (
                  <ul className="lista">
                    {dados.folgasAguardando.map((f) => (
                      <li key={f.id} className="lista-item">
                        <div>
                          <div className="lista-item-titulo">{f.professorNome}</div>
                          <div className="lista-item-sub">Folga em {formatarData(f.dataFolga)} · {f.motivo.slice(0, 60)}</div>
                        </div>
                        <button className="btn btn-primario btn-pequeno" onClick={() => setAnalise({ item: f, tipo: 'folga' })}>Analisar</button>
                      </li>
                    ))}
                  </ul>
                )}
              </Card>
            </div>

            <div className="grid grid-3">
              <Card titulo="Relatórios recebidos" semPadding>
                {dados.relatoriosRecentes.length === 0 ? <Vazio titulo="Nenhum relatório recebido" /> : (
                  <ul className="lista">
                    {dados.relatoriosRecentes.map((r) => (
                      <li key={r.id} className="lista-item">
                        <div>
                          <div className="lista-item-titulo">{r.titulo}</div>
                          <div className="lista-item-sub">{r.professorNome} · {tempoRelativo(r.enviadoEm)} {r.foraDoPrazo && '· fora do prazo'}</div>
                        </div>
                        <button className="btn btn-secundario btn-pequeno" onClick={() => setRelatorioId(r.id)}>Abrir</button>
                      </li>
                    ))}
                  </ul>
                )}
              </Card>
              <Card titulo="Avisos recentes" semPadding acoes={<Link to="/avisos" className="btn btn-secundario btn-pequeno">Ver todos</Link>}>
                {dados.avisosRecentes.length === 0 ? <Vazio titulo="Nenhum aviso publicado" /> : (
                  <ul className="lista">
                    {dados.avisosRecentes.map((a) => (
                      <li key={a.id}>
                        <Link to={`/avisos/${a.id}`} className="lista-item">
                          <div>
                            <div className="lista-item-titulo">{a.titulo}</div>
                            <div className="lista-item-sub">{formatarDataHora(a.publicadoEm)}</div>
                          </div>
                          <span className="texto-fraco">{a.totalVisualizacoes}/{a.totalProfessores} leram</span>
                        </Link>
                      </li>
                    ))}
                  </ul>
                )}
              </Card>
              <Card titulo="Atividades recentes" semPadding>
                {dados.atividadesRecentes.length === 0 ? <Vazio titulo="Nenhuma atividade ainda" /> : (
                  <ul className="linha-tempo">
                    {dados.atividadesRecentes.map((at, i) => (
                      <li key={i}>
                        <Link to={at.link} style={{ color: 'inherit' }}>
                          <strong>{at.professorNome}</strong> — {at.descricao}
                        </Link>
                        <div className="quando">{formatarDataHora(at.dataHora)}</div>
                      </li>
                    ))}
                  </ul>
                )}
              </Card>
            </div>
          </>
        )}
      </Conteudo>
      <RelatorioDetalheModal relatorioId={relatorioId} aoFechar={() => setRelatorioId(null)} />
      {analise && (
        <AnaliseModal
          item={analise.item}
          tipo={analise.tipo}
          podeDecidir
          aoDecidir={analise.tipo === 'atestado' ? atestadoService.decidir : folgaService.decidir}
          aoFechar={fecharAnalise}
        />
      )}
    </>
  );
}
