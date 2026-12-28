import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public class TranzyClient
{
    // Tranzy API
    private static final String API_BASE = "https://api.tranzy.ai/v1/opendata";

    // Tranzy API limits: 5 requests per second and 5000 requests per day
    private static final long MIN_REQUEST_INTERVAL_NS = 200_000_000L;
    private static final int MAX_REQUESTS_PER_DAY = 5000;

    // usage state lives in memory for the current process only
    private static LocalDate current_day = null;
    private static int requests_today = 0;
    private static long last_request_ns = 0;

    // wait for a free slot so API rate limits are not exceeded
    private static synchronized void wait_for_request_slot() throws InterruptedException
    {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);

        // reset the daily counter when the UTC date changes
        if (!today.equals(current_day))
        {
            current_day = today;
            requests_today = 0;
        }

        // do not send a request after the daily quota is used up
        if (requests_today >= MAX_REQUESTS_PER_DAY)
        {
            throw new IllegalStateException("Tranzy API daily request limit reached: " + MAX_REQUESTS_PER_DAY);
        }

        // keep at least 200 ms between requests (5 per second maximum)
        if (last_request_ns != 0)
        {
            long wait_ns = last_request_ns + MIN_REQUEST_INTERVAL_NS - System.nanoTime();

            if (wait_ns > 0)
            {
                long wait_ms = (wait_ns + 999_999L) / 1_000_000L;
                Thread.sleep(wait_ms);
            }
        }

        last_request_ns = System.nanoTime();
        requests_today++;
    }

    // load agency IDs and names from Tranzy API
    public static Map<Integer, String> load_agencies() throws IOException, InterruptedException
    {
        // read API key from environment never from source code
        String api_key = System.getenv("TRANZY_API_KEY");

        // reject missing key before sending request
        if (api_key == null || api_key.isBlank())
        {
            throw new IllegalStateException("TRANZY_API_KEY environment variable is not set");
        }

        // create HTTP client for one GET request
        HttpClient client = HttpClient.newHttpClient();

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(API_BASE + "/agency"))
            .header("X-API-KEY", api_key)
            .header("Accept", "application/json")
            .GET()
            .build();

        // respect API limits before sending the request
        wait_for_request_slot();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        // any non 200 answer means request failed
        if (response.statusCode() != 200)
        {
            throw new IllegalStateException("Tranzy API request failed with HTTP status " + response.statusCode());
        }

        // parse JSON array returned by the API
        JsonArray agencies = JsonParser.parseString(response.body()).getAsJsonArray();

        // keep agency order from the API response
        Map<Integer, String> agency_names = new LinkedHashMap<>();

        for (JsonElement element : agencies)
        {
            JsonObject agency = element.getAsJsonObject();
            agency_names.put(
                agency.get("agency_id").getAsInt(),
                agency.get("agency_name").getAsString()
            );
        }

        return agency_names;
    }
}