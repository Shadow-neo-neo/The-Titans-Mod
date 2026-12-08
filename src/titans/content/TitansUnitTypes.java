package titans.content;

import arc.Core;
import arc.graphics.Color;
import mindustry.Vars;
import mindustry.content.Blocks;
import mindustry.content.Fx;
import mindustry.entities.bullet.BasicBulletType;
import mindustry.entities.bullet.BulletType;
import mindustry.game.Team;
import mindustry.gen.Call;
import mindustry.gen.MechUnit;
import mindustry.gen.Sounds;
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
            // Берем спрайт ракеты Disrupt напрямую из атласа по имени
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
                shootSound = Sounds.missileLaunch;

                bullet = new BulletType(0f, 0f) {{
                    shootEffect = Fx.shootBig;
                    smokeEffect = Fx.shootSmokeMissile;
                    spawnUnit = monarchMissile;
                }};
            }

            @Override
            public void load() {
                super.load();
                // Берем спрайт пушки Власти напрямую из атласа
                region = Core.atlas.find("reign-weapon");
            }});
        }

        @Override
        public void load() {
            super.load();
            // Берем спрайты корпуса и ног Власти напрямую из атласа
            region = Core.atlas.find("reign");
            legRegion = Core.atlas.find("reign-leg");
            baseRegion = Core.atlas.find("reign-base");
            jointRegion = Core.atlas.find("reign-joint");
            footRegion = Core.atlas.find("reign-foot");
        }

        @Override
        public void update(Unit unit) {
            super.update(unit);

            float radius = unit.hitSize / 2f + 4f;
            int minX = (int)((unit.x - radius) / Vars.tilesize);
            int maxX = (int)((unit.x + radius) / Vars.tilesize);
            int minY = (int)((unit.y - radius) / Vars.tilesize);
            int maxY = (int)((unit.y + radius) / Vars.tilesize);

            for (int x = minX; x <= maxX; x++) {
                for (int y = minY; y <= maxY; y++) {
                    Tile tile = Vars.world.tile(x, y);
                    if (tile != null && tile.block() instanceof StaticWall) {
                        Fx.breakProp.at(tile.worldx(), tile.worldy(), tile.block().size);
                        Call.setTile(tile, Blocks.air, Team.derelict, 0);
                    }
                }
            }
        }};
    }
}
