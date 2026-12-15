import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class GtfsCsv
{
    // read GTFS file rows with column names taken from the header
    public static List<Map<String, String>> read_rows(Path path) throws IOException
    {
        List<Map<String, String>> rows = new ArrayList<>();

        // open file as UTF-8 text and close it automatically
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8))
        {
            String header_line = reader.readLine();

            // file without header has no data rows
            if (header_line == null || header_line.isBlank())
            {
                return rows;
            }

            // header names become keys of every row
            String[] columns = header_line.split(",", -1);

            // remove UTF-8 BOM from the first column name
            if (columns.length > 0)
            {
                columns[0] = columns[0].replace("\uFEFF", "");
            }

            String line;

            while ((line = reader.readLine()) != null)
            {
                // skip empty lines between data rows
                if (line.isBlank())
                {
                    continue;
                }

                // -1 keeps trailing empty values
                String[] values = line.split(",", -1);

                // row must have the same number of values as the header
                if (values.length != columns.length)
                {
                    throw new IllegalStateException("GTFS row has " + values.length + " values but header has " + columns.length + ": " + line);
                }

                // LinkedHashMap keeps column order from the header
                Map<String, String> row = new LinkedHashMap<>();

                for (int column_index = 0; column_index < columns.length; column_index++)
                {
                    row.put(columns[column_index], values[column_index]);
                }

                rows.add(row);
            }
        }

        // return rows in file order
        return rows;
    }
}
