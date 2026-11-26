import { useRef, useState } from 'react';
import Icone from './Icone';
import { formatarTamanho } from '../services/formatadores';

const TAMANHO_MAXIMO = 10 * 1024 * 1024;

/**
 * Seleção de arquivos com arrastar-e-soltar e validação prévia de extensão e tamanho
 * (a validação definitiva é feita no backend).
 */
export default function SeletorArquivos({
  arquivos,
  aoMudar,
  multiplo = false,
  aceitar = '.pdf,.doc,.docx,.xls,.xlsx,.ppt,.pptx,.odt,.ods,.txt,.jpg,.jpeg,.png',
  maximo = 5,
  aoErro,
}) {
  const ref = useRef(null);
  const [arrastando, setArrastando] = useState(false);
  const extensoes = aceitar.split(',').map((e) => e.trim().toLowerCase());

  const adicionar = (lista) => {
    const novos = [];
    for (const f of Array.from(lista)) {
      const ext = `.${f.name.split('.').pop().toLowerCase()}`;
      if (!extensoes.includes(ext)) {
        aoErro?.(`Tipo de arquivo não permitido: ${f.name}`);
        continue;
      }
      if (f.size > TAMANHO_MAXIMO) {
        aoErro?.(`O arquivo ${f.name} excede 10 MB.`);
        continue;
      }
      novos.push(f);
    }
    if (!novos.length) return;
    if (!multiplo) {
      aoMudar([novos[0]]);
      return;
    }
    const combinados = [...arquivos, ...novos].slice(0, maximo);
    if (arquivos.length + novos.length > maximo) aoErro?.(`Máximo de ${maximo} arquivos por envio.`);
    aoMudar(combinados);
  };

  return (
    <div>
      <div
        className={`upload ${arrastando ? 'arrastando' : ''}`}
        role="button"
        tabIndex={0}
        onClick={() => ref.current?.click()}
        onKeyDown={(e) => (e.key === 'Enter' || e.key === ' ') && ref.current?.click()}
        onDragOver={(e) => {
          e.preventDefault();
          setArrastando(true);
        }}
        onDragLeave={() => setArrastando(false)}
        onDrop={(e) => {
          e.preventDefault();
          setArrastando(false);
          adicionar(e.dataTransfer.files);
        }}
      >
        <input
          ref={ref}
          type="file"
          multiple={multiplo}
          accept={aceitar}
          onChange={(e) => {
            adicionar(e.target.files);
            e.target.value = '';
          }}
        />
        <Icone nome="upload" tamanho={22} />
        <div>
          <strong>Clique para selecionar</strong> ou arraste {multiplo ? 'os arquivos' : 'o arquivo'} aqui
        </div>
        <small>
          {extensoes.join(', ').replaceAll('.', '').toUpperCase()} — até 10 MB{multiplo ? ` (máx. ${maximo} arquivos)` : ''}
        </small>
      </div>
      {arquivos.length > 0 && (
        <ul className="upload-lista">
          {arquivos.map((f, i) => (
            <li key={`${f.name}-${i}`}>
              <span className="anexo-info">
                <Icone nome="arquivo" tamanho={16} />
                <span className="anexo-nome">{f.name}</span>
                <span className="anexo-tamanho">{formatarTamanho(f.size)}</span>
              </span>
              <button
                type="button"
                className="btn btn-fantasma btn-pequeno"
                onClick={() => aoMudar(arquivos.filter((_, j) => j !== i))}
                aria-label={`Remover ${f.name}`}
              >
                <Icone nome="fechar" tamanho={14} />
              </button>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
