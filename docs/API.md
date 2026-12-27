# Developer API

Third-party plugins can interact with XShards using `com.xshards.api.XShardsAPI`.

## Adding XShards as a Dependency

Add `depend: [XShards]` or `softdepend: [XShards]` to your `plugin.yml`.

## Usage Example

```java
import com.xshards.api.XShardsAPI;
import org.bukkit.entity.Player;

public class ExampleHook {
    public boolean chargeShards(Player player, int cost) {
        if (!XShardsAPI.isAvailable()) {
            return false;
        }
        if (!XShardsAPI.hasShards(player.getUniqueId(), cost)) {
            return false;
        }
        return XShardsAPI.removeShards(player, cost);
    }

    public void rewardShards(Player player, int amount) {
        if (XShardsAPI.isAvailable()) {
            XShardsAPI.addShards(player, amount);
        }
    }
}
```
