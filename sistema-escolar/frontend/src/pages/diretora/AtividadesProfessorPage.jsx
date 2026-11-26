import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import Icone from '../../components/Icone';
import StatusBadge from '../../components/StatusBadge';
import { AnaliseModal, RelatorioDetalheModal } from '../../components/ModaisColaboracao';
import { Abas, Card, CardEstatistica, Conteudo, Vazio } from '../../components/Ui';
import { useApi } from '../../hooks/useApi';
import { atestadoService, folgaService, professorService } from '../../services/servicos';
import { formatarData, formatarDataHora } from '../../services/formatadores';

/** Acompanhamento individual das atividades de um professor (visão da diretora). */
export default function AtividadesProfessorPage() {
  const { id } = useParams();
  const { dados, carregando, erro, recarregar } = useApi(() => professorService.atividades(id), [id]);
  const [aba, setAba] = useState('linha');
  const [relatorioId, setRelatorioId] = useState(null);
  const [analise, setAnalise] = useState(null);

  return (
    <>
      <div className="mb">
        <Link to="/professores" className="btn btn-fantasma btn-pequeno"><Icone nome="esquerda" tamanho={15} /> Voltar para professores</Link>
      </div>
      <Conteudo carregando={carregando} erro={erro} aoTentarNovamente={recarregar}>
        {dados && (
          <>
            <div className="cabecalho-pagina">
              <div>
                <h1>{dados.professor.nome}</h1>
                <p>
                  Matrícula {dados.professor.matricula}
                  {dados.professor.disciplina ? ` · ${dados.professor.disciplina}` : ''}
                  {dados.professor.setores.length ? ` · ${dados.professor.setores.map((s) => s.nome).join(', ')}` : ''}
                </p>
              </div>
              <StatusBadge status={dados.professor.ativo ? 'ATIVO' : 'INATIVO'} />
            </div>
            <div className="grid grid-stats mb">
              <CardEstatistica icone="megafone" valor={`${dados.avisosLidos}/${dados.totalAvisos}`} rotulo="Avisos lidos" />
              <CardEstatistica icone="check" tom="verde" valor={dados.entregues} rotulo="Relatórios entregues" />
              <CardEstatistica icone="relogio" tom="amarelo" valor={dados.pendentes} rotulo="Relatórios pendentes" />
              <CardEstatistica icone="alerta" tom="vermelho" destaque={dados.atrasados > 0} valor={dados.atrasados} rotulo="Relatórios atrasados" />
            </div>
            <Card semPadding>
              <div style={{ padding: '0 20px' }}>
                <Abas
                  ativa={aba}
                  aoMudar={setAba}
                  abas={[
                    { id: 'linha', rotulo: 'Linha do tempo' },
                    { id: 'solicitacoes', rotulo: 'Solicitações', contador: dados.solicitacoes.length },
                    { id: 'relatorios', rotulo: 'Relatórios', contador: dados.relatorios.length },
                    { id: 'atestados', rotulo: 'Atestados', contador: dados.atestados.length },
                    { id: 'folgas', rotulo: 'Folgas', contador: dados.folgas.length },
                  ]}
                />
              </div>
              {aba === 'linha' && (dados.linhaDoTempo.length === 0 ? <Vazio titulo="Nenhuma atividade registrada" /> : (
                <ul className="linha-tempo" style={{ paddingBottom: 16 }}>
                  {dados.linhaDoTempo.map((a, i) => (
                    <li key={i}><Link to={a.link} style={{ color: 'inherit' }}>{a.descricao}</Link><div className="quando">{formatarDataHora(a.dataHora)}</div></li>
                  ))}
                </ul>
              ))}
              {aba === 'solicitacoes' && (dados.solicitacoes.length === 0 ? <Vazio titulo="Nenhuma solicitação" /> : (
                <div className="tabela-container"><table className="tabela">
                  <thead><tr><th>Solicitação</th><th>Prazo</th><th>Status</th></tr></thead>
                  <tbody>{dados.solicitacoes.map((s) => (
                    <tr key={s.id} className={s.meuStatus === 'ATRASADO' ? 'linha-atrasada' : ''}>
                      <td><Link to={`/relatorios/solicitacoes/${s.id}`}>{s.titulo}</Link></td>
                      <td>{formatarDataHora(s.prazo)}</td>
                      <td><StatusBadge status={s.meuStatus} /></td>
                    </tr>))}</tbody>
                </table></div>
              ))}
              {aba === 'relatorios' && (dados.relatorios.length === 0 ? <Vazio titulo="Nenhum relatório enviado" /> : (
                <div className="tabela-container"><table className="tabela">
                  <thead><tr><th>Relatório</th><th>Solicitação</th><th>Enviado em</th><th /></tr></thead>
                  <tbody>{dados.relatorios.map((r) => (
                    <tr key={r.id}>
                      <td className="negrito">{r.titulo}</td>
                      <td>{r.solicitacaoTitulo || 'Avulso'}</td>
                      <td>{formatarDataHora(r.enviadoEm)} {r.foraDoPrazo && <StatusBadge status="ATRASADO" texto="Fora do prazo" />}</td>
                      <td className="acoes"><button className="btn btn-secundario btn-pequeno" onClick={() => setRelatorioId(r.id)}>Abrir</button></td>
                    </tr>))}</tbody>
                </table></div>
              ))}
              {aba === 'atestados' && (dados.atestados.length === 0 ? <Vazio titulo="Nenhum atestado" /> : (
                <div className="tabela-container"><table className="tabela">
                  <thead><tr><th>Período</th><th>Enviado em</th><th>Status</th><th /></tr></thead>
                  <tbody>{dados.atestados.map((a) => (
                    <tr key={a.id}>
                      <td>{formatarData(a.dataInicio)} a {formatarData(a.dataFim)}</td>
                      <td>{formatarDataHora(a.enviadoEm)}</td>
                      <td><StatusBadge status={a.status} /></td>
                      <td className="acoes"><button className="btn btn-secundario btn-pequeno" onClick={() => setAnalise({ item: a, tipo: 'atestado' })}>Detalhes</button></td>
                    </tr>))}</tbody>
                </table></div>
              ))}
              {aba === 'folgas' && (dados.folgas.length === 0 ? <Vazio titulo="Nenhuma folga solicitada" /> : (
                <div className="tabela-container"><table className="tabela">
                  <thead><tr><th>Data</th><th>Motivo</th><th>Status</th><th /></tr></thead>
                  <tbody>{dados.folgas.map((f) => (
                    <tr key={f.id}>
                      <td>{formatarData(f.dataFolga)}</td>
                      <td>{f.motivo.slice(0, 70)}</td>
                      <td><StatusBadge status={f.status} /></td>
                      <td className="acoes"><button className="btn btn-secundario btn-pequeno" onClick={() => setAnalise({ item: f, tipo: 'folga' })}>Detalhes</button></td>
                    </tr>))}</tbody>
                </table></div>
              ))}
            </Card>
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
          aoFechar={(atualizado) => { setAnalise(null); if (atualizado) recarregar(); }}
        />
      )}
    </>
  );
}
