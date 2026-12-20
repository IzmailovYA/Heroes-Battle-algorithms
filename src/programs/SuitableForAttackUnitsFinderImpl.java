package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.SuitableForAttackUnitsFinder;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SuitableForAttackUnitsFinderImpl implements SuitableForAttackUnitsFinder {

    @Override
    public List<Unit> getSuitableUnits(List<List<Unit>> unitsByRow, boolean isLeftArmyTarget) {
        List<Unit> suitableUnits = new ArrayList<>();

        for (List<Unit> row : unitsByRow) {
            if (row == null || row.isEmpty()) {
                continue;
            }

            Set<Integer> occupiedY = new HashSet<>();
            for (Unit unit : row) {
                if (unit != null && unit.isAlive()) {
                    occupiedY.add(unit.getyCoordinate());
                }
            }

            for (Unit unit : row) {
                if (unit != null && unit.isAlive()) {
                    int y = unit.getyCoordinate();
                    int blockingY = isLeftArmyTarget ? (y - 1) : (y + 1);
                    if (!occupiedY.contains(blockingY)) {
                        suitableUnits.add(unit);
                    }
                }
            }
        }
        return suitableUnits;
    }
}
