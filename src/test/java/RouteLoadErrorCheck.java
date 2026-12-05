import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class RouteLoadErrorCheck
{
    public static void main(String[] args)
    {
        // test data

        Stop first_stop = new Stop("load-error-stop-1", "Load error first stop");
        Stop second_stop = new Stop("load-error-stop-2", "Load error second stop");

        Route empty_route = new Route(
            "load-error-empty-route",
            "Load error empty route",
            List.of(first_stop)
        );

        Route gap_route = new Route(
            "load-error-gap-route",
            "Load error gap route",
            List.of(first_stop, second_stop)
        );

        try (Connection connection = Database.open_connection())
        {
            connection.setAutoCommit(false);

            try
            {
                RouteRepository.add_route_info(connection, empty_route);

                boolean empty_route_rejected = false;

                try
                {
                    // expect error because route doesnt have any stops 
                    RouteRepository.find_route(connection, empty_route.id());
                }
                catch (IllegalStateException exception)
                {
                    empty_route_rejected = true;
                }

                // no exception means a route without stops was accepted
                // reject it because such a route cannot be simulated
                if (!empty_route_rejected)
                {
                    throw new IllegalStateException("Route without stops must be rejected");
                }

                StopRepository.add_stop(connection, first_stop);
                StopRepository.add_stop(connection, second_stop);
                RouteRepository.add_route_info(connection, gap_route);
                RouteRepository.add_route_stop(connection, gap_route.id(), 0, first_stop.id());
                RouteRepository.add_route_stop(connection, gap_route.id(), 2, second_stop.id());

                boolean gap_rejected = false;

                try
                {
                    // expect an error because index 2 follows index 0, so index 1 is missing
                    RouteRepository.find_route(connection, gap_route.id());
                }
                catch (IllegalStateException exception)
                {
                    gap_rejected = true;
                }

                if (!gap_rejected)
                {
                    throw new IllegalStateException("Route with stop index gap must be rejected");
                }
            }

            // dont save test data
            finally
            {
                connection.rollback();
            }
        }
        // if there are any unexpected errors catch them 
        catch (SQLException exception)
        {
            System.err.println("Route load error check failed. SQLSTATE: " + exception.getSQLState());
            System.exit(1);
        }
        catch (IllegalStateException exception)
        {
            System.err.println(exception.getMessage());
            System.exit(1);
        }

        // no errors means test passed
        System.out.println("Route load error check passed: route without stops and stop index gap were rejected.");
    }
}
