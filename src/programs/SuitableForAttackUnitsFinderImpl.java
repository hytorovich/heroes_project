package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.SuitableForAttackUnitsFinder;

import java.util.ArrayList;
import java.util.List;

public class SuitableForAttackUnitsFinderImpl implements SuitableForAttackUnitsFinder {
    @Override
    public List<Unit> getSuitableUnits(List<List<Unit>> unitsByRow, boolean isLeftArmyTarget) {
        boolean[][] occupied = new boolean[27][21];
        List<Unit> living = new ArrayList<>();

        for (List<Unit> row : unitsByRow) {
            for (Unit unit : row) {
                if (unit != null && unit.isAlive()) {
                    occupied[unit.getxCoordinate()][unit.getyCoordinate()] = true;
                    living.add(unit);
                }
            }
        }

        // Левую армию атакуют справа, правую — слева.
        int direction = isLeftArmyTarget ? 1 : -1;
        List<Unit> targets = new ArrayList<>();
        for (Unit unit : living) {
            int neighborX = unit.getxCoordinate() + direction;
            if (neighborX < 0 || neighborX >= occupied.length
                    || !occupied[neighborX][unit.getyCoordinate()]) {
                targets.add(unit);
            }
        }
        return targets;
    }
}
