package com.gestao.equipe.security;

import org.hibernate.engine.jdbc.connections.spi.MultiTenantConnectionProvider;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.regex.Pattern;

/**
 * Pega uma conexao do pool e ajusta o {@code search_path} para o schema do tenant
 * antes de qualquer query. {@code , public} no fim garante que as tabelas master
 * continuam acessiveis mesmo dentro de uma request de tenant.
 */
@Component
public class MultiTenantConnectionProviderImpl implements MultiTenantConnectionProvider<String> {

    /** So permite identificadores de schema seguros (evita SQL injection no SET search_path). */
    private static final Pattern SCHEMA_SAFE = Pattern.compile("^[a-z0-9_]+$");

    private final transient DataSource dataSource;

    public MultiTenantConnectionProviderImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Connection getAnyConnection() throws SQLException {
        return dataSource.getConnection();
    }

    @Override
    public void releaseAnyConnection(Connection connection) throws SQLException {
        connection.close();
    }

    @Override
    public Connection getConnection(String tenantIdentifier) throws SQLException {
        Connection connection = getAnyConnection();
        String schema = sanitize(tenantIdentifier);
        try (Statement st = connection.createStatement()) {
            st.execute("SET search_path TO \"" + schema + "\", public");
        }
        return connection;
    }

    @Override
    public void releaseConnection(String tenantIdentifier, Connection connection) throws SQLException {
        // Reseta o search_path antes de devolver a conexao para o pool.
        try (Statement st = connection.createStatement()) {
            st.execute("SET search_path TO public");
        } catch (SQLException ignored) {
            // best-effort; conexao sera fechada de qualquer forma
        }
        connection.close();
    }

    @Override
    public boolean supportsAggressiveRelease() {
        return false;
    }

    @Override
    public boolean isUnwrappableAs(Class<?> unwrapType) {
        return false;
    }

    @Override
    public <T> T unwrap(Class<T> unwrapType) {
        return null;
    }

    private static String sanitize(String tenantIdentifier) {
        String schema = (tenantIdentifier == null || tenantIdentifier.isBlank())
                ? TenantContext.DEFAULT_TENANT
                : tenantIdentifier;
        if (!SCHEMA_SAFE.matcher(schema).matches()) {
            throw new IllegalArgumentException("Identificador de tenant invalido: " + tenantIdentifier);
        }
        return schema;
    }
}
