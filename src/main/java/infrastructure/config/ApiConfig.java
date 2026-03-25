package infrastructure.config;

import org.aeonbits.owner.Config;
import org.aeonbits.owner.Config.LoadPolicy;
import org.aeonbits.owner.Config.LoadType;
import org.aeonbits.owner.Config.Sources;

@LoadPolicy(LoadType.MERGE)
@Sources({
        "file:src/test/resources/api.properties",
        "system:properties",
        "system:env"
})
public interface ApiConfig extends Config {

    @Key("base-url")
    String baseUrl();

    @Key("timeout")
    Integer timeout();

    @Key("content-type")
    @DefaultValue("application/json")
    String contentType();
}
