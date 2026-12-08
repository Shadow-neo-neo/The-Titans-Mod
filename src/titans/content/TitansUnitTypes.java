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
            speed = 0.25f;
            hitSize = 34f;
            rotateSpeed = 1f;

            stepShake = 2f;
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

            if (!unit.isValid()) {
                breakTimers.remove(unit, 0f);
                return;
            }

            // Точка физического касания перед носом (чуть ближе hitSize/2, чтобы цеплять первый ряд)
            float baseDist = unit.hitSize / 2f - 2f;

            // Перпендикулярный вектор для ширины в 3 блока (-1, 0, +1)
            float sideX = Angles.trnsx(unit.rotation + 90f, Vars.tilesize);
            float sideY = Angles.trnsy(unit.rotation + 90f, Vars.tilesize);

            // Проверяем, упирается ли юнит в первый (ближний) ряд стен
            boolean touchingWall = false;
            float firstRowX = unit.x + Angles.trnsx(unit.rotation, baseDist);
            float firstRowY = unit.y + Angles.trnsy(unit.rotation, baseDist);

            for (int side = -1; side <= 1; side++) {
                Tile tile = Vars.world.tileWorld(firstRowX + sideX * side, firstRowY + sideY * side);
                if (tile != null && tile.block() instanceof StaticWall) {
                    touchingWall = true;
                    break;
                }
            }

            if (touchingWall) {
                float timer = breakTimers.get(unit, 0f) + Time.delta;
                if (timer >= 120f) {
                    // Сносим 2 ряда в глубину (depth = 0 и 1) и 3 блока в ширину (side = -1, 0, 1)
                    for (int depth = -1; depth < 1; depth++) {
                        float dist = baseDist + depth * Vars.tilesize;
                        float rowX = unit.x + Angles.trnsx(unit.rotation, dist);
                        float rowY = unit.y + Angles.trnsy(unit.rotation, dist);

                        for (int side = -1; side <= 1; side++) {
                            Tile tile = Vars.world.tileWorld(rowX + sideX * side, rowY + sideY * side);
                            if (tile != null && tile.block() instanceof StaticWall) {
                                Fx.breakProp.at(tile.worldx(), tile.worldy(), tile.block().size);
                                Call.setTile(tile, Blocks.air, Team.derelict, 0);
                            }
                        }
                    }
                    breakTimers.put(unit, 0f);
                } else {
                    breakTimers.put(unit, timer);
                }
            } else {
                breakTimers.put(unit, 0f);
            }
        }};
    }
}
