package titans;

import arc.graphics.*;
import mindustry.content.*;
import mindustry.entities.bullet.*;
import mindustry.gen.*;
import mindustry.mod.*;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.blocks.defense.turrets.*;
import mindustry.world.meta.*;

import static mindustry.type.ItemStack.*;

public class TitansMod extends Mod {
    public static UnitType basicTitan;
    public static Block titanTurret;

    @Override
    public void loadContent() {
        // 1. Создаем нового юнита (Титана)
        basicTitan = new UnitType("basic-titan") {{
            // Используем стандартный спрайт и ИИ как у шагающего юнита Reign
            constructor = MechUnit::create;
            speed = 0.45f;
            hitSize = 26f;
            health = 18000f;
            armor = 15f;
            
            // Копируем текстуру у ванильного юнита, чтобы не рисовать PNG прямо сейчас
            region = UnitTypes.reign.region;
            legRegion = UnitTypes.reign.legRegion;
            baseRegion = UnitTypes.reign.baseRegion;

            // Добавляем оружие титану
            weapons.add(new Weapon("titan-cannon") {{
                reload = 40f;
                x = 14f;
                y = 2f;
                shoot.shots = 3;
                shoot.shotDelay = 5f;
                bullet = new BasicBulletType(7f, 85f) {{
                    width = 14f;
                    height = 20f;
                    lifetime = 45f;
                    frontColor = Color.orange;
                    backColor = Color.red;
                }};
            }});
        }};

        // 2. Создаем новую турель
        titanTurret = new ItemTurret("titan-turret") {{
            requirements(Category.turret, with(Items.copper, 250, Items.graphite, 150, Items.silicon, 100));
            size = 3;
            health = 2400;
            range = 260f;
            reload = 25f;
            recoil = 3f;
            shake = 2f;

            // Берем текстуру у ванильной турели Spectre
            region = Blocks.spectre.region;

            // Настраиваем боеприпасы (чем стреляет турель)
            ammo(
                Items.graphite, new BasicBulletType(6f, 60f) {{
                    width = 11f;
                    height = 16f;
                    lifetime = 45f;
                    ammoMultiplier = 2;
                }},
                Items.thorium, new BasicBulletType(8f, 110f) {{
                    width = 13f;
                    height = 19f;
                    lifetime = 35f;
                    pierce = true;
                    pierceCap = 3;
                    frontColor = Color.pink;
                }}
            );
        }};
    }
}
