package com.gestao.equipe.enums;

/**
 * Niveis da hierarquia dentro de uma organizacao (tenant).
 * SUPERADMIN_GLOBAL fica fora desta enum: ele gerencia organizacoes no master
 * e nao mora em schema de tenant.
 */
public enum NivelHierarquico {
    ADMINISTRADOR,
    GERENTE,
    LIDER,
    MEMBRO
}
