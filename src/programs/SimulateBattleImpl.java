package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.SimulateBattle;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class SimulateBattleImpl implements SimulateBattle {

    private PrintBattleLog printBattleLog; // Игра внедряет это поле сама через рефлексию

    @Override
    public void simulate(Army playerArmy, Army computerArmy) throws InterruptedException {
        while (hasAliveUnits(playerArmy) && hasAliveUnits(computerArmy)) {
            List<Unit> turnOrder = new ArrayList<>();
            addAliveUnits(playerArmy, turnOrder);
            addAliveUnits(computerArmy, turnOrder);

            turnOrder.sort(Comparator.comparingInt(Unit::getBaseAttack).reversed());

            for (Unit unit : turnOrder) {
                if (!unit.isAlive()) {
                    continue;
                }

                Unit target = unit.getProgram().attack();
                if (printBattleLog != null) {
                    printBattleLog.printBattleLog(unit, target);
                }

                if (!hasAliveUnits(playerArmy) || !hasAliveUnits(computerArmy)) {
                    break;
                }
            }
        }
    }

    private void addAliveUnits(Army army, List<Unit> list) {
        if (army != null && army.getUnits() != null) {
            for (Unit u : army.getUnits()) {
                if (u != null && u.isAlive()) {
                    list.add(u);
                }
            }
        }
    }

    private boolean hasAliveUnits(Army army) {
        if (army == null || army.getUnits() == null) {
            return false;
        }
        for (Unit u : army.getUnits()) {
            if (u != null && u.isAlive()) {
                return true;
            }
        }
        return false;
    }
}
