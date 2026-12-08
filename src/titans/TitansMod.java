package titans;

import arc.graphics.*;
import arc.math.*;
import arc.math.geom.*;
import arc.struct.*;
import mindustry.*;
import mindustry.ai.*;
import mindustry.content.*;
import mindustry.entities.bullet.*;
import mindustry.gen.*;
import mindustry.mod.*;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.blocks.environment.*;

public class TitansMod extends Mod {
    public static UnitType monarch, rift;
    public static UnitStance teleportStance;

    private static final ObjectFloatMap<Unit> drillTimers = new ObjectFloatMap<>();
    private static final ObjectFloatMap<Unit> sinkTimers = new ObjectFloatMap<>();
    private static final ObjectFloatMap<Unit> teleportCooldowns = new ObjectFloatMap<>();

    @Override
    public void loadContent() {
        teleportStance = new UnitStance("rift-teleport", "Телепортация", Icon.upOpen);

        // ==========================================
        // ЮНИТ 1: МОНАРХ (Осадный буровой шагоход)
        // ==========================================
        monarch = new UnitType("monarch") {{
            localizedName = "Монарх";
            description = "Сверхтяжелый осадный шагоход. Пробуривает проходы шириной в 3 блока сквозь скалы и сокрушает вражеские укрепления навесной артиллерией.";

            constructor = MechUnit::create;
            speed = 0.42f;
            hitSize = 15.5f;
            health = 24000f;
            armor = 18f;

            region = UnitTypes.reign.region;
            legRegion = UnitTypes.reign.legRegion;
            baseRegion = UnitTypes.reign.baseRegion;

            weapons.add(new Weapon("monarch-artillery") {{
                reload = 90f;
                x = 16f;
                y = -2f;
                shoot.shots = 4;
                shoot.shotDelay = 8f;
                inaccuracy = 12f;
                velocityRnd = 0.2f;
                shootSound = Sounds.artillery;

                bullet = new ArtilleryBulletType(4.5f, 160f) {{
                    width = 18f;
                    height = 24f;
                    lifetime = 85f;
                    splashDamage = 140f;
                    splashDamageRadius = 48f;
                    frontColor = Color.valueOf("ffaa5f");
                    backColor = Color.valueOf("d4502a");
                    hitEffect = Fx.massiveExplosion;
                }};
            }});
        }} {
            @Override
            public void update(Unit unit) {
                super.update(unit);
                if (unit.dead) {
                    drillTimers.remove(unit, 0f);
                    return;
                }

                if (unit.vel.len() > 0.02f) {
                    float frontDist = hitSize + 4f;
                    float frontX = unit.x + Angles.trnsx(unit.rotation, frontDist);
                    float frontY = unit.y + Angles.trnsy(unit.rotation, frontDist);

                    int centerTileX = World.toTile(frontX);
                    int centerTileY = World.toTile(frontY);

                    float sideX = Angles.trnsx(unit.rotation - 90f, 1f);
                    float sideY = Angles.trnsy(unit.rotation - 90f, 1f);

                    Seq<Tile> rockTiles = new Seq<>();
                    for (int w = -1; w <= 1; w++) {
                        int tx = Math.round(centerTileX + sideX * w);
                        int ty = Math.round(centerTileY + sideY * w);

                        if (tx >= 2 && tx < Vars.world.width() - 2 && ty >= 2 && ty < Vars.world.height() - 2) {
                            Tile tile = Vars.world.tile(tx, ty);
                            if (tile != null && isNaturalRock(tile)) {
                                rockTiles.add(tile);
                            }
                        }
                    }

                    if (rockTiles.any()) {
                        unit.vel.scl(0.3f);
                        float timer = drillTimers.get(unit, 0f) + 1f;
                        drillTimers.put(unit, timer);

                        if (timer % 5f < 1f) {
                            for (Tile t : rockTiles) {
                                Fx.mineHuge.at(t.worldx(), t.worldy(), t.block().mapColor);
                                Fx.hitBulletColor.at(t.worldx(), t.worldy(), Color.valueOf("ffaa5f"));
                            }
                            Sounds.drillImpact.at(frontX, frontY, 0.8f, 0.6f);
                        }

                        if (timer >= 40f) {
                            for (Tile t : rockTiles) {
                                Fx.breakProp.at(t.worldx(), t.worldy());
                                t.setBlock(Blocks.air);
                            }
                            Sounds.rockBreak.at(frontX, frontY);
                            drillTimers.put(unit, 0f);
                        }
                    } else {
                        drillTimers.put(unit, 0f);
                    }
                }
            }

            private boolean isNaturalRock(Tile tile) {
                Block b = tile.block();
                return (b instanceof StaticWall || b instanceof Prop) && b != Blocks.air;
            }
        };

        // ==========================================
        // ЮНИТ 2: РАЗЛОМ (Паук с телепортом и проседанием грунта)
        // ==========================================
        rift = new UnitType("rift") {{
            localizedName = "Разлом";
            description = "Пространственный шагоход-паук. Способен совершать мгновенные скачки через панель командования и своим весом продавливает грунт до водоносных слоев.";

            constructor = LegsUnit::create;
            speed = 0.52f;
            hitSize = 24f;
            health = 21000f;
            armor = 14f;
            legCount = 6;
            legLength = 26f;
            hovering = true;

            region = UnitTypes.toxopid.region;
            legRegion = UnitTypes.toxopid.legRegion;
            legBaseRegion = UnitTypes.toxopid.legBaseRegion;
            jointRegion = UnitTypes.toxopid.jointRegion;
            baseJointRegion = UnitTypes.toxopid.baseJointRegion;

            commands = Seq.with(UnitCommand.moveCommand);
            stances = Seq.with(teleportStance);

            weapons.add(new Weapon("rift-cannon") {{
                reload = 55f;
                x = 14f;
                y = 4f;
                shootSound = Sounds.plasmaboom;
                bullet = new BasicBulletType(6f, 220f) {{
                    width = 15f;
                    height = 20f;
                    lifetime = 45f;
                    splashDamage = 110f;
                    splashDamageRadius = 32f;
                    frontColor = Color.valueOf("bf92f9");
                    backColor = Color.valueOf("6d56bf");
                    hitEffect = Fx.purpleLaserChargeSmall;
                }};
            }});
        }} {
            final float maxTeleportRange = 240f;
            final float teleportReloadTime = 480f;

            @Override
            public void update(Unit unit) {
                super.update(unit);
                if (unit.dead) {
                    sinkTimers.remove(unit, 0f);
                    teleportCooldowns.remove(unit, 0f);
                    return;
                }

                float cd = teleportCooldowns.get(unit, 0f);
                if (cd > 0f) {
                    teleportCooldowns.put(unit, Math.max(0f, cd - 1f));
                }

                if (unit.isCommand() && unit.command().hasStance(teleportStance)) {
                    Vec2 targetPos = unit.command().targetPos;

                    if (targetPos != null) {
                        float dist = unit.dst(targetPos);

                        if (cd <= 0f && dist <= maxTeleportRange && canTeleportTo(targetPos.x, targetPos.y)) {
                            Fx.teleportOut.at(unit.x, unit.y, unit.hitSize, Color.valueOf("bf92f9"));
                            Sounds.plasmadrop.at(unit.x, unit.y);

                            unit.set(targetPos.x, targetPos.y);
                            unit.snapInterpolation();

                            Fx.teleport.at(unit.x, unit.y, unit.hitSize, Color.valueOf("bf92f9"));
                            Sounds.plasmaboom.at(unit.x, unit.y);

                            teleportCooldowns.put(unit, teleportReloadTime);
                            unit.command().targetPos = null;
                            unit.command().setStance(teleportStance, false);
                        } else {
                            Fx.hitBulletColor.at(targetPos.x, targetPos.y, Color.scarlet);
                            unit.command().targetPos = null;
                        }
                    }
                }

                if (unit.vel.len() < 0.02f) {
                    float sinkTimer = sinkTimers.get(unit, 0f) + 1f;
                    sinkTimers.put(unit, sinkTimer);

                    if (sinkTimer >= 180f) {
                        int cx = World.toTile(unit.x);
                        int cy = World.toTile(unit.y);
                        boolean flooded = false;

                        for (int dx = -1; dx <= 1; dx++) {
                            for (int dy = -1; dy <= 1; dy++) {
                                Tile t = Vars.world.tile(cx + dx, cy + dy);
                                if (t != null && !t.floor().isLiquid && !t.solid()) {
                                    t.setFloor(Blocks.water);
                                    flooded = true;
                                }
                            }
                        }

                        if (flooded) {
                            Fx.ripple.at(unit.x, unit.y, unit.hitSize, Color.valueOf("596ab8"));
                            Sounds.splash.at(unit.x, unit.y);
                        }
                        sinkTimers.put(unit, 0f);
                    }
                } else {
                    sinkTimers.put(unit, 0f);
                }
            }

            private boolean canTeleportTo(float x, float y) {
                Tile tile = Vars.world.tileWorld(x, y);
                return tile != null && !tile.solid();
            }
        };
    }
}
