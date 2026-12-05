package com.vehiclecare.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Hibernate's {@code ddl-auto=update} creates new columns but does not drop
 * existing {@code NOT NULL} constraints. Databases created before the optional
 * vehicle fields became nullable still reject null values for them.
 *
 * <p>This runner relaxes those constraints in place and normalizes legacy empty
 * image values to {@code null}. It only runs statements that are needed, so it is
 * safe on fresh databases and repeats without side effects. No vehicle rows are
 * deleted or rewritten apart from empty image/location strings.</p>
 */
@Component
public class VehicleSchemaMigration implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(VehicleSchemaMigration.class);

    private static final List<String> OPTIONAL_COLUMNS = List.of(
            "model_year", "color", "fuel_type", "mileage", "image_url", "retrieval_location");

    private final JdbcTemplate jdbcTemplate;

    public VehicleSchemaMigration(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            Set<String> notNullColumns = notNullColumns("vehicles");
            for (String column : OPTIONAL_COLUMNS) {
                if (notNullColumns.contains(column)) {
                    jdbcTemplate.execute(
                            "ALTER TABLE vehicles ALTER COLUMN " + column + " DROP NOT NULL");
                    log.info("Relaxed NOT NULL constraint on vehicles.{}", column);
                }
            }

            int images = jdbcTemplate.update(
                    "UPDATE vehicles SET image_url = NULL WHERE image_url = ''");
            int locations = jdbcTemplate.update(
                    "UPDATE vehicles SET retrieval_location = NULL WHERE retrieval_location = ''");
            if (images + locations > 0) {
                log.info("Normalized {} legacy empty vehicle image/location value(s) to null.",
                        images + locations);
            }
        } catch (Exception ex) {
            // Schema upgrades must not prevent the application from starting.
            log.warn("Vehicle schema migration skipped: {}", ex.getMessage());
        }
    }

    private Set<String> notNullColumns(String tableName) throws SQLException {
        Set<String> result = new HashSet<>();
        try (Connection connection = jdbcTemplate.getDataSource().getConnection()) {
            DatabaseMetaData metaData = connection.getMetaData();
            String actualTable = findTable(connection, metaData, tableName);
            if (actualTable == null) {
                return result;
            }
            try (ResultSet columns = metaData.getColumns(
                    connection.getCatalog(), connection.getSchema(), actualTable, "%")) {
                while (columns.next()) {
                    if (columns.getInt("NULLABLE") == DatabaseMetaData.columnNoNulls) {
                        result.add(columns.getString("COLUMN_NAME").toLowerCase(Locale.ROOT));
                    }
                }
            }
        }
        return result;
    }

    private String findTable(Connection connection, DatabaseMetaData metaData, String tableName)
            throws SQLException {
        try (ResultSet tables = metaData.getTables(
                connection.getCatalog(), connection.getSchema(), "%", new String[]{"TABLE"})) {
            while (tables.next()) {
                String candidate = tables.getString("TABLE_NAME");
                if (candidate.equalsIgnoreCase(tableName)) {
                    return candidate;
                }
            }
        }
        return null;
    }
}
