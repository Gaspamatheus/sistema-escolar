const fmtData = new Intl.DateTimeFormat('pt-BR', { day: '2-digit', month: '2-digit', year: 'numeric' });
const fmtDataHora = new Intl.DateTimeFormat('pt-BR', {
  day: '2-digit', month: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit',
});

/** Converte "2026-11-23" ou "2026-11-23T10:15:00" (horário local do servidor) em Date local. */
export function paraData(valor) {
  if (!valor) return null;
  if (/^\d{4}-\d{2}-\d{2}$/.test(valor)) {
    const [a, m, d] = valor.split('-').map(Number);
    return new Date(a, m - 1, d);
  }
  return new Date(valor);
}

export const formatarData = (v) => (v ? fmtData.format(paraData(v)) : '—');
export const formatarDataHora = (v) => (v ? fmtDataHora.format(paraData(v)) : '—');

export function formatarTamanho(bytes) {
  if (bytes == null) return '';
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(0)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

export function tempoRelativo(valor) {
  const d = paraData(valor);
  if (!d) return '';
  const seg = Math.round((Date.now() - d.getTime()) / 1000);
  if (seg < 60) return 'agora mesmo';
  const min = Math.round(seg / 60);
  if (min < 60) return `há ${min} min`;
  const h = Math.round(min / 60);
  if (h < 24) return `há ${h} h`;
  const dias = Math.round(h / 24);
  if (dias < 30) return `há ${dias} dia${dias > 1 ? 's' : ''}`;
  return formatarData(valor);
}

export function iniciais(nome = '') {
  const partes = nome.trim().split(/\s+/).filter(Boolean);
  if (partes.length === 0) return '?';
  return ((partes[0][0] || '') + (partes.length > 1 ? partes[partes.length - 1][0] : '')).toUpperCase();
}

/** Data de hoje no formato aceito por <input type="date">. */
export function hojeISO() {
  const d = new Date();
  const p = (n) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`;
}

export const PERFIS = {
  ADMIN: 'Administrador',
  DIRETORA: 'Diretora',
  PROFESSOR: 'Professor(a)',
};

export const CATEGORIAS_DOCUMENTO = {
  AVISO: 'Aviso',
  RELATORIO: 'Relatório',
  ATESTADO: 'Atestado médico',
  FOLGA: 'Solicitação de folga',
  MANUAL: 'Manual',
};
