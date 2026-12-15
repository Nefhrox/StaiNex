import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class GtfsCsvCheck
{
    public static void main(String[] args)
    {
        try
        {
            // read stops from the minimal GTFS feed
            List<Map<String, String>> stop_rows = GtfsCsv.read_rows(Path.of("gtfs/minimal/stops.txt"));

            // feed contains five stops
            if (stop_rows.size() != 5)
            {
                throw new IllegalStateException("Expected 5 stop rows but got " + stop_rows.size());
            }

            // first row must map header names to stop values
            Map<String, String> first_row = stop_rows.get(0);

            if (!"stop-1".equals(first_row.get("stop_id")) || !"station".equals(first_row.get("stop_name")))
            {
                throw new IllegalStateException("First stop row was not mapped correctly: " + first_row);
            }

            // keys must keep the header column order
            List<String> column_names = new ArrayList<>(first_row.keySet());

            if (!column_names.equals(List.of("stop_id", "stop_name", "stop_lat", "stop_lon")))
            {
                throw new IllegalStateException("Stop columns are not in header order: " + column_names);
            }

            // empty file must produce no rows
            Path empty_file = Files.createTempFile("gtfs-csv-empty", ".txt");

            try
            {
                if (!GtfsCsv.read_rows(empty_file).isEmpty())
                {
                    throw new IllegalStateException("Empty file must produce no rows");
                }
            }
            finally
            {
                Files.deleteIfExists(empty_file);
            }
        }
        catch (IOException exception)
        {
            System.err.println("GTFS CSV check failed: " + exception.getMessage());
            System.exit(1);
        }
        catch (IllegalStateException exception)
        {
            System.err.println(exception.getMessage());
            System.exit(1);
        }

        System.out.println("GTFS CSV check passed: header mapped to stop rows in file order.");
    }
}
