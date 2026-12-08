package titans;

import arc.audio.*;
import arc.graphics.*;
import arc.math.*;
import arc.struct.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.entities.*;
import mindustry.entities.bullet.*;
import mindustry.gen.*;
import mindustry.mod.*;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.blocks.environment.*;

public class TitansMod extends Mod {
    public static UnitType monarch;

    // Храним прогресс бурения для каждого Монарха на карте отдельно
    private static final ObjectFloatMap<Unit> drillTimers = new ObjectFloatMap<>();

    @Override
    public void loadContent() {
        monarch = new UnitType("monarch") {{
            localizedName = "Монарх";
            description = "Сверхтяжелый осадный шагоход. Пробуривает проходы шириной в 3 блока сквозь скалы и сокрушает вражеские укрепления навесной артиллерией.";

            constructor = MechUnit::create;
            speed = 0.42f;
            
            // Габариты: 15.5 пикселей гарантируют, что юнит занимает 2 тайла (16px) и не влезет в проход шириной 1 тайл
            hitSize = 15.5f; 
            health = 24000f;
            armor = 18f;

            // Временные текстуры от Власти (Reign)
            region = UnitTypes.reign.region;
            legRegion = UnitTypes.reign.legRegion;
            baseRegion = UnitTypes.reign.baseRegion;

            // Навесная артиллерия (бьет по постройкам и стенам врага)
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

                // Очищаем таймер, если юнит уничтожен
                if (unit.dead) {
                    drillTimers.remove(unit, 0f);
                    return;
                }

                // Проверяем, пытается ли Монарх двигаться вперед
                if (unit.vel.len() > 0.02f) {
                    // Точка прямо перед корпусом юнита
                    float frontDist = hitSize + 4f;
                    float frontX = unit.x + Angles.trnsx(unit.rotation, frontDist);
                    float frontY = unit.y + Angles.trnsy(unit.rotation, frontDist);

                    int centerTileX = World.toTile(frontX);
                    int centerTileY = World.toTile(frontY);

                    // Вектор "вправо" перпендикулярно взгляду Монарха, чтобы взять ширину ровно в 3 блока (-1, 0, +1)
                    float sideX = Angles.trnsx(unit.rotation - 90f, 1f);
                    float sideY = Angles.trnsy(unit.rotation - 90f, 1f);

                    Seq<Tile> rockTiles = new Seq<>();

                    for (int w = -1; w <= 1; w++) {
                        int tx = Math.round(centerTileX + sideX * w);
                        int ty = Math.round(centerTileY + sideY * w);

                        // Защита от разрушения самого края карты (отступ 2 тайла)
                        if (tx >= 2 && tx < Vars.world.width() - 2 && ty >= 2 && ty < Vars.world.height() - 2) {
                            Tile tile = Vars.world.tile(tx, ty);
                            if (tile != null && isNaturalRock(tile)) {
                                rockTiles.add(tile);
                            }
                        }
                    }

                    // Если перед носом есть природные скалы — запускаем режим бурения
                    if (rockTiles.any()) {
                        // Сопротивление породы: замедляем Монарха на 70%
                        unit.vel.scl(0.3f);

                        float timer = drillTimers.get(unit, 0f) + 1f;
                        drillTimers.put(unit, timer);

                        // Каждые 5 тиков спавним частицы бурения и искры на скалах
                        if (timer % 5f < 1f) {
                            for (Tile t : rockTiles) {
                                Fx.mineHuge.at(t.worldx(), t.worldy(), t.block().mapColor);
                                Fx.hitBulletColor.at(t.worldx(), t.worldy(), Color.valueOf("ffaa5f"));
                            }
                            Sounds.drillImpact.at(frontX, frontY, 0.8f, 0.6f);
                        }

                        // Таймер бурения: 40 тиков (~0.66 сек) на один ряд породы
                        if (timer >= 40f) {
                            for (Tile t : rockTiles) {
                                // Эффект обрушения камня
                                Fx.breakProp.at(t.worldx(), t.worldy());
                                // Имитация команды Мирового процессора "Установить блок -> воздух"
                                t.setBlock(Blocks.air);
                            }
                            Sounds.rockBreak.at(frontX, frontY);
                            drillTimers.put(unit, 0f);
                        }
                    } else {
                        // Если скал перед носом нет — плавно сбрасываем таймер
                        drillTimers.put(unit, 0f);
                    }
                }
            }

            // Проверка, является ли блок природным окружением (скала, валун, рудная стена)
            private boolean isNaturalRock(Tile tile) {
                Block b = tile.block();
                return (b instanceof StaticWall || b instanceof Prop) && b != Blocks.air;
            }
        };
    }
}
