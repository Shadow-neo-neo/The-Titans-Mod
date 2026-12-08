package titans.content;

import arc.Core;
import arc.graphics.Color;
import arc.math.Angles;
import arc.struct.ObjectFloatMap;
import arc.util.Time;
import mindustry.Vars;
import mindustry.content.Blocks;
import mindustry.content.Fx;
import mindustry.entities.bullet.BasicBulletType;
import mindustry.entities.bullet.BulletType;
import mindustry.game.Team;
import mindustry.gen.Call;
import mindustry.gen.MechUnit;
import mindustry.gen.Unit;
import mindustry.type.UnitType;
import mindustry.type.Weapon;
import mindustry.type.unit.MissileUnitType;
import mindustry.world.Tile;
import mindustry.world.blocks.environment.StaticWall;

public class TitansUnitTypes {
    public static UnitType monarch;

    public static void load() {
        UnitType monarchMissile = new MissileUnitType("monarch-missile") {{
            speed = 4.6f;
            maxRange = 6f;
            lifetime = 60f * 2.5f;
            outlineColor = Color.valueOf("2d2f39");
            engineColor = trailColor = Color.valueOf("feb380");
            engineSize = 3.1f;
            engineLayer = 110f;
            health = 450f;
            hitSize = 6f;

            weapons.add(new Weapon() {{
                shootCone = 360f;
                mirror = false;
                reload = 1f;
                shootOnDeath = true;
                bullet = new BasicBulletType(0f, 1f) {{
                    splashDamage = 350f;
                    splashDamageRadius = 48f;
                    hitEffect = Fx.massiveExplosion;
                    despawnEffect = Fx.massiveExplosion;
                }};
            }});
        }

        @Override
        public void load() {
            super.load();
            region = Core.atlas.find("disrupt-missile");
        }};

        monarch = new UnitType("monarch") {{
            constructor = MechUnit::create;

            health = 45000f;
            armor = 22f;
            speed = 0.35f;
            hitSize = 34f;
            rotateSpeed = 1.4f;

            stepShake = 1.5f;
            mechFrontSway = 1.9f;
            mechSideSway = 0.6f;

            weapons.add(new Weapon("monarch-weapon") {{
                x = 21f;
                y = 1f;
                reload = 90f;
                recoil = 5f;
                shake = 3f;
                ejectEffect = Fx.casing4;

                bullet = new BulletType(0f, 0f) {{
                    shootEffect = Fx.shootBig;
                    smokeEffect = Fx.shootSmokeMissile;
                    spawnUnit = monarchMissile;
                }};
            }

            @Override
            public void load() {
                super.load();
                region = Core.atlas.find("reign-weapon");
            }});
        }

        // Храним персональный таймер разрушения стен для каждого Монарха
        private final ObjectFloatMap<Unit> breakTimers = new ObjectFloatMap<>();

        @Override
        public void load() {
            super.load();
            region = Core.atlas.find("reign");
            legRegion = Core.atlas.find("reign-leg");
            baseRegion = Core.atlas.find("reign-base");
            jointRegion = Core.atlas.find("reign-joint");
            footRegion = Core.atlas.find("reign-foot");
        }

        @Override
        public void update(Unit unit) {
            super.update(unit);

            // Убираем мертвых юнитов из памяти, чтобы не забивать ОЗУ
            if (!unit.isValid()) {
                breakTimers.remove(unit, 0f);
                return;
            }

            // Дистанция вплотную перед носом юнита
            float frontDist = unit.hitSize / 2f + 3f;
            float frontX = unit.x + Angles.trnsx(unit.rotation, frontDist);
            float frontY = unit.y + Angles.trnsy(unit.rotation, frontDist);

            // Перпендикулярный вектор (влево-вправо от носа) для ширины в 3 блока (-1, 0, +1)
            float sideX = Angles.trnsx(unit.rotation + 90f, Vars.tilesize);
            float sideY = Angles.trnsy(unit.rotation + 90f, Vars.tilesize);

            boolean touchingWall = false;
            for (int i = -1; i <= 1; i++) {
                Tile tile = Vars.world.tileWorld(frontX + sideX * i, frontY + sideY * i);
                if (tile != null && tile.block() instanceof StaticWall) {
                    touchingWall = true;
                    break;
                }
            }

            if (touchingWall) {
                // Копим таймер, пока упираемся в стену (120 тиков = 2 секунды)
                float timer = breakTimers.get(unit, 0f) + Time.delta;
                if (timer >= 120f) {
                    int brokenCount = 0;
                    for (int i = -1; i <= 1; i++) {
                        if (brokenCount >= 3) break;
                        Tile tile = Vars.world.tileWorld(frontX + sideX * i, frontY + sideY * i);
                        if (tile != null && tile.block() instanceof StaticWall) {
                            Fx.breakProp.at(tile.worldx(), tile.worldy(), tile.block().size);
                            Call.setTile(tile, Blocks.air, Team.derelict, 0);
                            brokenCount++;
                        }
                    }
                    breakTimers.put(unit, 0f); // Сбрасываем таймер после пролома ряда
                } else {
                    breakTimers.put(unit, timer);
                }
            } else {
                // Если стена перед носом исчезла — обнуляем таймер
                breakTimers.put(unit, 0f);
            }
        }};
    }
}
