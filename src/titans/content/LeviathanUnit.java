package titans.content;

import arc.Core;
import arc.graphics.Color;
import arc.math.Angles;
import arc.struct.ObjectFloatMap;
import arc.util.Time;
import mindustry.Vars;
import mindustry.ai.Pathfinder;
import mindustry.ai.UnitStance;
import mindustry.ai.types.CommandAI;
import mindustry.content.Fx;
import mindustry.content.Items;
import mindustry.content.Planets;
import mindustry.entities.EntityCollisions.SolidPred;
import mindustry.entities.Units;
import mindustry.entities.bullet.ArtilleryBulletType;
import mindustry.entities.bullet.BasicBulletType;
import mindustry.entities.units.WeaponMount;
import mindustry.gen.LegsUnit;
import mindustry.gen.Unit;
import mindustry.type.Category;
import mindustry.type.ItemStack;
import mindustry.type.UnitType;
import mindustry.type.Weapon;
import mindustry.world.Tile;
import mindustry.world.blocks.defense.turrets.ItemTurret;

public class LeviathanUnit {
    public static UnitType leviathan;
    public static UnitStance amphibiousStance;
    public static ItemTurret testArtilleryTurret;

    private static final ObjectFloatMap<Unit> spawnTimers = new ObjectFloatMap<>();

    public static void load() {
        // Переключатель режима: ВЫКЛ = только вода (глубокая и мелкая), ВКЛ = выход на сушу до 10 блоков
        amphibiousStance = new UnitStance("leviathan-land-walk", "commandRally", null) {
            @Override
            public String localized() {
                return "Выход на сушу";
            }
        };

        // Снаряд навесной артиллерии (дальность 50 блоков = 400f, сплэш 4 блока = 32f)
        ArtilleryBulletType leviathanShell = new ArtilleryBulletType(3.2f, 450f) {{
            width = 18f;
            height = 22f;
            lifetime = 125f;
            splashDamage = 650f;
            splashDamageRadius = 32f;
            collidesTiles = false;
            collidesAir = false;
            scaleLife = true;
            frontColor = Color.valueOf("feb380");
            backColor = Color.valueOf("ea8878");
            hitEffect = Fx.massiveExplosion;
            despawnEffect = Fx.massiveExplosion;
            smokeEffect = Fx.shootBigSmoke2;
        }};

        // Тестовая турель навесной артиллерии
        testArtilleryTurret = new ItemTurret("leviathan-test-artillery") {{
            localizedName = "Тест: Навесная артиллерия";
            description = "Тестовая турель со снарядами Левиафана (дальность 50 блоков, сплэш 4 блока).";
            requirements(Category.turret, ItemStack.with(Items.copper, 10));
            size = 3;
            range = 400f;
            reload = 90f;
            recoil = 4f;
            shake = 3f;
            ammo(
                Items.copper, leviathanShell,
                Items.graphite, leviathanShell,
                Items.silicon, leviathanShell
            );
        }

        @Override
        public void load() {
            super.load();
            region = Core.atlas.find("ripple");
        }};

        // Суперюнит: Левиафан
        leviathan = new UnitType("leviathan") {{
            localizedName = "Левиафан";
            description = "Морской титан-амфибия. В воде защищен звеном из 6 Стражей и ведет огонь навесной артиллерией. На суше теряет дронов и тяжелую артиллерию.";

            shownPlanets.add(Planets.serpulo);
            constructor = LegsUnit::create;

            // Разрешаем свободное плавание на любой глубине и выход на берег
            canDrown = false;
            hovering = true;
            allowLegStep = true;
            pathCost = Pathfinder.costTypes.get(Pathfinder.costHover);

            health = 55000f;
            armor = 25f;
            speed = 0.42f;
            hitSize = 36f;
            rotateSpeed = 1.1f;

            legCount = 8;
            legLength = 80f;
            legForwardScl = 0.45f;
            legMoveSpace = 0.85f;
            rippleScale = 3.5f;
            stepShake = 1.5f;
            legGroupSize = 3;
            legExtension = -22f;
            legBaseOffset = 22f;
            legStraightness = 0.4f;
            baseLegStraightness = 0.5f;

            // Оружие 1: Навесная артиллерия (блокируется на суше)
            weapons.add(new Weapon("leviathan-artillery") {{
                x = 0f;
                y = -6f;
                mirror = false;
                reload = 110f;
                rotate = true;
                rotateSpeed = 1.8f;
                recoil = 5f;
                shake = 4f;
                bullet = leviathanShell;
            }

            @Override
            public void load() {
                super.load();
                region = Core.atlas.find("omura-weapon");
            }});

            // Оружие 2: Вспомогательная пушка "Спектр" (работает всегда)
            weapons.add(new Weapon("leviathan-spectre") {{
                x = 14f;
                y = 8f;
                reload = 12f;
                rotate = true;
                rotateSpeed = 4f;
                inaccuracy = 3f;
                ejectEffect = Fx.casing3;
                bullet = new BasicBulletType(7.5f, 95f) {{
                    width = 13f;
                    height = 19f;
                    lifetime = 32f;
                    pierce = true;
                    pierceCap = 2;
                    shootEffect = Fx.shootBig;
                }};
            }

            @Override
            public void load() {
                super.load();
                region = Core.atlas.find("spectre");
            }});
        }

        // Убираем запрет на глубокую воду, который по умолчанию есть у всех пауков (LegsUnit)
        @Override
        public SolidPred solidity() {
            return (x, y) -> {
                Tile tile = Vars.world.tile(x, y);
                return tile == null || tile.solid();
            };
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

            legRegion = Core.atlas.find("toxopid-leg");
            legBaseRegion = Core.atlas.find("toxopid-leg-base");
            jointRegion = Core.atlas.find("toxopid-joint");
            footRegion = Core.atlas.find("toxopid-foot");
        }

        @Override
        public void update(Unit unit) {
            super.update(unit);

            if (!unit.isValid()) {
                spawnTimers.remove(unit, 0f);
                return;
            }

            boolean onLand = unit.floorOn() != null && !unit.floorOn().isLiquid;
            boolean allowLand = unit.controller() instanceof CommandAI ai && ai.hasStance(amphibiousStance);

            // 1. Контроль режима "Выход на сушу" (если выключен — возвращаем в воду; если включен — не дальше 10 блоков)
            if (onLand) {
                float distToWater = getDistanceToWater(unit, 12);
                if (!allowLand || distToWater > 10f) {
                    pushBackToWater(unit);
                }
            }

            // 2. Блокировка навесной артиллерии (оружие №0) на суше
            if (unit.mounts.length > 0) {
                WeaponMount artilleryMount = unit.mounts[0];
                if (onLand) {
                    artilleryMount.reload = artilleryMount.weapon.reload;
                    artilleryMount.shoot = false;
                }
            }

            // 3. Пополнение эскадрильи Стражей (до 6 штук, только когда Левиафан в воде)
            if (!onLand) {
                int currentGuardians = Units.count(unit.x, unit.y, 36f * 8f,
                    u -> u.team == unit.team && u.type == GuardianUnit.guardian && u.controller() instanceof GuardianUnit.GuardianAI gai && gai.leader == unit);

                if (currentGuardians < 6) {
                    float timer = spawnTimers.get(unit, 0f) + Time.delta;
                    if (timer >= 180f) {
                        Unit g = GuardianUnit.guardian.spawn(unit.team, unit.x, unit.y);
                        if (g.controller() instanceof GuardianUnit.GuardianAI gai) {
                            gai.leader = unit;
                        }
                        Fx.spawn.at(unit.x, unit.y);
                        spawnTimers.put(unit, 0f);
                    } else {
                        spawnTimers.put(unit, timer);
                    }
                }
            }
        }

        private float getDistanceToWater(Unit unit, int maxSearchTiles) {
            Tile center = unit.tileOn();
            if (center == null) return 999f;
            if (center.floor().isLiquid) return 0f;

            float minDist = 999f;
            for (int dx = -maxSearchTiles; dx <= maxSearchTiles; dx++) {
                for (int dy = -maxSearchTiles; dy <= maxSearchTiles; dy++) {
                    Tile t = Vars.world.tile(center.x + dx, center.y + dy);
                    if (t != null && t.floor().isLiquid) {
                        float d = (float) Math.hypot(dx, dy);
                        if (d < minDist) minDist = d;
                    }
                }
            }
            return minDist;
        }

        private void pushBackToWater(Unit unit) {
            Tile center = unit.tileOn();
            if (center == null) return;

            Tile nearestWater = null;
            float bestDst = 999999f;

            for (int dx = -15; dx <= 15; dx++) {
                for (int dy = -15; dy <= 15; dy++) {
                    Tile t = Vars.world.tile(center.x + dx, center.y + dy);
                    if (t != null && t.floor().isLiquid) {
                        float dst = unit.dst2(t.worldx(), t.worldy());
                        if (dst < bestDst) {
                            bestDst = dst;
                            nearestWater = t;
                        }
                    }
                }
            }

            if (nearestWater != null) {
                float angle = unit.angleTo(nearestWater.worldx(), nearestWater.worldy());
                unit.vel.add(Angles.trnsx(angle, 0.35f), Angles.trnsy(angle, 0.35f));
            }
        }};
    }
}
