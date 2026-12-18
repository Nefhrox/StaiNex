import java.io.IOException;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class GtfsImportCheck
{
    public static void main(String[] args)
    {
        Path feed_dir = Path.of("gtfs/minimal");
        String route_id = "gtfs-demo";

        // expected route built by hand from the minimal feed files
        Route expected_route = new Route(
            route_id,
            "Demo outbound route",
            List.of(
                new Stop("stop-1", "station"),
                new Stop("stop-2", "square"),
                new Stop("stop-3", "center"),
                new Stop("stop-4", "park"),
                new Stop("stop-5", "university")
            )
        );

        try
        {
            // save_route always inserts a new route, so drop the route left by a previous run
            try (Connection connection = Database.open_connection())
            {
                // stop links must go first because routes are referenced by them
                try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM route_stops WHERE route_id = ?"))
                {
                    statement.setString(1, route_id);
                    statement.executeUpdate();
                }

                // stops are shared with the demo seed and stay in the DB
                try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM routes WHERE id = ?"))
                {
                    statement.setString(1, route_id);
                    statement.executeUpdate();
                }
            }

            // import route from the feed into the DB
            Route imported_route = GtfsImporter.import_route(feed_dir, route_id);

            // importer must return exactly the route that was saved
            if (!imported_route.equals(expected_route))
            {
                throw new IllegalStateException("Imported route does not match expected route: " + imported_route);
            }

            Optional<Route> loaded_route;

            // read the route back through the regular repository path
            try (Connection connection = Database.open_connection())
            {
                loaded_route = RouteRepository.find_route(connection, route_id);
            }

            // route must be in the DB with the same name and stop order
            if (loaded_route.isEmpty() || !loaded_route.get().equals(expected_route))
            {
                throw new IllegalStateException("Imported route was not loaded back unchanged: " + loaded_route);
            }
        }
        catch (IOException exception)
        {
            System.err.println("GTFS import check failed: " + exception.getMessage());
            System.exit(1);
        }
        catch (SQLException exception)
        {
            System.err.println("GTFS import check failed. SQLSTATE: " + exception.getSQLState());
            System.exit(1);
        }
        catch (IllegalStateException exception)
        {
            System.err.println(exception.getMessage());
            System.exit(1);
        }

        // route is kept in the DB so the console simulation can use it
        System.out.println("GTFS import check passed: route " + route_id + " saved to DB and loaded back unchanged. The route is kept for the console simulation.");
    }
}
