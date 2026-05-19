import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Anime {

    public int malId;
    public String title;
    //detaile
    public String synopsis;
    public Float score;
    public Integer episodes;
    
    public String imageUrl;
    public String studio;
    public String season;
    public List<String> genres = new ArrayList<>();
    public LocalDateTime cachedAt;

    public Anime() {}
}
