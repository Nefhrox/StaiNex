import java.io.IOException;
import java.util.Map;

public class TranzyStopsCheck
{
    public static void main(String[] args)
    {
        int agency_id = 4;

        try
        {
            Map<Integer, TranzyStop> stops = TranzyClient.load_stops(agency_id);

            // agency 4 must return at least one stop
            if (stops.isEmpty())
            {
                throw new IllegalStateException("No stops found for agency " + agency_id);
            }

            System.out.println("Tranzy stops check passed: " + stops.size() + " stops loaded for agency " + agency_id);

            // show a few stops to inspect names and coordinates
            stops.values().stream()
                .limit(5)
                .forEach(stop -> System.out.println(
                    stop.id() + " -> " + stop.name() + " (" + stop.latitude() + ", " + stop.longitude() + ")"
                ));
        }
        catch (IOException exception)
        {
            System.err.println("Tranzy stops check failed: " + exception.getMessage());
            System.exit(1);
        }
        catch (InterruptedException exception)
        {
            Thread.currentThread().interrupt();
            System.err.println("Tranzy stops check interrupted");
            System.exit(1);
        }
        catch (IllegalStateException exception)
        {
            System.err.println(exception.getMessage());
            System.exit(1);
        }
    }
}
