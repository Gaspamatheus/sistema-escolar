import { Link } from 'react-router-dom';
import Icone from './Icone';

/** Componentes visuais reutilizáveis. */

export function CabecalhoPagina({ titulo, descricao, children }) {
  return (
    <div className="cabecalho-pagina">
      <div>
        <h1>{titulo}</h1>
        {descricao && <p>{descricao}</p>}
      </div>
      {children && <div className="cabecalho-acoes">{children}</div>}
    </div>
  );
}

export function Card({ titulo, descricao, acoes, children, semPadding = false, className = '' }) {
  return (
    <section className={`card ${className}`}>
      {(titulo || acoes) && (
        <div className="card-cabecalho">
          <div>
            {titulo && <h2>{titulo}</h2>}
            {descricao && <p>{descricao}</p>}
          </div>
          {acoes && <div className="cabecalho-acoes">{acoes}</div>}
        </div>
      )}
      {semPadding ? children : <div className="card-corpo">{children}</div>}
    </section>
  );
}

export function CardEstatistica({ icone, valor, rotulo, tom = 'azul', para, destaque = false }) {
  const conteudo = (
    <>
      <div className="stat-icone">
        <Icone nome={icone} tamanho={22} />
      </div>
      <div>
        <div className="stat-valor">{valor ?? '—'}</div>
        <div className="stat-rotulo">{rotulo}</div>
      </div>
    </>
  );
  const classe = `stat-card tom-${tom} ${destaque ? 'destaque' : ''}`;
  return para ? (
    <Link to={para} className={classe}>
      {conteudo}
    </Link>
  ) : (
    <div className={classe}>{conteudo}</div>
  );
}

export function Carregando({ texto = 'Carregando...' }) {
  return (
    <div className="carregando">
      <div className="spinner" /> {texto}
    </div>
  );
}

export function Vazio({ titulo = 'Nada por aqui', texto, icone = 'pasta' }) {
  return (
    <div className="vazio">
      <Icone nome={icone} tamanho={34} />
      <strong>{titulo}</strong>
      {texto && <span>{texto}</span>}
    </div>
  );
}

export function Alerta({ tipo = 'erro', children }) {
  return (
    <div className={`alerta alerta-${tipo}`} role={tipo === 'erro' ? 'alert' : undefined}>
      <Icone nome={tipo === 'sucesso' ? 'check' : 'alerta'} tamanho={17} />
      <div>{children}</div>
    </div>
  );
}

/** Wrapper padrão para estados de carregamento/erro de uma consulta. */
export function Conteudo({ carregando, erro, aoTentarNovamente, children }) {
  if (carregando) return <Carregando />;
  if (erro)
    return (
      <div className="card-corpo">
        <Alerta>
          {erro}{' '}
          {aoTentarNovamente && (
            <button className="btn btn-pequeno btn-secundario" onClick={aoTentarNovamente}>
              Tentar novamente
            </button>
          )}
        </Alerta>
      </div>
    );
  return children;
}

export function Campo({ rotulo, obrigatorio, ajuda, children, htmlFor }) {
  return (
    <div className="campo">
      {rotulo && (
        <label htmlFor={htmlFor}>
          {rotulo} {obrigatorio && <span className="obrigatorio">*</span>}
        </label>
      )}
      {children}
      {ajuda && <small>{ajuda}</small>}
    </div>
  );
}

export function Abas({ abas, ativa, aoMudar }) {
  return (
    <div className="abas" role="tablist">
      {abas.map((a) => (
        <button
          key={a.id}
          role="tab"
          aria-selected={ativa === a.id}
          className={`aba ${ativa === a.id ? 'ativa' : ''}`}
          onClick={() => aoMudar(a.id)}
        >
          {a.rotulo}
          {a.contador != null && a.contador > 0 && <span className="badge badge-neutro badge-sem-ponto" style={{ marginLeft: 6 }}>{a.contador}</span>}
        </button>
      ))}
    </div>
  );
}

/** Lista de caixas de seleção múltipla (professores, setores...). */
export function SelecaoMultipla({ itens, selecionados, aoMudar, rotulo = (i) => i.nome, vazio = 'Nenhum item disponível.' }) {
  const alternar = (id) =>
    aoMudar(selecionados.includes(id) ? selecionados.filter((x) => x !== id) : [...selecionados, id]);
  const todos = itens.length > 0 && itens.every((i) => selecionados.includes(i.id));
  return (
    <div>
      <div className="lista-selecao">
        {itens.length === 0 && <div className="texto-fraco" style={{ padding: 8 }}>{vazio}</div>}
        {itens.map((i) => (
          <label key={i.id} className="checkbox">
            <input type="checkbox" checked={selecionados.includes(i.id)} onChange={() => alternar(i.id)} />
            {rotulo(i)}
          </label>
        ))}
      </div>
      {itens.length > 0 && (
        <div className="lista-selecao-acoes" style={{ marginTop: 6 }}>
          <span>{selecionados.length} selecionado(s)</span>
          <button
            type="button"
            className="btn btn-fantasma btn-pequeno"
            onClick={() => aoMudar(todos ? [] : itens.map((i) => i.id))}
          >
            {todos ? 'Limpar seleção' : 'Selecionar todos'}
          </button>
        </div>
      )}
    </div>
  );
}
