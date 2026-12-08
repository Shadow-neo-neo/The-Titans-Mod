package titans;

import arc.graphics.*;
import arc.math.*;
import arc.struct.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.entities.bullet.*;
import mindustry.gen.*;
import mindustry.mod.*;
import mindustry.type.*;
import mindustry.type.unit.*;
import mindustry.world.*;
import mindustry.world.blocks.environment.*;

public class TitansMod extends Mod {
    public static UnitType monarch, monarchMissile;

    private static final ObjectFloatMap<Unit> drillTimers = new ObjectFloatMap<>();

    @Override
    public void loadContent() {
        monarchMissile = new MissileUnitType("monarch-missile") {{
            speed = 4.6f;
            maxRange = 6f;
            lifetime = 95f;
            outlineColor = Color.valueOf("2d2f39");
            engineColor = Color.valueOf("ffaa5f");
            trailColor = Color.valueOf("d4502a");
            engineLayer = 110f;
            engineSize = 3.1f;
            engineOffset = 10f;
            rotateSpeed = 0.25f;
            trailLength = 18;
            missileAccelTime = 30f;
            lowAltitude = true;
            loopSound = Sounds.missileTrail;
            loopSoundVolume = 0.6f;
            deathSound = Sounds.largeExplosion;
            targetAir = false;
            targetUnderBlocks = false;

            health = 210f;
            hidden = true;

            weapons.add(new Weapon() {{
                shootCone = 360f;
                mirror = false;
                reload = 1f;
                deathExplosionEffect = Fx.massiveExplosion;
                shootOnDeath = true;
                shake = 10f;
                bullet = new ExplosionBulletType(850f, 56f) {{
                    hitColor = Color.valueOf("ffaa5f");
                    shootEffect = new mindustry.entities.effect.MultiEffect(
                        Fx.massiveExplosion,
                        Fx.scatheExplosion,
                        Fx.scatheLight
                    );
                    collidesAir = false;
                }};
            }});
        }};

        monarch = new UnitType("monarch") {
            {
                localizedName = "Монарх";
                description = "Сверхтяжелый осадный шагоход. Пробуривает проходы шириной в 3 блока сквозь скалы и обстреливает вражеские укрепления дальнобойными ракетами.";

                constructor = MechUnit::create;
                speed = 0.42f;
                hitSize = 15.5f;
                health = 24000f;
                armor = 18f;

                shownPlanets.add(Planets.serpulo);

                weapons.add(new Weapon("monarch-missile-launcher") {{
                    reload = 240f;
                    x = 14f;
                    y = -4f;
                    shootY = 4f;
                    rotate = false;
                    shake = 4f;
                    shootSound = Sounds.missileLaunch;

                    bullet = new BulletType() {{
                        shootEffect = Fx.shootBig;
                        smokeEffect = Fx.shootBigSmoke2;
                        shake = 2f;
                        speed = 0f;
                        keepVelocity = false;
                        spawnUnit = monarchMissile;
                    }};
                }});
            }

            @Override
            public void load() {
                super.load();
                region = UnitTypes.reign.region;
                fullIcon = UnitTypes.reign.fullIcon;
                uiIcon = UnitTypes.reign.uiIcon;
            }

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
                            Sounds.explosion.at(frontX, frontY, 1.2f, 0.7f);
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
    }
}
