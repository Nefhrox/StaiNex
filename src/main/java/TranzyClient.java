import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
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