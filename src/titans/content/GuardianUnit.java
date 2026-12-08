package titans.content;

import arc.Core;
import arc.math.Angles;
import arc.math.Mathf;
import arc.struct.Seq;
import arc.util.Time;
import mindustry.content.Fx;
import mindustry.entities.Units;
import mindustry.entities.bullet.MissileBulletType;
import mindustry.entities.units.AIController;
import mindustry.gen.Teamc;
import mindustry.gen.Unit;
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
            controller = u -> new GuardianAI();

            playerControllable = false;
            logicControllable = false;
            isEnemy = false;

            flying = true;
            health = 1200f;
            armor = 6f;
            speed = 3.5f;
            accel = 0.15f;
            drag = 0.08f;
            hitSize = 14f;
            rotateSpeed = 8f;
            engineOffset = 10f;
            engineSize = 3f;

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

    public static class GuardianAI extends AIController {
        public Unit leader;
        private float lastHealth = -1f;
        private Teamc aggressor = null;

        @Override
        public void updateUnit() {
            // 1. Поиск или восстановление привязки к Левиафану (35 блоков = 280f)
            if (leader == null || !leader.isValid()) {
                leader = Units.closest(unit.team, unit.x, unit.y, 35f * 8f, u -> u.type == LeviathanUnit.leviathan);
                if (leader == null) {
                    unit.kill();
                    return;
                }
            }

            // 2. Уничтожение при выходе Левиафана на сушу
            if (leader.floorOn() != null && !leader.floorOn().isLiquid) {
                unit.kill();
                return;
            }

            // 3. Проверка получения урона Стражем -> захват агрессора
            if (lastHealth < 0f) lastHealth = unit.health;
            if (unit.health < lastHealth - 0.1f) {
                Teamc attacker = Units.closestTarget(unit.team, unit.x, unit.y, 35f * 8f,
                    u -> leader.within(u, 35f * 8f),
                    t -> leader.within(t, 35f * 8f)
                );
                if (attacker != null) {
                    aggressor = attacker;
                }
            }
            lastHealth = unit.health;

            // 4. Проверка актуальности цели
            if (aggressor != null) {
                if (!aggressor.isAdded() || !leader.within(aggressor, 35f * 8f)) {
                    aggressor = null;
                }
            }

            // 5. Атака ИЛИ жесткая стабилизация на орбите многоугольника
            if (aggressor != null) {
                moveTo(aggressor, unit.type.range * 0.7f);
                unit.lookAt(aggressor);
                unit.controlWeapons(unit.within(aggressor, unit.type.range * 1.1f));
            } else {
                Seq<Unit> squad = new Seq<>();
                Units.nearby(unit.team, leader.x, leader.y, 36f * 8f, u -> {
                    if (u.type == GuardianUnit.guardian && u.controller() instanceof GuardianAI gai && gai.leader == leader) {
                        squad.add(u);
                    }
                });
                squad.sort(u -> u.id);

                int index = Math.max(0, squad.indexOf(unit));
                int count = Math.max(1, squad.size);

                // Единый глобальный угол для всего звена (по часовой стрелке)
                float baseAngle = (-Time.time * 0.8f) % 360f;
                float targetAngle = baseAngle + (360f / count) * index;
                float orbitRadius = 10f * 8f;

                float targetX = leader.x + Angles.trnsx(targetAngle, orbitRadius);
                float targetY = leader.y + Angles.trnsy(targetAngle, orbitRadius);

                float dist = unit.dst(targetX, targetY);

                // Если дрон возвращается из боя (далеко от точки) — летит на полной скорости
                // Если уже в строю (ближе 12 пикселей) — плавно встает в точку без инерционной болтанки
                unit.vel.setZero();
                if (dist > 4f) {
                    float step = Math.min(dist, unit.speed() * Time.delta);
                    float moveAngle = unit.angleTo(targetX, targetY);
                    unit.x += Angles.trnsx(moveAngle, step);
                    unit.y += Angles.trnsy(moveAngle, step);
                    unit.rotation = Mathf.slerpDelta(unit.rotation, moveAngle, 0.2f);
                } else {
                    unit.x = Mathf.lerpDelta(unit.x, targetX, 0.35f);
                    unit.y = Mathf.lerpDelta(unit.y, targetY, 0.35f);
                    // Смотрим строго по касательной орбиты (по часовой стрелке)
                    unit.rotation = Mathf.slerpDelta(unit.rotation, targetAngle - 90f, 0.25f);
                }
                unit.controlWeapons(false);
            }
        }
    }
}
