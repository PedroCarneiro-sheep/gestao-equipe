import { useAuth } from './AuthContext';
import type { Nivel } from '../types';

/** Quem (chave) pode criar quais niveis — espelha a matriz do backend (UsuarioService). */
const PODE_CRIAR: Record<Nivel, Nivel[]> = {
  ADMINISTRADOR: ['GERENTE', 'LIDER', 'MEMBRO'],
  GERENTE: ['LIDER', 'MEMBRO'],
  LIDER: ['MEMBRO'],
  MEMBRO: [],
};

/**
 * Permissoes derivadas do nivel do usuario logado. So decide o que MOSTRAR — a
 * autorizacao de verdade e sempre no backend (defense-in-depth).
 */
export function usePermissao() {
  const { usuario } = useAuth();
  const nivel = usuario?.nivel;

  return {
    nivel,
    isAdmin: nivel === 'ADMINISTRADOR',
    podeCriarUsuarios: !!nivel && PODE_CRIAR[nivel].length > 0,
    podeEditarUsuarios: nivel === 'ADMINISTRADOR' || nivel === 'GERENTE',
    niveisQuePodeCriar: nivel ? PODE_CRIAR[nivel] : [],
    // Estrutura organizacional (Fase 3)
    podeGerenciarDepartamentos: nivel === 'ADMINISTRADOR',
    podeGerenciarSegmentos: nivel === 'ADMINISTRADOR',
    podeVerEstrutura: nivel === 'ADMINISTRADOR' || nivel === 'GERENTE' || nivel === 'LIDER',
    podeGerenciarEquipes: nivel === 'ADMINISTRADOR' || nivel === 'GERENTE',
    podeAlocarMembros: nivel === 'ADMINISTRADOR' || nivel === 'LIDER',
    // Tarefas (Fase 4)
    podeCriarTarefas: nivel === 'ADMINISTRADOR' || nivel === 'GERENTE' || nivel === 'LIDER',
    podeGerirTarefas: nivel === 'ADMINISTRADOR' || nivel === 'GERENTE' || nivel === 'LIDER',
    podeAtribuirResponsaveis: nivel === 'ADMINISTRADOR' || nivel === 'LIDER',
    podeAprovar: nivel === 'ADMINISTRADOR' || nivel === 'LIDER',
    isMembro: nivel === 'MEMBRO',
  };
}
