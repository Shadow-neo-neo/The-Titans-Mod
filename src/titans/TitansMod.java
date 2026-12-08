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
import mindustry.world.*;
import mindustry.world.blocks.environment.*;

public class TitansMod extends Mod {
    public static UnitType monarch;

    // Таймеры прогресса бурения для каждого Монарха на карте
    private static final ObjectFloatMap<Unit> drillTimers = new ObjectFloatMap<>();

    @Override
    public void loadContent() {
        monarch = new UnitType("monarch") {
            {
                localizedName = "Монарх";
                description = "Сверхтяжелый осадный шагоход. Пробуривает проходы шириной в 3 блока сквозь скалы и сокрушает вражеские укрепления навесной артиллерией.";

                constructor = MechUnit::create;
                speed = 0.42f;
                // Габариты 15.5px (почти 2 тайла) — не пролезет в проход шириной 1 блок
                hitSize = 15.5f;
                health = 24000f;
                armor = 18f;

                // Навесная артиллерия против вражеских построек и стен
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
            }

            // Берем готовые спрайты от Власти (Reign), чтобы юнит не был невидимым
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

                // Бурение работает только при движении вперед
                if (unit.vel.len() > 0.02f) {
                    float frontDist = hitSize + 4f;
                    float frontX = unit.x + Angles.trnsx(unit.rotation, frontDist);
                    float frontY = unit.y + Angles.trnsy(unit.rotation, frontDist);

                    int centerTileX = World.toTile(frontX);
                    int centerTileY = World.toTile(frontY);

                    // Перпендикуляр к взгляду для захвата ширины ровно в 3 тайла (-1, 0, +1)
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
                        // Сопротивление породы: замедляем Монарха на 70%
                        unit.vel.scl(0.3f);

                        float timer = drillTimers.get(unit, 0f) + 1f;
                        drillTimers.put(unit, timer);

                        // Частицы искр и звук бурения каждые 5 тиков
                        if (timer % 5f < 1f) {
                            for (Tile t : rockTiles) {
                                Fx.mineHuge.at(t.worldx(), t.worldy(), t.block().mapColor);
                                Fx.hitBulletColor.at(t.worldx(), t.worldy(), Color.valueOf("ffaa5f"));
                            }
                            Sounds.drill.at(frontX, frontY, 0.8f, 0.6f);
                        }

                        // Через 120 тиков (2 сек) пробиваем ряд из 3 скал
                        if (timer >= 120f) {
                            for (Tile t : rockTiles) {
                                Fx.breakProp.at(t.worldx(), t.worldy());
                                t.setBlock(Blocks.air);
                            }
                            Sounds.boom.at(frontX, frontY, 1.2f, 0.7f);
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
