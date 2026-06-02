export type Nivel = 'ADMINISTRADOR' | 'GERENTE' | 'LIDER' | 'MEMBRO';

export const NIVEL_LABEL: Record<Nivel, string> = {
  ADMINISTRADOR: 'Administrador',
  GERENTE: 'Gerente',
  LIDER: 'Líder',
  MEMBRO: 'Membro',
};

export interface Usuario {
  id: string;
  nome: string;
  email: string;
  nivel: Nivel;
  equipeId: string | null;
  ativo: boolean;
  criadoEm: string;
}

export interface SessionInfo {
  usuario: Usuario;
  slug: string;
}

export interface Departamento {
  id: string;
  nome: string;
  ativo: boolean;
  criadoEm: string;
}

export interface Equipe {
  id: string;
  nome: string;
  liderId: string;
  liderNome: string | null;
  gerenteId: string;
  gerenteNome: string | null;
  departamentoId: string | null;
  departamentoNome: string | null;
  qtdMembros: number;
  ativo: boolean;
  criadoEm: string;
}

export interface SegmentoServico {
  id: string;
  nome: string;
  descricao: string | null;
  ativo: boolean;
  criadoEm: string;
}

export type Periodicidade = 'MENSAL' | 'ANUAL' | 'SOB_DEMANDA';

export const PERIODICIDADE_LABEL: Record<Periodicidade, string> = {
  MENSAL: 'Mensal',
  ANUAL: 'Anual',
  SOB_DEMANDA: 'Sob demanda',
};

export interface TarefaPadrao {
  id: string;
  segmentoId: string;
  titulo: string;
  descricao: string | null;
  diaReferencia: number | null;
  periodicidade: Periodicidade;
  ativo: boolean;
  criadoEm: string;
}

export type StatusTarefa =
  | 'PENDENTE'
  | 'EM_ANDAMENTO'
  | 'AGUARDANDO_APROVACAO'
  | 'REPROVADA'
  | 'CONCLUIDA';

export const STATUS_LABEL: Record<StatusTarefa, string> = {
  PENDENTE: 'Pendente',
  EM_ANDAMENTO: 'Em andamento',
  AGUARDANDO_APROVACAO: 'Aguardando aprovação',
  REPROVADA: 'Reprovada',
  CONCLUIDA: 'Concluída',
};

export type Prioridade = 'ALTA' | 'MEDIA' | 'BAIXA';

export const PRIORIDADE_LABEL: Record<Prioridade, string> = {
  ALTA: 'Alta',
  MEDIA: 'Média',
  BAIXA: 'Baixa',
};

export type Recorrencia = 'UNICA' | 'MENSAL' | 'ANUAL';

export const RECORRENCIA_LABEL: Record<Recorrencia, string> = {
  UNICA: 'Única',
  MENSAL: 'Mensal',
  ANUAL: 'Anual',
};

export type AcaoAprovacao = 'ENVIADA_APROVACAO' | 'APROVADA' | 'REPROVADA';

export const ACAO_LABEL: Record<AcaoAprovacao, string> = {
  ENVIADA_APROVACAO: 'Enviada para aprovação',
  APROVADA: 'Aprovada',
  REPROVADA: 'Reprovada',
};

export interface ResponsavelTarefa {
  id: string;
  nome: string;
}

export interface HistoricoAprovacao {
  id: string;
  acao: AcaoAprovacao;
  atorId: string;
  atorNome: string | null;
  comentario: string | null;
  criadoEm: string;
}

export interface Tarefa {
  id: string;
  titulo: string;
  descricao: string | null;
  segmentoId: string;
  segmentoNome: string | null;
  equipeId: string;
  equipeNome: string | null;
  criadaPor: string;
  criadaPorNome: string | null;
  prioridade: Prioridade;
  status: StatusTarefa;
  atrasada: boolean;
  prazo: string;
  recorrencia: Recorrencia;
  observacoes: string | null;
  responsaveis: ResponsavelTarefa[];
  historico: HistoricoAprovacao[];
  criadoEm: string;
  atualizadoEm: string | null;
}
