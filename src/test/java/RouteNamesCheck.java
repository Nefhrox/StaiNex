import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class RouteNamesCheck
{
    public static void main(String[] args)
    {
        // test data
        Stop shared_stop = new Stop("names-check-stop", "Names check stop");

        Route later_route = new Route(
            "names-check-z",
            "Names check Z route",
            List.of(shared_stop)
        );

        Route earlier_route = new Route(
            "names-check-a",
            "Names check A route",
            List.of(shared_stop)
        );

        Route empty_route = new Route(
            "names-check-empty",
            "Names check empty route",
            List.of(shared_stop)
        );

        try (Connection connection = Database.open_connection())
        {
            // disable auto commit for rollback
            connection.setAutoCommit(false);

            try
            {
                // insert routes in reverse order and link stops
                StopRepository.add_stop(connection, shared_stop);
                RouteRepository.add_route_info(connection, later_route);
                RouteRepository.add_route_info(connection, earlier_route);
                RouteRepository.add_route_info(connection, empty_route);
                RouteRepository.add_route_stop(connection, later_route.id(), 0, shared_stop.id());
                RouteRepository.add_route_stop(connection, earlier_route.id(), 0, shared_stop.id());

                // load route ids and names from DB
                Map<String, String> routes = RouteRepository.find_route_names(connection);

                // check if route names were loaded correctly
                if (!"Names check A route".equals(routes.get("names-check-a"))
                    || !"Names check Z route".equals(routes.get("names-check-z")))
                {
                    throw new IllegalStateException("Route names were not loaded correctly");
                }

                // check if route without stops is skipped
                if (routes.containsKey("names-check-empty"))
                {
                    throw new IllegalStateException("Route without stops must not be listed");
                }

                // copy route ids to list to use indexOf
                List<String> route_ids = new ArrayList<>(routes.keySet());

                // check if route ids are in id order
                if (route_ids.indexOf("names-check-a") > route_ids.indexOf("names-check-z"))
                {
                    throw new IllegalStateException("Routes are not ordered by id");
                }
            }

            finally
            {
                // roll back test data
                connection.rollback();
            }
        }
        catch (SQLException exception)
        {
            System.err.println("Route names check failed. SQLSTATE: " + exception.getSQLState());
            System.exit(1);
        }
        catch (IllegalStateException exception)
        {
            System.err.println(exception.getMessage());
            System.exit(1);
        }

        // no errors means check passed
        System.out.println("Route names check passed: routes with stops are loaded in id order.");
    }
}
