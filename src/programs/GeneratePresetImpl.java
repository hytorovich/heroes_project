package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.GeneratePreset;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class GeneratePresetImpl implements GeneratePreset {
    private static final int LIMIT_PER_TYPE = 11;
    private static final int HEIGHT = 21;

    @Override
    public Army generate(List<Unit> unitList, int maxPoints) {
        Army army = new Army();
        List<Unit> types = new ArrayList<>(unitList);
        types.removeIf(unit -> unit == null || unit.getCost() <= 0);
        types.sort(this::compareUnits);

        Set<String> usedTypes = new HashSet<>();
        List<Unit> units = army.getUnits();
        List<Unit> archers = new ArrayList<>();
        int remaining = maxPoints;
        for (Unit type : types) {
            if (type.getCost() > remaining || !usedTypes.add(type.getUnitType())) {
                continue;
            }
            int count = Math.min(LIMIT_PER_TYPE, remaining / type.getCost());
            for (int i = 1; i <= count && units.size() + archers.size() < 3 * HEIGHT; i++) {
                String name = type.getUnitType() + " " + i;
                Unit unit = new Unit(name, type.getUnitType(), type.getHealth(), type.getBaseAttack(),
                        type.getCost(), type.getAttackType(), copy(type.getAttackBonuses()),
                        copy(type.getDefenceBonuses()), 0, 0);
                if ("Ranged combat".equals(unit.getAttackType())) {
                    archers.add(unit);
                } else {
                    units.add(unit);
                }
                remaining -= type.getCost();
            }
        }
        army.setPoints(maxPoints - remaining);
        units.addAll(archers);
        deploy(units);
        return army;
    }

    // Дроби сравниваем умножением крест-накрест, чтобы избежать округления.
    private int compareUnits(Unit a, Unit b) {
        int attack = Long.compare((long) b.getBaseAttack() * a.getCost(),
                                  (long) a.getBaseAttack() * b.getCost());
        if (attack != 0) {
            return attack;
        }
        int health = Long.compare((long) b.getHealth() * a.getCost(),
                                  (long) a.getHealth() * b.getCost());
        return health != 0 ? health : Integer.compare(a.getCost(), b.getCost());
    }

    private Map<String, Double> copy(Map<String, Double> bonuses) {
        return bonuses == null ? new HashMap<>() : new HashMap<>(bonuses);
    }

    private void deploy(List<Unit> units) {
        int i = 0;
        // На передней линии оставляем проходы через клетку.
        for (int y = 0; y < HEIGHT && i < units.size(); y += 2) {
            place(units.get(i++), 2, y);
        }
        for (int x = 1; x >= 0; x--) {
            for (int y = 0; y < HEIGHT && i < units.size(); y++) {
                place(units.get(i++), x, y);
            }
        }
        for (int y = 1; y < HEIGHT && i < units.size(); y += 2) {
            place(units.get(i++), 2, y);
        }
    }

    private void place(Unit unit, int x, int y) {
        unit.setxCoordinate(x);
        unit.setyCoordinate(y);
    }
}
