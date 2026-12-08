package titans;

import arc.util.Log;
import mindustry.mod.Mod;
import titans.content.TitansUnitTypes;

public class TitansMod extends Mod {

    public TitansMod() {
        Log.info("The Titans Mod: инициализация главного класса.");
    }

    @Override
    public void loadContent() {
        TitansUnitTypes.load();
        Log.info("The Titans Mod: суперюниты успешно загружены.");
    }
}
