package titans.content;

import arc.Core;
import mindustry.content.Fx;
import mindustry.entities.bullet.MissileBulletType;
import mindustry.gen.UnitEntity;
import mindustry.type.UnitType;
import mindustry.type.Weapon;

public class GuardianUnit {
    public static UnitType guardian;

    public static void load() {
        guardian = new UnitType("leviathan-guardian") {{
            localizedName = "Страж Левиафана";
            description = "Автономный дрон-перехватчик. Патрулирует периметр вокруг Левиафана и атакует любого, кто откроет огонь.";

            constructor = UnitEntity::create;
            aiController = GuardianAI::new;
            defaultController = GuardianAI::new;

            // Запрещаем игроку напрямую отдавать приказы Стражам и вселяться в них
            playerControllable = false;
            logicControllable = false;
            isEnemy = false; // Не учитывается как отдельный босс волны

            flying = true;
            health = 1200f;
            armor = 6f;
            speed = 2.6f;
            accel = 0.08f;
            drag = 0.04f;
            hitSize = 14f;
            rotateSpeed = 5f;
            engineOffset = 10f;
            engineSize = 3f;

            // Вооружение на базе Зенита (без звуков)
            weapons.add(new Weapon("guardian-weapon") {{
                x = 6f;
                y = 2f;
                reload = 28f;
                rotate = true;
                ejectEffect = Fx.casing1;
                bullet = new MissileBulletType(4.2f, 45f) {{
                    width = 8f;
                    height = 8f;
                    shrinkY = 0f;
                    drag = -0.01f;
                    homingRange = 60f;
                    splashDamageRadius = 25f;
                    splashDamage = 35f;
                    lifetime = 55f;
                    hitEffect = Fx.blastExplosion;
                    despawnEffect = Fx.blastExplosion;
                }};
            }

            @Override
            public void load() {
                super.load();
                region = Core.atlas.find("zenith-weapon");
            }});
        }

        @Override
        public void load() {
            super.load();
            region = Core.atlas.find("zenith");
            fullIcon = Core.atlas.find("zenith-full");
            uiIcon = Core.atlas.find("zenith-full");
        }};
    }
}
