package titans.content;

import arc.Core;
import arc.graphics.Color;
import arc.math.Angles;
import arc.struct.ObjectFloatMap;
import arc.struct.Seq;
import arc.util.Time;
import mindustry.Vars;
import mindustry.ai.UnitStance;
import mindustry.ai.types.CommandAI;
import mindustry.content.Blocks;
import mindustry.content.Fx;
import mindustry.content.Planets;
import mindustry.entities.bullet.BasicBulletType;
import mindustry.entities.bullet.BulletType;
import mindustry.entities.bullet.ShrapnelBulletType;
import mindustry.game.Team;
import mindustry.gen.Call;
import mindustry.gen.LegsUnit;
import mindustry.gen.MechUnit;
import mindustry.gen.Unit;
import mindustry.type.UnitType;
import mindustry.type.Weapon;
import mindustry.type.unit.MissileUnitType;
import mindustry.world.Tile;
import mindustry.world.blocks.environment.StaticWall;

public class TitansUnitTypes {
    public static UnitType monarch, rift;
    public static UnitStance teleportStance;
    private static final ObjectFloatMap<Unit> sinkTimers = new ObjectFloatMap<>();
    private static final ObjectFloatMap<Unit> tpCooldowns = new ObjectFloatMap<>();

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

            float baseDist = unit.hitSize / 2f - 2f;
            float sideX = Angles.trnsx(unit.rotation + 90f, Vars.tilesize);
            float sideY = Angles.trnsy(unit.rotation + 90f, Vars.tilesize);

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

        // Стойка телепортации для Разлома с временной текстурой "ohno"
        teleportStance = new UnitStance("rift-teleport", "ohno", null) {
            @Override
            public String localized() {
                return "Телепортация";
            }
        };


        // Суперюнит 2: Разлом
        rift = new UnitType("rift") {{
            localizedName = "Разлом";
            description = "Пространственный титан. Способен мгновенно перемещаться в указанную точку и продавливает грунт до грунтовых вод при долгом стоянии.";

            shownPlanets.add(Planets.serpulo);
            constructor = LegsUnit::create;

            health = 32000f;
            armor = 16f;
            speed = 0.52f;
            hitSize = 26f;
            rotateSpeed = 2.2f;

            legCount = 8;
            legLength = 75f;
            legForwardScl = 0.45f;
            legMoveSpace = 0.85f;
            rippleScale = 3f;
            stepShake = 1f;
            legGroupSize = 3;
            legExtension = -20f;
            legBaseOffset = 19f;
            legStraightness = 0.4f;
            baseLegStraightness = 0.5f;

            weapons.add(new Weapon("rift-cannon") {{
                x = 12f;
                y = -5f;
                reload = 45f;
                rotate = true;
                rotateSpeed = 3f;
                shootY = 7f;
                bullet = new ShrapnelBulletType() {{
                    length = 110f;
                    damage = 280f;
                    width = 25f;
                    serrationLenScl = 7f;
                    serrationSpaceOffset = 60f;
                    serrationFadeOffset = 0f;
                    serrations = 10;
                    serrationWidth = 6f;
                    fromColor = Color.valueOf("bf92f9");
                    toColor = Color.valueOf("6d56bf");
                    shootEffect = Fx.sparkShoot;
                    smokeEffect = Fx.sparkShoot;
                }};
            }

            @Override
            public void load() {
                super.load();
                region = Core.atlas.find("toxopid-cannon");
            }});
        }

        @Override
        public void init() {
            // Сначала инициализируем стандартные режимы (красная зона на скриншоте)
            super.init();
            // Добавляем телепорт справа от стандартных стоек (в синюю зону)
            stances.add(teleportStance);
        }

        @Override
        public void load() {
            super.load();
            region = Core.atlas.find("toxopid");
            legRegion = Core.atlas.find("toxopid-leg");
            legBaseRegion = Core.atlas.find("toxopid-leg-base");
            jointRegion = Core.atlas.find("toxopid-joint");
            footRegion = Core.atlas.find("toxopid-foot");
        }

        @Override
        public void update(Unit unit) {
            super.update(unit);

            if (!unit.isValid()) {
                sinkTimers.remove(unit, 0f);
                tpCooldowns.remove(unit, 0f);
                return;
            }

            // Откат телепортации (8 сек = 480 тиков)
            float cd = tpCooldowns.get(unit, 0f);
            if (cd > 0f) {
                tpCooldowns.put(unit, Math.max(0f, cd - Time.delta));
            }

            // Механика телепортации через CommandAI
            if (unit.controller() instanceof CommandAI ai && ai.hasStance(teleportStance)) {
                if (ai.targetPos != null) {
                    float tx = ai.targetPos.x;
                    float ty = ai.targetPos.y;
                    float maxRange = 28f * Vars.tilesize;

                    if (cd <= 0f && unit.within(tx, ty, maxRange)) {
                        Tile destTile = Vars.world.tileWorld(tx, ty);
                        if (destTile != null && !destTile.solid()) {
                            Fx.teleportOut.at(unit.x, unit.y, unit.rotation, Color.valueOf("bf92f9"));

                            unit.set(tx, ty);
                            unit.snapInterpolation();

                            Fx.teleport.at(tx, ty, unit.rotation, Color.valueOf("bf92f9"));
                            tpCooldowns.put(unit, 480f);
                        }
                    }
                    ai.targetPos = null;
                    ai.disableStance(teleportStance);
                }
            }

            // Продавливание грунта в воду (область 3x3 за 10 сек = 600 тиков)
            Tile centerTile = unit.tileOn();
            if (unit.vel.len() < 0.05f && centerTile != null && !centerTile.floor().isLiquid) {
                float sinkTime = sinkTimers.get(unit, 0f) + Time.delta;

                if (sinkTime % 120f < Time.delta) {
                    Fx.ripple.at(unit.x, unit.y, 2f, Color.valueOf("6d56bf"));
                }

                if (sinkTime >= 600f) {
                    int cx = centerTile.x;
                    int cy = centerTile.y;

                    for (int dx = -1; dx <= 1; dx++) {
                        for (int dy = -1; dy <= 1; dy++) {
                            Tile t = Vars.world.tile(cx + dx, cy + dy);
                            if (t != null && t.floor() != Blocks.empty && !t.floor().isLiquid) {
                                Call.setFloor(t, Blocks.water, t.overlay());
                                Fx.bubble.at(t.worldx(), t.worldy());
                            }
                        }
                    }
                    sinkTimers.put(unit, 0f);
                } else {
                    sinkTimers.put(unit, sinkTime);
                }
            } else {
                sinkTimers.put(unit, 0f);
            }
        }};
    }
}
