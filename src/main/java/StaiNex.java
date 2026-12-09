import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

public class StaiNex
{
    public static Optional<Route> load_route(String route_id) throws SQLException
    {
        try (Connection connection = Database.open_connection())
        {
            // load route from DB by ID
            return RouteRepository.find_route(connection, route_id);
        }
    }

    public static void list_routes()
    {
        try (Connection connection = Database.open_connection())
        {
            // get route IDs and names from DB
            Map<String, String> routes = RouteRepository.find_route_names(connection);

            // print every found route as: id (name)
            for (Map.Entry<String, String> route_entry : routes.entrySet())
            {
                System.out.println(route_entry.getKey() + " (" + route_entry.getValue() + ")");
            }
        }
        // if we cant read routes print sql error
        catch (SQLException exception)
        {
            System.err.println("Failed to list routes. SQLSTATE: " + exception.getSQLState());
            System.exit(1);
        }
        // if DB settings are missing print the reason
        catch (IllegalStateException exception)
        {
            System.err.println(exception.getMessage());
            System.exit(1);
        }
    }

    public static void main(String[] args)
    {
        // list mode: print available routes and exit without simulating a trip
        if (args.length == 1 && args[0].equals("--list"))
        {
            list_routes();
            return;
        }

        // validate launch arguments
        if (args.length < 1 || args.length > 4 || args[0].isBlank() || args[0].equals("--list") || (args.length >= 3 && !args[2].equals("1") && !args[2].equals("2")) || (args.length == 4 && args[3].isBlank()))
        {
            System.err.println("Usage:");
            System.err.println("  java -cp 'target/classes:target/dependency/*' StaiNex --list");
            System.err.println("  java -cp 'target/classes:target/dependency/*' StaiNex <route_id> [target_stop_id] [notify_before_stops: 1 or 2] [start_stop_id]");
            System.exit(1);
        }

        Optional<Route> loaded_route;

        try
        {
            loaded_route = load_route(args[0]);
        }
        catch (SQLException exception)
        {
            System.err.println("Failed to load route. SQLSTATE: " + exception.getSQLState());
            System.exit(1);
            return;
        }
        catch (IllegalStateException exception)
        {
            System.err.println(exception.getMessage());
            System.exit(1);
            return;
        }

        // if route wasnt found show available routes
        if (loaded_route.isEmpty())
        {
            System.err.println("Route not found in DB: " + args[0]);

            // open new connection to read all routes
            try (Connection connection = Database.open_connection())
            {
                // get route IDs and names from DB
                Map<String, String> routes = RouteRepository.find_route_names(connection);

                // show every saved route
                for (Map.Entry<String, String> route_entry : routes.entrySet())
                {
                    System.err.println("Available route: " + route_entry.getKey() + " (" + route_entry.getValue() + ")");
                }
            }
            // if we cant read routes print sql error
            catch (SQLException exception)
            {
                System.err.println("Failed to list routes. SQLSTATE: " + exception.getSQLState());
            }

            // exit with error code
            System.exit(1);
        }

        // use loaded route
        Route route = loaded_route.get();

        // stops from loaded route
        List<Stop> route_stops = route.stops();

        // choose the last stop as the destination, if no other was given to args
        String target_stop_id = route_stops.get(route_stops.size() - 1).id();

        if (args.length >= 2)
        {
            target_stop_id = args[1];
        }

        // find index of target stop in route
        OptionalInt target_position = route.find_stop_index(target_stop_id);

        // if route doesnt have target stop
        if (target_position.isEmpty())
        {
            System.err.println("Target stop not found in the route: " + target_stop_id);
            System.exit(1);
        }

        // get index of target stop
        int target_index = target_position.getAsInt();

        int notify_before_stops = 2;

        // read how many stops before the destination to start notifying
        if (args.length >= 3)
        {
            notify_before_stops = Integer.parseInt(args[2]);
        }

        int start_index = 0;

        // try to find starting stop
        if (args.length == 4)
        {
            OptionalInt start_position = route.find_stop_index(args[3]);

            if (start_position.isEmpty())
            {
                System.err.println("Starting stop not found in the route: " + args[3]);
                System.exit(1);
            }

            // if argument is in the route get its index
            start_index = start_position.getAsInt();
        }

        // dont allow destination behind starting stop
        if (start_index > target_index)
        {
            System.err.println("Target stop is behind the starting stop.");
            System.exit(1);
        }

        // simulate moving from the selected starting stop to the destination
        for (int current_index = start_index; current_index <= target_index; current_index++)
        {
            // display the current stop name
            System.out.println("Current station: " + route_stops.get(current_index).name());
            int remaining_stops = StopCounter.count_remaining_stops(route_stops, current_index, target_index);

            // report arrival or warn within the configured notification range
            if (current_index == target_index)
            {
                System.out.println("You arrived to target station");
            }
            else if (remaining_stops <= notify_before_stops && TripNotifier.should_notify(route_stops, current_index, target_index))
            {
                System.out.println("Stops remaining: " + remaining_stops + ". Get ready to exit.");
            }
        }
    }
}
