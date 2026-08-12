package db.migration;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.Statement;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

public class V4__AddPostgisSpatialColumns extends BaseJavaMigration {

    @Override
    public void migrate(Context context) throws Exception {
        Connection connection = context.getConnection();
        DatabaseMetaData metadata = connection.getMetaData();
        if (!"PostgreSQL".equalsIgnoreCase(metadata.getDatabaseProductName())) {
            return;
        }

        try (Statement statement = connection.createStatement()) {
            statement.execute("create extension if not exists postgis");
            statement.execute("""
                    alter table places
                        add column if not exists location_geom geometry(Point, 4326)
                        generated always as (st_setsrid(st_makepoint(longitude, latitude), 4326)) stored
                    """);
            statement.execute("""
                    alter table places
                        add column if not exists location_geog geography(Point, 4326)
                        generated always as (st_setsrid(st_makepoint(longitude, latitude), 4326)::geography) stored
                    """);
            statement.execute("""
                    create index if not exists places_location_geom_gist
                        on places using gist (location_geom)
                    """);
            statement.execute("""
                    create index if not exists places_location_geog_gist
                        on places using gist (location_geog)
                    """);
        }
    }
}
