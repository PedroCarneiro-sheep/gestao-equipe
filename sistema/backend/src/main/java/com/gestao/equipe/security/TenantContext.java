package com.gestao.equipe.security;

/**
 * Guarda o schema do tenant atual na thread da request.
 * Setado pelo {@link TenantFilter} (via subdominio) ou manualmente pelos
 * schedulers/onboarding. Sempre limpar no finally pra nao vazar entre threads
 * do pool do servidor.
 */
public final class TenantContext {

    /** Schema usado quando nenhum tenant esta no contexto (acesso ao master). */
    public static final String DEFAULT_TENANT = "public";

    private static final ThreadLocal<String> CURRENT = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void set(String schema) {
        CURRENT.set(schema);
    }

    public static String get() {
        return CURRENT.get();
    }

    public static void clear() {
        CURRENT.remove();
    }
}
