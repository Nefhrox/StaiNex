import java.io.IOException;
import java.util.Map;

public class TranzyRoutesCheck
{
    public static void main(String[] args)
    {
        int agency_id = 4;

        try
        {
            Map<Integer, String> routes = TranzyClient.load_routes(agency_id);

            // agency 4 must return at least one route
            if (routes.isEmpty())
            {
                throw new IllegalStateException("No routes found for agency " + agency_id);
            }

            System.out.println("Tranzy routes check passed: " + routes.size() + " routes loaded for agency " + agency_id);

            // show a few routes to inspect IDs and names
            routes.entrySet().stream()
                .limit(5)
                .forEach(entry -> System.out.println(entry.getKey() + " -> " + entry.getValue()));
        }
        catch (IOException exception)
        {
            System.err.println("Tranzy routes check failed: " + exception.getMessage());
            System.exit(1);
        }
        catch (InterruptedException exception)
        {
            Thread.currentThread().interrupt();
            System.err.println("Tranzy routes check interrupted");
            System.exit(1);
        }
        catch (IllegalStateException exception)
        {
            System.err.println(exception.getMessage());
            System.exit(1);
        }
    }
}
