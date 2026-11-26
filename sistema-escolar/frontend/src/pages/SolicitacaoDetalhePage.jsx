import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import Icone from '../components/Icone';
import ListaAnexos from '../components/ListaAnexos';
import StatusBadge from '../components/StatusBadge';
import { EnviarRelatorioModal, RelatorioDetalheModal } from '../components/ModaisColaboracao';
import { Alerta, Card, CardEstatistica, Carregando, Conteudo, Vazio } from '../components/Ui';
import { useApi } from '../hooks/useApi';
import { useAuth } from '../hooks/useAuth';
import { relatorioService, solicitacaoRelatorioService } from '../services/servicos';
import { formatarDataHora } from '../services/formatadores';

export default function SolicitacaoDetalhePage() {
  const { id } = useParams();
  const { usuario } = useAuth();
  const ehDiretora = usuario.perfil === 'DIRETORA';
  const { dados: s, carregando, erro, recarregar } = useApi(() => solicitacaoRelatorioService.detalhar(id), [id]);
  const minhaEntrega = useApi(
    () => (!ehDiretora && s?.meuRelatorioId ? relatorioService.detalhar(s.meuRelatorioId) : Promise.resolve(null)),
    [s?.meuRelatorioId, ehDiretora],
  );
  const [relatorioId, setRelatorioId] = useState(null);
  const [enviar, setEnviar] = useState(false);

  return (
    <>
      <div className="mb">
        <Link to="/relatorios/solicitacoes" className="btn btn-fantasma btn-pequeno"><Icone nome="esquerda" tamanho={15} /> Voltar</Link>
      </div>
      <Conteudo carregando={carregando} erro={erro} aoTentarNovamente={recarregar}>
        {s && (
          <>
            <Card className="mb">
              <div className="cabecalho-pagina" style={{ marginBottom: 12 }}>
                <div>
                  <h1>{s.titulo}</h1>
                  <p>Solicitado por {s.criadoPorNome} em {formatarDataHora(s.criadoEm)}</p>
                </div>
                <div>
                  <div className="texto-fraco">Prazo de entrega</div>
                  <div className={`negrito ${s.prazoVencido ? 'texto-perigo' : ''}`} style={{ fontSize: '1.1rem' }}>{formatarDataHora(s.prazo)}</div>
                  {s.prazoVencido && <div className="texto-fraco">Prazo encerrado</div>}
                </div>
              </div>
              {s.descricao ? <div className="quebra">{s.descricao}</div> : <p className="texto-fraco">Sem orientações adicionais.</p>}
            </Card>

            {ehDiretora ? (
              <>
                <div className="grid grid-stats mb">
                  <CardEstatistica icone="usuarios" tom="cinza" valor={s.totalDestinatarios} rotulo="Destinatários" />
                  <CardEstatistica icone="check" tom="verde" valor={s.totalEntregues} rotulo="Entregues" />
                  <CardEstatistica icone="relogio" tom="amarelo" valor={s.totalPendentes} rotulo="Pendentes (no prazo)" />
                  <CardEstatistica icone="alerta" tom="vermelho" destaque={s.totalAtrasados > 0} valor={s.totalAtrasados} rotulo="Atrasados" />
                </div>
                <Card titulo="Situação por professor" descricao="Status calculado individualmente a partir do prazo e da entrega" semPadding>
                  <div className="tabela-container">
                    <table className="tabela">
                      <thead><tr><th>Professor(a)</th><th>Matrícula</th><th>Status</th><th>Enviado em</th><th /></tr></thead>
                      <tbody>
                        {s.destinatarios.map((d) => (
                          <tr key={d.professorId} className={d.status === 'ATRASADO' ? 'linha-atrasada' : ''}>
                            <td className="negrito">{d.nome}</td>
                            <td>{d.matricula}</td>
                            <td>
                              <StatusBadge status={d.status} />{' '}
                              {d.entregueComAtraso && <span className="badge badge-alerta badge-sem-ponto">fora do prazo</span>}
                            </td>
                            <td>{formatarDataHora(d.enviadoEm)}</td>
                            <td className="acoes">
                              {d.relatorioId && <button className="btn btn-secundario btn-pequeno" onClick={() => setRelatorioId(d.relatorioId)}>Ver relatório</button>}
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                </Card>
              </>
            ) : (
              <Card titulo="Minha entrega" acoes={<StatusBadge status={s.meuStatus} />}>
                {s.meuStatus !== 'ENTREGUE' ? (
                  <div className="form">
                    {s.meuStatus === 'ATRASADO' ? (
                      <Alerta>O prazo venceu e seu relatório ainda não foi enviado. Envie o quanto antes: a entrega será registrada como fora do prazo.</Alerta>
                    ) : (
                      <Alerta tipo="info">Envie seu relatório até {formatarDataHora(s.prazo)}.</Alerta>
                    )}
                    <div><button className="btn btn-primario" onClick={() => setEnviar(true)}><Icone nome="upload" tamanho={16} /> Enviar relatório</button></div>
                  </div>
                ) : minhaEntrega.carregando ? <Carregando /> : minhaEntrega.dados ? (
                  <div className="form">
                    <dl className="detalhes">
                      <dt>Título</dt><dd className="negrito">{minhaEntrega.dados.titulo}</dd>
                      <dt>Enviado em</dt>
                      <dd>{formatarDataHora(minhaEntrega.dados.enviadoEm)} {minhaEntrega.dados.foraDoPrazo && <span className="badge badge-alerta badge-sem-ponto">fora do prazo</span>}</dd>
                      {minhaEntrega.dados.observacao && (<><dt>Observações</dt><dd className="quebra">{minhaEntrega.dados.observacao}</dd></>)}
                    </dl>
                    <ListaAnexos anexos={minhaEntrega.dados.anexos} />
                  </div>
                ) : <Vazio titulo="Entrega não encontrada" />}
              </Card>
            )}
          </>
        )}
      </Conteudo>
      <RelatorioDetalheModal relatorioId={relatorioId} aoFechar={() => setRelatorioId(null)} />
      <EnviarRelatorioModal aberto={enviar} solicitacao={s} aoFechar={() => setEnviar(false)} aoEnviar={recarregar} />
    </>
  );
}
