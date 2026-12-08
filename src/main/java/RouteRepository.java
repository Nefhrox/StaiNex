import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class RouteRepository
{
    // add route ID and name to DB
    public static int add_route_info(Connection connection, Route route) throws SQLException
    {
        // dont allow null route
        if (route == null)
        {
            throw new IllegalArgumentException("Route must not be null");
        }

        // SQL command to insert route info
        String sql = "INSERT INTO routes (id, name) VALUES (?, ?)";

        // prepare command using existing connection
        try (PreparedStatement statement = connection.prepareStatement(sql))
        {
            // bind route ID and name to SQL parameters
            statement.setString(1, route.id());
            statement.setString(2, route.name());

            // execute insert and return number of added rows
            return statement.executeUpdate();
        }
    }

    // add existing stop at given position in existing route
    public static int add_route_stop(Connection connection, String route_id, int stop_index, String stop_id) throws SQLException
    {
        // reject null empty or whitespace only route ID
        if (route_id == null || route_id.isBlank())
        {
            throw new IllegalArgumentException("Route ID must not be blank");
        }

        // dont allow negative stop index
        if (stop_index < 0)
        {
            throw new IllegalArgumentException("Stop index must be non-negative");
        }

        // reject null empty or whitespace only stop ID
        if (stop_id == null || stop_id.isBlank())
        {
            throw new IllegalArgumentException("Stop ID must not be blank");
        }

        // SQL command to link route position and stop
        String sql = "INSERT INTO route_stops (route_id, stop_index, stop_id) VALUES (?, ?, ?)";

        // prepare command using existing connection
        try (PreparedStatement statement = connection.prepareStatement(sql))
        {
            // bind route ID stop index and stop ID to SQL parameters
            statement.setString(1, route_id);
            statement.setInt(2, stop_index);
            statement.setString(3, stop_id);

            // execute insert and return number of added rows
            return statement.executeUpdate();
        }
    }

    // save full route with all stops in one transaction
    public static void save_route(Connection connection, Route route) throws SQLException
    {
        if (route == null)
        {
            throw new IllegalArgumentException("Route must not be null");
        }

        // store auto_commit mode
        boolean auto_commit = connection.getAutoCommit();

        // run all changes in one transaction
        connection.setAutoCommit(false);

        try
        {
            String sql = "INSERT INTO stops (id, name) VALUES (?, ?) ON CONFLICT (id) DO NOTHING";

            // insert stop data but if a conflict happens skip operation
            try (PreparedStatement statement = connection.prepareStatement(sql))
            {
                for (Stop stop : route.stops())
                {
                    statement.setString(1, stop.id());
                    statement.setString(2, stop.name());
                    statement.executeUpdate();
                }
            }

            // add route to DB
            add_route_info(connection, route);

            // link all stops to route in index order
            for (int stop_index = 0; stop_index < route.stops().size(); stop_index++)
            {
                add_route_stop(
                    connection,
                    route.id(),
                    stop_index,
                    route.stops().get(stop_index).id()
                );
            }

            // save all changes
            connection.commit();
        }

        // erase all changes if something went wrong
        catch (SQLException | RuntimeException exception)
        {
            connection.rollback();
            throw exception;
        }

        // restore that we have save commit mode before using method
        finally
        {
            connection.setAutoCommit(auto_commit);
        }
    }

    // load full route with all stops from DB
    public static Optional<Route> find_route(Connection connection, String route_id) throws SQLException
    {
        // validate route ID argument
        if (route_id == null || route_id.isBlank())
        {
            throw new IllegalArgumentException("Route ID must not be blank");
        }

        // prepare SQL command
        String sql = "SELECT name FROM routes WHERE id = ?";

        // find route name by ID
        try (PreparedStatement statement = connection.prepareStatement(sql))
        {
            statement.setString(1, route_id);

            try (ResultSet result_set = statement.executeQuery())
            {
                // if route wasnt found return empty object
                if (!result_set.next())
                {
                    return Optional.empty();
                }

                // read route name
                String name = result_set.getString("name");
                List<Stop> stops = find_route_stops(connection, route_id);

                // if route exists but we have no data about stops then data is broken
                if (stops.isEmpty())
                {
                    throw new IllegalStateException("Route " + route_id + " has no stops");
                }

                return Optional.of(new Route(route_id, name, stops));
            }
        }
    }

    // add stops from DB to program
    public static List<Stop> find_route_stops(Connection connection, String route_id) throws SQLException
    {
        // validate route id
        if (route_id == null || route_id.isBlank())
        {
            throw new IllegalArgumentException("Route ID must not be blank");
        }

        List<Stop> stops = new ArrayList<>();

        // get stop IDs and names for selected route in stop index order
        String sql = "SELECT stops.id, stops.name, route_stops.stop_index FROM route_stops "
            + "JOIN stops ON stops.id = route_stops.stop_id "
            + "WHERE route_stops.route_id = ? ORDER BY route_stops.stop_index";

        try (PreparedStatement statement = connection.prepareStatement(sql))
        {
            // search route ID by first SQL argument
            statement.setString(1, route_id);

            try (ResultSet result_set = statement.executeQuery())
            {
                while (result_set.next())
                {
                    int stop_index = result_set.getInt("stop_index");

                    // index has to match the number of stops that we already read
                    // any gaps means route indexes are broken

                    if (stop_index != stops.size())
                    {
                        throw new IllegalStateException("Route " + route_id + " has a gap in stop indexes: expected " + stops.size() + " but found " + stop_index);
                    }

                    Stop stop = new Stop(
                        result_set.getString("id"),
                        result_set.getString("name")
                    );

                    // store found stop in list
                    stops.add(stop);
                }
            }
        }

        return stops;
    }

    // read route IDs and names with at least one stop ordered by id
    public static Map<String, String> find_route_names(Connection connection) throws SQLException
    {
        // map for route IDs and names that program gets from DB
        Map<String, String> routes = new LinkedHashMap<>();

        // SQL query for routes that have at least one stop
        String sql = "SELECT id, name FROM routes "
            + "WHERE EXISTS (SELECT 1 FROM route_stops WHERE route_stops.route_id = routes.id) "
            + "ORDER BY id";

        // prepare the query using the existing connection
        try (PreparedStatement statement = connection.prepareStatement(sql))
        {
            try (ResultSet result_set = statement.executeQuery())
            {
                // read id and name from each row
                while (result_set.next())
                {
                    // store route id and name in map
                    routes.put(
                        result_set.getString("id"),
                        result_set.getString("name")
                    );
                }
            }
        }

        // return found routes
        return routes;
    }
}
