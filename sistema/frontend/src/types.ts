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
