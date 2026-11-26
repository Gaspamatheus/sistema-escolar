const STATUS = {
  // Solicitações de relatório (calculado pelo backend)
  ENTREGUE: ['Entregue', 'sucesso'],
  ATRASADO: ['Atrasado', 'perigo'],
  // Atestados e folgas
  PENDENTE: ['Pendente', 'alerta'],
  APROVADO: ['Aprovado', 'sucesso'],
  REPROVADO: ['Reprovado', 'perigo'],
  APROVADA: ['Aprovada', 'sucesso'],
  REPROVADA: ['Reprovada', 'perigo'],
  // Genéricos
  ATIVO: ['Ativo', 'sucesso'],
  INATIVO: ['Inativo', 'neutro'],
  LIDO: ['Visualizado', 'sucesso'],
  NAO_LIDO: ['Não visualizado', 'neutro'],
};

export default function StatusBadge({ status, texto }) {
  const [rotulo, tom] = STATUS[status] || [status, 'neutro'];
  return <span className={`badge badge-${tom}`}>{texto || rotulo}</span>;
}
