package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.GeneratePreset;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class GeneratePresetImpl implements GeneratePreset {

    private static final int MAX_UNITS_PER_TYPE = 11;
    private static final int DEPLOY_WIDTH = 3;
    private static final int DEPLOY_HEIGHT = 21;

    @Override
    public Army generate(List<Unit> unitList, int maxPoints) {
        List<Unit> sortedTypes = new ArrayList<>(unitList);
        sortedTypes.sort(
                Comparator.comparingDouble((Unit u) -> (double) u.getBaseAttack() / u.getCost())
                        .thenComparingDouble(u -> (double) u.getHealth() / u.getCost())
                        .reversed()
        );

        // Генерируем и перемешиваем все доступные клетки левой зоны (3 x 21 = 63 клетки)
        List<int[]> availableCells = new ArrayList<>();
        for (int x = 0; x < DEPLOY_WIDTH; x++) {
            for (int y = 0; y < DEPLOY_HEIGHT; y++) {
                availableCells.add(new int[]{x, y});
            }
        }
        Collections.shuffle(availableCells);

        List<Unit> selectedUnits = new ArrayList<>();
        int currentPoints = 0;
        int cellIndex = 0;

        for (Unit prototype : sortedTypes) {
            int count = 0;
            while (count < MAX_UNITS_PER_TYPE
                    && currentPoints + prototype.getCost() <= maxPoints
                    && cellIndex < availableCells.size()) {
                count++;
                int[] coords = availableCells.get(cellIndex++);
                Unit newUnit = new Unit(
                        prototype.getUnitType() + " " + count,
                        prototype.getUnitType(),
                        prototype.getHealth(),
                        prototype.getBaseAttack(),
                        prototype.getCost(),
                        prototype.getAttackType(),
                        prototype.getAttackBonuses(),
                        prototype.getDefenceBonuses(),
                        coords[0],
                        coords[1]
                );
                selectedUnits.add(newUnit);
                currentPoints += prototype.getCost();
            }
        }

        Army army = new Army(selectedUnits);
        army.setPoints(currentPoints);
        return army;
    }
}
