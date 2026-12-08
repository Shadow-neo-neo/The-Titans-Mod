package titans;

import arc.util.Log;
import mindustry.mod.Mod;
import titans.content.GuardianUnit;
import titans.content.LeviathanUnit;
import titans.content.TitansUnitTypes;

public class TitansMod extends Mod {

    public TitansMod() {
        Log.info("The Titans Mod: инициализация главного класса.");
    }

    @Override
    public void loadContent() {
        TitansUnitTypes.load(); // Загружает Монарха и Разлома
        GuardianUnit.load();
        LeviathanUnit.load();   // Загружает Левиафана, дронов и тестовую артиллерию
        Log.info("The Titans Mod: весь контент успешно загружен.");
    }
}
