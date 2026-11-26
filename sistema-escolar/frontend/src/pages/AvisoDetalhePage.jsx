import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import Icone from '../components/Icone';
import ListaAnexos from '../components/ListaAnexos';
import StatusBadge from '../components/StatusBadge';
import { Abas, Card, Conteudo, Vazio } from '../components/Ui';
import { useApi } from '../hooks/useApi';
import { useAuth } from '../hooks/useAuth';
import { avisoService } from '../services/servicos';
import { formatarDataHora } from '../services/formatadores';

/** Abertura do aviso. Para professores, o backend registra a leitura nesta chamada. */
export default function AvisoDetalhePage() {
  const { id } = useParams();
  const { usuario } = useAuth();
  const ehDiretora = usuario.perfil === 'DIRETORA';
  const aviso = useApi(() => avisoService.abrir(id), [id]);
  const leitura = useApi(() => (ehDiretora ? avisoService.leitura(id) : Promise.resolve(null)), [id, ehDiretora]);
  const [aba, setAba] = useState('todos');

  const linhas = (leitura.dados?.professores || []).filter((p) =>
    aba === 'todos' ? true : aba === 'sim' ? p.visualizado : !p.visualizado,
  );

  return (
    <>
      <div className="mb">
        <Link to="/avisos" className="btn btn-fantasma btn-pequeno"><Icone nome="esquerda" tamanho={15} /> Voltar para avisos</Link>
      </div>
      <Conteudo carregando={aviso.carregando} erro={aviso.erro} aoTentarNovamente={aviso.recarregar}>
        {aviso.dados && (
          <>
            <Card className="mb">
              <h1>{aviso.dados.titulo}</h1>
              <div className="aviso-meta" style={{ marginBottom: 18 }}>
                <span>Publicado em {formatarDataHora(aviso.dados.publicadoEm)}</span>
                <span>por {aviso.dados.autorNome}</span>
                {!ehDiretora && aviso.dados.visualizadoEm && <span>Lido em {formatarDataHora(aviso.dados.visualizadoEm)}</span>}
              </div>
              <div className="quebra" style={{ fontSize: '0.98rem' }}>{aviso.dados.conteudo}</div>
              {aviso.dados.anexos.length > 0 && (
                <div className="mt">
                  <h3 style={{ marginBottom: 10 }}>Anexos</h3>
                  <ListaAnexos anexos={aviso.dados.anexos} />
                </div>
              )}
            </Card>

            {ehDiretora && (
              <Card
                titulo="Registro de leitura"
                descricao={leitura.dados ? `${leitura.dados.totalVisualizaram} de ${leitura.dados.totalProfessores} professores ativos visualizaram este aviso` : ''}
                semPadding
              >
                <Conteudo carregando={leitura.carregando} erro={leitura.erro} aoTentarNovamente={leitura.recarregar}>
                  {leitura.dados && (
                    <>
                      <div style={{ padding: '0 20px' }}>
                        <Abas
                          ativa={aba}
                          aoMudar={setAba}
                          abas={[
                            { id: 'todos', rotulo: 'Todos', contador: leitura.dados.totalProfessores },
                            { id: 'sim', rotulo: 'Visualizaram', contador: leitura.dados.totalVisualizaram },
                            { id: 'nao', rotulo: 'Não visualizaram', contador: leitura.dados.totalProfessores - leitura.dados.totalVisualizaram },
                          ]}
                        />
                      </div>
                      {linhas.length === 0 ? <Vazio titulo="Nenhum professor nesta lista" /> : (
                        <div className="tabela-container">
                          <table className="tabela">
                            <thead><tr><th>Professor(a)</th><th>Matrícula</th><th>Situação</th><th>Data e hora da visualização</th></tr></thead>
                            <tbody>
                              {linhas.map((p) => (
                                <tr key={p.professorId}>
                                  <td className="negrito">{p.nome}</td>
                                  <td>{p.matricula}</td>
                                  <td><StatusBadge status={p.visualizado ? 'LIDO' : 'NAO_LIDO'} /></td>
                                  <td>{formatarDataHora(p.visualizadoEm)}</td>
                                </tr>
                              ))}
                            </tbody>
                          </table>
                        </div>
                      )}
                    </>
                  )}
                </Conteudo>
              </Card>
            )}
          </>
        )}
      </Conteudo>
    </>
  );
}
