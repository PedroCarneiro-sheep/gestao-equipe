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
