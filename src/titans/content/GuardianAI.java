package titans.content;

import arc.math.Angles;
import arc.math.Mathf;
import arc.struct.Seq;
import arc.util.Time;
import mindustry.entities.Units;
import mindustry.entities.units.AIController;
import mindustry.gen.Teamc;
import mindustry.gen.Unit;

public class GuardianAI extends AIController {
    public Unit leader;
    private float lastHealth = -1f;
    private Teamc aggressor = null;

    @Override
    public void updateUnit() {
        // 1. Восстановление привязки к Левиафану (после перезахода на карту)
        if (leader == null || !leader.isValid()) {
            leader = Units.closest(unit.team, unit.x, unit.y, 35f * 8f, u -> u.type == LeviathanUnit.leviathan);
            if (leader == null) {
                unit.kill(); // Если рядом нет Левиафана — Страж самоуничтожается
                return;
            }
        }

        // 2. Если Левиафан вышел на сушу — Страж уничтожается
        if (leader.floorOn() != null && !leader.floorOn().isLiquid) {
            unit.kill();
            return;
        }

        // 3. Проверка получения урона самим Стражем
        if (lastHealth < 0f) lastHealth = unit.health;
        if (unit.health < lastHealth) {
            // Ищем обидчика в радиусе 35 блоков (280 пикселей) от Левиафана
            Teamc attacker = Units.closestTarget(unit.team, leader.x, leader.y, 35f * 8f);
            if (attacker != null) {
                aggressor = attacker;
            }
        }
        lastHealth = unit.health;

        // 4. Проверка актуальности цели (существует ли в мире и не убежала ли дальше 35 блоков)
        if (aggressor != null) {
            if (!aggressor.isAdded() || !leader.within(aggressor, 35f * 8f)) {
                aggressor = null;
            }
        }

        // 5. Поведение: Атака обидчика ИЛИ полет строем вокруг Левиафана
        if (aggressor != null) {
            // Летим к цели и атакуем
            moveTo(aggressor, unit.type.range * 0.75f);
            unit.lookAt(aggressor);
            if (unit.within(aggressor, unit.type.range)) {
                unit.controlWeapons(true);
            }
        } else {
            // Собираем всех живых Стражей этого Левиафана, чтобы выстроить ровный многоугольник
            Seq<Unit> squad = new Seq<>();
            Units.nearby(unit.team, leader.x, leader.y, 36f * 8f, u -> {
                if (u.type == GuardianUnit.guardian && u.controller() instanceof GuardianAI ai && ai.leader == leader) {
                    squad.add(u);
                }
            });
            squad.sort(u -> u.id); // Сортировка по ID исключает дерганье позиций

            int index = Math.max(0, squad.indexOf(unit));
            int count = Math.max(1, squad.size);

            // Вращение по часовой стрелке (-Time.time) на радиусе 10 блоков (80 пикселей)
            float baseAngle = (-Time.time * 0.6f) % 360f;
            float angle = baseAngle + (360f / count) * index;
            float orbitRadius = 10f * 8f;

            float targetX = leader.x + Angles.trnsx(angle, orbitRadius);
            float targetY = leader.y + Angles.trnsy(angle, orbitRadius);

            // Плавно ведем в точку орбиты и смотрим по касательной
            vec.set(targetX - unit.x, targetY - unit.y);
            if (vec.len() > 2f) {
                unit.movePref(vec.limit(unit.speed()));
            }
            unit.lookAt(unit.x + Angles.trnsx(angle - 90f, 10f), unit.y + Angles.trnsy(angle - 90f, 10f));
            unit.controlWeapons(false);
        }
    }
}
