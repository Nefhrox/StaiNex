import java.io.IOException;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class GtfsImporter
{
    // build one route from GTFS feed using its first trip
    public static Route load_route(Path feed_dir, String route_id) throws IOException
    {
        // reject null or blank route ID
        if (route_id == null || route_id.isBlank())
        {
            throw new IllegalArgumentException("Route ID must not be blank");
        }

        String route_name = null;
        boolean route_found = false;

        // find route row and name in routes.txt
        for (Map<String, String> row : GtfsCsv.read_rows(feed_dir.resolve("routes.txt")))
        {
            if (route_id.equals(row.get("route_id")))
            {
                route_name = row.get("route_long_name");

                // fall back to short name when long name is missing
                if (route_name == null || route_name.isBlank())
                {
                    route_name = row.get("route_short_name");
                }

                route_found = true;
                break;
            }
        }

        // route ID must exist in routes.txt
        if (!route_found)
        {
            throw new IllegalStateException("Route not found in routes.txt: " + route_id);
        }

        // route must have at least one name
        if (route_name == null || route_name.isBlank())
        {
            throw new IllegalStateException("Route " + route_id + " has no name in routes.txt");
        }

        String trip_id = null;

        // find first trip of the route in trips.txt
        for (Map<String, String> row : GtfsCsv.read_rows(feed_dir.resolve("trips.txt")))
        {
            if (route_id.equals(row.get("route_id")))
            {
                trip_id = row.get("trip_id");
                break;
            }
        }

        // route must have at least one trip
        if (trip_id == null || trip_id.isBlank())
        {
            throw new IllegalStateException("Route " + route_id + " has no trip in trips.txt");
        }

        Map<String, String> stop_names = new HashMap<>();

        // load stop names by stop ID from stops.txt
        for (Map<String, String> row : GtfsCsv.read_rows(feed_dir.resolve("stops.txt")))
        {
            String stop_id = row.get("stop_id");
            String stop_name = row.get("stop_name");

            // every stop row needs ID and name
            if (stop_id == null || stop_id.isBlank() || stop_name == null || stop_name.isBlank())
            {
                throw new IllegalStateException("Stop row has no ID or name: " + row);
            }

            stop_names.put(stop_id, stop_name);
        }

        // collect trip stops ordered by stop_sequence
        Map<Integer, String> stops_by_sequence = new TreeMap<>();

        for (Map<String, String> row : GtfsCsv.read_rows(feed_dir.resolve("stop_times.txt")))
        {
            // skip stops from other trips
            if (!trip_id.equals(row.get("trip_id")))
            {
                continue;
            }

            String sequence_text = row.get("stop_sequence");
            int stop_sequence;

            // stop_sequence must be a valid integer
            try
            {
                stop_sequence = Integer.parseInt(sequence_text);
            }
            catch (NumberFormatException exception)
            {
                throw new IllegalStateException("Invalid stop_sequence for trip " + trip_id + ": " + sequence_text);
            }

            // GTFS stop_sequence starts from 1
            if (stop_sequence < 1)
            {
                throw new IllegalStateException("stop_sequence must be at least 1: " + stop_sequence);
            }

            String stop_id = row.get("stop_id");

            // stop must exist in stops.txt
            if (stop_id == null || !stop_names.containsKey(stop_id))
            {
                throw new IllegalStateException("Stop not found in stops.txt: " + stop_id);
            }

            // duplicate stop_sequence means broken trip
            if (stops_by_sequence.put(stop_sequence, stop_id) != null)
            {
                throw new IllegalStateException("Duplicate stop_sequence for trip " + trip_id + ": " + stop_sequence);
            }
        }

        // trip must contain at least one stop
        if (stops_by_sequence.isEmpty())
        {
            throw new IllegalStateException("Trip " + trip_id + " has no stops in stop_times.txt");
        }

        List<Stop> stops = new ArrayList<>();
        int expected_sequence = 1;

        // validate continuity and convert 1-based sequence to 0-based stop list
        for (Map.Entry<Integer, String> entry : stops_by_sequence.entrySet())
        {
            // gap in sequence means route data is broken
            if (entry.getKey() != expected_sequence)
            {
                throw new IllegalStateException("Trip " + trip_id + " has a gap in stop_sequence: expected " + expected_sequence + " but found " + entry.getKey());
            }

            String stop_id = entry.getValue();
            stops.add(new Stop(stop_id, stop_names.get(stop_id)));
            expected_sequence++;
        }

        return new Route(route_id, route_name, stops);
    }

    // load route from GTFS feed and save it to DB
    public static Route import_route(Path feed_dir, String route_id) throws IOException, SQLException
    {
        // build full route from feed files before touching the DB
        Route route = load_route(feed_dir, route_id);

        // connection is opened only when there is something to save
        try (Connection connection = Database.open_connection())
        {
            // save_route keeps transaction, commit and rollback inside
            RouteRepository.save_route(connection, route);
        }

        // return saved route to the caller
        return route;
    }
}
