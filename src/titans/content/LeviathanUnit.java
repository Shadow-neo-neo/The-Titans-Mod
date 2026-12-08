package titans.content;

import arc.Core;
import arc.graphics.Color;
import arc.math.Angles;
import arc.math.Mathf;
import arc.struct.ObjectFloatMap;
import arc.struct.ObjectMap;
import arc.struct.Seq;
import arc.util.Time;
import mindustry.Vars;
import mindustry.ai.UnitStance;
import mindustry.ai.types.CommandAI;
import mindustry.content.Fx;
import mindustry.content.Items;
import mindustry.content.Planets;
import mindustry.entities.Units;
import mindustry.entities.bullet.ArtilleryBulletType;
import mindustry.entities.bullet.BasicBulletType;
import mindustry.entities.bullet.BulletType;
import mindustry.entities.units.WeaponMount;
import mindustry.gen.Building;
import mindustry.gen.Healthc;
import mindustry.gen.LegsUnit;
import mindustry.gen.Teamc;
import mindustry.gen.Unit;
import mindustry.gen.UnitEntity;
import mindustry.type.Category;
import mindustry.type.UnitType;
import mindustry.type.Weapon;
import mindustry.world.Block;
import mindustry.world.Tile;
import mindustry.world.blocks.defense.turrets.ItemTurret;
import mindustry.world.meta.BuildVisibility;

import static mindustry.type.ItemStack.with;

public class LeviathanUnit {
    public static UnitType leviathan, leviathanDrone;
    public static UnitStance amphibiousStance;
    public static Block testArtilleryTurret;

    private static final ObjectMap<Unit, Seq<Unit>> activeDrones = new ObjectMap<>();
    private static final ObjectFloatMap<Unit> spawnTimers = new ObjectFloatMap<>();
    private static final ObjectFloatMap<Unit> orbitAngles = new ObjectFloatMap<>();
    private static final ObjectMap<Unit, Teamc> aggroTargets = new ObjectMap<>();
    private static final ObjectFloatMap<Unit> lastHealthMap = new ObjectFloatMap<>();

    public static void load() {
        // Общий снаряд навесной артиллерии (дальность 50 блоков = 400f, сплэш 4 блока = 32f)
        BulletType leviathanShell = new ArtilleryBulletType(4f, 450f) {{
            lifetime = 100f; // 4f * 100f = 400f (ровно 50 блоков)
            splashDamage = 450f;
            splashDamageRadius = 32f; // 4 блока
            width = 16f;
            height = 16f;
            hitEffect = Fx.massiveExplosion;
            despawnEffect = Fx.massiveExplosion;
            smokeEffect = Fx.shootBigSmoke;
            frontColor = Color.valueOf("feb380");
            backColor = Color.valueOf("ea8878");
            collidesAir = false;
        }};

        // Тестовая турель навесной артиллерии для проверки вне юнита
        testArtilleryTurret = new ItemTurret("leviathan-test-artillery") {{
            localizedName = "Тест: Навесная артиллерия";
            description = "Тестовая башня для проверки баллистики и радиуса взрыва снаряда Левиафана.";
            requirements(Category.turret, BuildVisibility.shown, with(Items.copper, 50));
            size = 3;
            health = 2000;
            range = 400f; // 50 блоков
            reload = 90f;
            recoil = 3f;
            shake = 2f;
            targetAir = false;

            ammo(
                Items.copper, leviathanShell,
                Items.graphite, leviathanShell,
                Items.silicon, leviathanShell
            );
        }};

        // Стойка разрешения выхода на сушу
        amphibiousStance = new UnitStance("leviathan-land", "commandRally", null) {
            @Override
            public String localized() {
                return "Выход на сушу";
            }
        };

        // Дрон-защитник Левиафана (на базе Зенита)
        leviathanDrone = new UnitType("leviathan-drone") {{
            localizedName = "Страж Левиафана";
            constructor = UnitEntity::create;
            flying = true;
            health = 1400f;
            armor = 6f;
            speed = 3.2f;
            accel = 0.08f;
            drag = 0.04f;
            hitSize = 14f;
            rotateSpeed = 5f;
            engineOffset = 10f;
            engineSize = 2.5f;
            playerControllable = false;
            logicControllable = false;

            weapons.add(new Weapon("leviathan-drone-weapon") {{
                x = 5f;
                y = 2f;
                reload = 18f;
                rotate = true;
                bullet = new BasicBulletType(5.5f, 45f) {{
                    lifetime = 35f;
                    width = 8f;
                    height = 10f;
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

        // Суперюнит 3: Левиафан
        leviathan = new UnitType("leviathan") {{
            localizedName = "Левиафан";
            description = "Морской титан-амфибия. В воде окружен эскадрильей дронов и ведет навесной огонь. На суше теряет дронов и артиллерию, но сохраняет скорострельные орудия.";

            shownPlanets.add(Planets.serpulo);
            constructor = LegsUnit::create;
            hovering = true; // Не тонет в глубокой воде и может шагать по суше

            health = 52000f;
            armor = 24f;
            speed = 0.45f;
            hitSize = 36f;
            rotateSpeed = 1.1f;

            // Параметры лап (отрисовываются только на суше)
            legCount = 8;
            legLength = 75f;
            legForwardScl = 0.45f;
            legMoveSpace = 0.85f;
            rippleScale = 3f;
            stepShake = 1.2f;
            legGroupSize = 3;
            legExtension = -20f;
            legBaseOffset = 22f;

            // Оружие 1: Навесная артиллерия (блокируется на суше)
            weapons.add(new Weapon("leviathan-artillery") {{
                x = 0f;
                y = -8f;
                mirror = false;
                reload = 110f;
                rotate = true;
                rotateSpeed = 1.8f;
                recoil = 4f;
                shake = 3f;
                bullet = leviathanShell;
            }

            @Override
            public void update(Unit unit, WeaponMount mount) {
                // Блокируем стрельбу при выходе на сушу
                if (unit.floorOn() != null && !unit.floorOn().isLiquid) {
                    mount.reload = reload;
                    mount.shoot = false;
                    return;
                }
                super.update(unit, mount);
            }

            @Override
            public void load() {
                super.load();
                region = Core.atlas.find("omura-weapon");
            }});

            // Оружие 2: Скорострельная пушка Спектра (работает всегда)
            weapons.add(new Weapon("leviathan-spectre") {{
                x = 18f;
                y = 6f;
                reload = 7f;
                rotate = true;
                rotateSpeed = 4f;
                inaccuracy = 4f;
                recoil = 2f;
                bullet = new BasicBulletType(7.5f, 65f) {{
                    lifetime = 32f; // 240f дальность
                    width = 11f;
                    height = 15f;
                    frontColor = Color.valueOf("ffffff");
                    backColor = Color.valueOf("feb380");
                }};
            }

            @Override
            public void load() {
                super.load();
                region = Core.atlas.find("spectre-weapon");
            }});
        }

        @Override
        public void init() {
            super.init();
            stances.add(amphibiousStance);
        }

        @Override
        public void load() {
            super.load();
            region = Core.atlas.find("omura");
            fullIcon = Core.atlas.find("omura-full");
            uiIcon = Core.atlas.find("omura-full");

            // Лапы Токсопида для отображения на суше
            legRegion = Core.atlas.find("toxopid-leg");
            legBaseRegion = Core.atlas.find("toxopid-leg-base");
            jointRegion = Core.atlas.find("toxopid-joint");
            footRegion = Core.atlas.find("toxopid-foot");
        }

        @Override
        public void drawLegs(Unit unit) {
            // Отрисовываем лапы только когда Левиафан на суше
            if (unit.floorOn() != null && !unit.floorOn().isLiquid) {
                super.drawLegs(unit);
            }
        }

        @Override
        public void update(Unit unit) {
            super.update(unit);

            if (!unit.isValid()) {
                Seq<Unit> deadList = activeDrones.remove(unit);
                if (deadList != null) {
                    for (Unit d : deadList) {
                        if (d.isValid()) d.kill();
                    }
                }
                spawnTimers.remove(unit, 0f);
                orbitAngles.remove(unit, 0f);
                aggroTargets.remove(unit);
                lastHealthMap.remove(unit, 0f);
                return;
            }

            boolean onLand = unit.floorOn() != null && !unit.floorOn().isLiquid;
            boolean canWalkLand = unit.controller() instanceof CommandAI ai && ai.hasStance(amphibiousStance);

            // 1. КОНТРОЛЬ ВЫХОДА НА СУШУ (не дальше 10 блоков от воды и только при активной стойке)
            if (onLand) {
                Tile nearestWater = findNearestWater(unit.tileX(), unit.tileY(), 14);
                float distToWater = nearestWater == null ? 999f : Mathf.dst(unit.x, unit.y, nearestWater.worldx(), nearestWater.worldy());

                if (!canWalkLand || distToWater > 10f * Vars.tilesize) {
                    if (nearestWater != null) {
                        float backAngle = unit.angleTo(nearestWater.worldx(), nearestWater.worldy());
                        unit.vel.set(Angles.trnsx(backAngle, speed * 1.5f), Angles.trnsy(backAngle, speed * 1.5f));
                        unit.moveAt(unit.vel);
                    }
                }
            }

            // 2. УПРАВЛЕНИЕ ЭСКАДРИЛЬЕЙ ДРОНОВ (до 6 штук)
            Seq<Unit> drones = activeDrones.get(unit, Seq::new);
            drones.removeAll(d -> !d.isValid() || d.dead);

            // Штраф за выход на сушу: все дроны мгновенно уничтожаются
            if (onLand) {
                for (Unit d : drones) {
                    d.kill();
                }
                drones.clear();
                aggroTargets.remove(unit);
                spawnTimers.put(unit, 0f);
                lastHealthMap.put(unit, unit.health);
                return;
            }

            // Спавн нового дрона в воде (раз в 5 секунд = 300 тиков, максимум 6)
            if (drones.size < 6) {
                float st = spawnTimers.get(unit, 0f) + Time.delta;
                if (st >= 300f) {
                    Unit d = leviathanDrone.spawn(unit.team, unit.x, unit.y);
                    drones.add(d);
                    Fx.spawn.at(unit.x, unit.y);
                    spawnTimers.put(unit, 0f);
                } else {
                    spawnTimers.put(unit, st);
                }
            }

            // 3. ЛОГИКА АГРА (если Левиафан или дрон получил урон)
            float prevHp = lastHealthMap.get(unit, unit.health);
            boolean tookDamage = unit.health < prevHp - 0.1f;
            lastHealthMap.put(unit, unit.health);

            for (Unit d : drones) {
                if (d.damaged()) tookDamage = true;
            }

            Teamc target = aggroTargets.get(unit);
            // Проверка актуальности цели и радиуса возврата (35 блоков = 280f)
            if (target != null) {
                boolean invalidTarget = (target instanceof Healthc h && !h.isValid()) || target.team() == unit.team;
                if (invalidTarget || !unit.within(target, 35f * Vars.tilesize)) {
                    target = null;
                    aggroTargets.remove(unit);
                }
            }

            if (target == null && tookDamage) {
                Teamc attacker = Units.closestEnemy(unit.team, unit.x, unit.y, 35f * Vars.tilesize, u -> true);
                if (attacker != null) {
                    target = attacker;
                    aggroTargets.put(unit, target);
                }
            }

            // 4. ДВИЖЕНИЕ ДРОНОВ: АТАКА ИЛИ ОРБИТА МНОГОУГОЛЬНИКА (радиус 10 блоков = 80f)
            float baseAngle = orbitAngles.get(unit, 0f) - 0.8f * Time.delta; // По часовой стрелке
            orbitAngles.put(unit, baseAngle);

            int count = drones.size;
            for (int i = 0; i < count; i++) {
                Unit d = drones.get(i);
                if (target != null) {
                    // Преследование обидчика
                    float angleToEnemy = d.angleTo(target);
                    d.rotation = Angles.moveToward(d.rotation, angleToEnemy, 5f * Time.delta);
                    if (!d.within(target, 14f * Vars.tilesize)) {
                        d.vel.trns(angleToEnemy, leviathanDrone.speed);
                    } else {
                        d.vel.scl(0.85f);
                    }
                    d.controlWeapons(true, true);
                } else {
                    // Построение правильного многоугольника на орбите 10 блоков
                    float slotAngle = baseAngle - (360f / count) * i;
                    float destX = unit.x + Angles.trnsx(slotAngle, 10f * Vars.tilesize);
                    float destY = unit.y + Angles.trnsy(slotAngle, 10f * Vars.tilesize);

                    float moveAngle = d.angleTo(destX, destY);
                    float dist = d.dst(destX, destY);
                    d.vel.trns(moveAngle, Math.min(leviathanDrone.speed * 1.4f, dist * 0.15f));
                    d.rotation = Angles.moveToward(d.rotation, slotAngle - 90f, 5f * Time.delta);
                    d.controlWeapons(false, false);
                }
            }
        }

        private Tile findNearestWater(int cx, int cy, int maxRadius) {
            Tile best = null;
            float bestDst = Float.MAX_VALUE;
            for (int dx = -maxRadius; dx <= maxRadius; dx++) {
                for (int dy = -maxRadius; dy <= maxRadius; dy++) {
                    Tile t = Vars.world.tile(cx + dx, cy + dy);
                    if (t != null && t.floor() != null && t.floor().isLiquid) {
                        float dst = dx * dx + dy * dy;
                        if (dst < bestDst) {
                            bestDst = dst;
                            best = t;
                        }
                    }
                }
            }
            return best;
        }};
    }
}
