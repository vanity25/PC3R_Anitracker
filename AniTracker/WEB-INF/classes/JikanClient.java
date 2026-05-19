import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Client HTTP pour l'API Jikan (MyAnimeList) v4.
 */
public class JikanClient {

    private static final String BASE = "https://api.jikan.moe/v4";

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public List<Anime> fetchSeasonal() throws IOException {
        JsonObject root = getJson(BASE + "/seasons/now");
        return parseAnimeArray(root.getAsJsonArray("data"));
    }

    public List<Anime> fetchTop(int page) throws IOException {
        JsonObject root = getJson(BASE + "/top/anime?page=" + page);
        return parseAnimeArray(root.getAsJsonArray("data"));
    }

    public Anime fetchById(int malId) throws IOException {
        JsonObject root = getJson(BASE + "/anime/" + malId + "/full");
        JsonElement data = root.get("data");
        if (data == null || data.isJsonNull()) return null;
        return parseAnime(data.getAsJsonObject());
    }

    public List<Anime> search(String query, int page) throws IOException {
        String q = URLEncoder.encode(query, StandardCharsets.UTF_8);
        JsonObject root = getJson(BASE + "/anime?q=" + q + "&page=" + page);
        return parseAnimeArray(root.getAsJsonArray("data"));
    }

    public Anime fetchRandom() throws IOException {
        JsonObject root = getJson(BASE + "/random/anime");
        JsonElement data = root.get("data");
        if (data == null || data.isJsonNull()) return null;
        return parseAnime(data.getAsJsonObject());
    }

    private JsonObject getJson(String url) throws IOException {
        // Petite pause pour ne pas dépasser le rate limit Jikan (3 req/s)
        try {
            Thread.sleep(400);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrompu", e);
        }

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Accept", "application/json")
                .GET()
                .build();
        try {
            HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
            int code = resp.statusCode();
            if (code == 404) {
                JsonObject empty = new JsonObject();
                empty.add("data", com.google.gson.JsonNull.INSTANCE);
                return empty;
            }
            if (code < 200 || code >= 300) {
                throw new IOException("Jikan a répondu HTTP " + code + " pour " + url);
            }
            return JsonParser.parseString(resp.body()).getAsJsonObject();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Appel Jikan interrompu", e);
        }
    }

    private List<Anime> parseAnimeArray(JsonArray arr) {
        List<Anime> list = new ArrayList<>();
        if (arr == null) return list;
        for (JsonElement el : arr) {
            list.add(parseAnime(el.getAsJsonObject()));
        }
        return list;
    }

    private Anime parseAnime(JsonObject o) {
        Anime a = new Anime();
        a.malId    = o.get("mal_id").getAsInt();
        a.title    = optString(o, "title");
        a.synopsis = optString(o, "synopsis");
        a.score    = optFloat(o, "score");
        a.episodes = optInt(o, "episodes");
        a.imageUrl = parseImageUrl(o);
        a.studio   = parseFirstStudio(o);
        a.season   = parseSeason(o);
        a.genres   = parseGenres(o);
        return a;
    }

    private String parseImageUrl(JsonObject o) {
        JsonElement images = o.get("images");
        if (images == null || !images.isJsonObject()) return null;
        JsonElement jpg = images.getAsJsonObject().get("jpg");
        if (jpg == null || !jpg.isJsonObject()) return null;
        return optString(jpg.getAsJsonObject(), "image_url");
    }

    private String parseFirstStudio(JsonObject o) {
        JsonElement studios = o.get("studios");
        if (studios == null || !studios.isJsonArray()) return null;
        JsonArray arr = studios.getAsJsonArray();
        if (arr.size() == 0) return null;
        return optString(arr.get(0).getAsJsonObject(), "name");
    }

    private String parseSeason(JsonObject o) {
        String season = optString(o, "season");
        Integer year = optInt(o, "year");
        if (season == null || year == null) return null;
        return season + "_" + year;
    }

    private List<String> parseGenres(JsonObject o) {
        List<String> result = new ArrayList<>();
        JsonElement genres = o.get("genres");
        if (genres == null || !genres.isJsonArray()) return result;
        for (JsonElement g : genres.getAsJsonArray()) {
            String name = optString(g.getAsJsonObject(), "name");
            if (name != null) result.add(name);
        }
        return result;
    }

    private String optString(JsonObject o, String key) {
        JsonElement el = o.get(key);
        return (el == null || el.isJsonNull()) ? null : el.getAsString();
    }

    private Integer optInt(JsonObject o, String key) {
        JsonElement el = o.get(key);
        return (el == null || el.isJsonNull()) ? null : el.getAsInt();
    }

    private Float optFloat(JsonObject o, String key) {
        JsonElement el = o.get(key);
        return (el == null || el.isJsonNull()) ? null : el.getAsFloat();
    }
}
