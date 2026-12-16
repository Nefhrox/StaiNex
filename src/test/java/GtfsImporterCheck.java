import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public class GtfsImporterCheck
{
    public static void main(String[] args)
    {
        Path feed_dir = Path.of("gtfs/minimal");

        // expected route built by hand from the minimal feed files
        Route expected_route = new Route(
            "demo-outbound",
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
            Route loaded_route = GtfsImporter.load_route(feed_dir, "demo-outbound");

            // loaded route must equal the expected one
            if (!loaded_route.equals(expected_route))
            {
                throw new IllegalStateException("Loaded route does not match expected route: " + loaded_route);
            }

            boolean missing_rejected = false;

            // unknown route must be rejected
            try
            {
                GtfsImporter.load_route(feed_dir, "no-such-route");
            }
            catch (IllegalStateException exception)
            {
                missing_rejected = true;
            }

            if (!missing_rejected)
            {
                throw new IllegalStateException("Unknown route must be rejected");
            }
        }
        catch (IOException exception)
        {
            System.err.println("GTFS importer check failed: " + exception.getMessage());
            System.exit(1);
        }
        catch (IllegalStateException exception)
        {
            System.err.println(exception.getMessage());
            System.exit(1);
        }

        System.out.println("GTFS importer check passed: route built from minimal feed and unknown route rejected.");
    }
}
