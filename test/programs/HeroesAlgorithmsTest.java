package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.Program;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HeroesAlgorithmsTest {

    private Unit createUnit(String name, String type, int health, int attack, int cost, int x, int y) {
        return new Unit(name, type, health, attack, cost, "melee", new HashMap<>(), new HashMap<>(), x, y);
    }

    // --- 1. ТЕСТЫ ГЕНЕРАЦИИ АРМИИ (GeneratePresetImpl) ---

    @Test
    void testGeneratePresetRespectsLimitsAndEfficiency() {
        GeneratePresetImpl generator = new GeneratePresetImpl();
        List<Unit> prototypes = List.of(
                createUnit("Archer", "Archer", 50, 20, 100, 0, 0),       // Атака/цена = 0.20
                createUnit("Swordsman", "Swordsman", 100, 15, 100, 0, 0), // Атака/цена = 0.15
                createUnit("Pikeman", "Pikeman", 80, 10, 100, 0, 0)       // Атака/цена = 0.10
        );

        Army army = generator.generate(prototypes, 1500);

        assertNotNull(army);
        assertEquals(1500, army.getPoints());
        assertEquals(15, army.getUnits().size());

        long archerCount = army.getUnits().stream()
                .filter(u -> u.getUnitType().equals("Archer"))
                .count();
        assertEquals(11, archerCount, "Должно быть выбрано ровно 11 самых эффективных юнитов");
    }

    @Test
    void testGeneratePresetTieBreakerByHealth() {
        GeneratePresetImpl generator = new GeneratePresetImpl();
        List<Unit> prototypes = List.of(
                createUnit("Weak", "Weak", 50, 10, 100, 0, 0),    // Атака/цена = 0.10, Здоровье/цена = 0.50
                createUnit("Tank", "Tank", 150, 10, 100, 0, 0)    // Атака/цена = 0.10, Здоровье/цена = 1.50
        );

        Army army = generator.generate(prototypes, 500);
        assertEquals(5, army.getUnits().size());
        assertTrue(army.getUnits().stream().allMatch(u -> u.getUnitType().equals("Tank")),
                "При равной атаке/цене приоритет должен отдаваться здоровью/цене");
    }

    // --- 2. ТЕСТЫ ОТБОРА ЦЕЛЕЙ (SuitableForAttackUnitsFinderImpl) ---

    @Test
    void testSuitableUnitsFinderStandardAndEdgeCases() {
        SuitableForAttackUnitsFinderImpl finder = new SuitableForAttackUnitsFinderImpl();

        Unit u1 = createUnit("U1", "Swordsman", 100, 10, 50, 0, 1);
        Unit u2 = createUnit("U2", "Archer", 50, 20, 50, 0, 2);
        List<List<Unit>> unitsByRow = List.of(List.of(u1, u2), new ArrayList<>(), new ArrayList<>());

        // Левая армия (компьютер): не закрыт слева (y - 1) -> подходит только U1 (y=1)
        List<Unit> leftTargets = finder.getSuitableUnits(unitsByRow, true);
        assertEquals(1, leftTargets.size());
        assertEquals("U1", leftTargets.get(0).getName());

        // Правая армия (игрок): не закрыт справа (y + 1) -> подходит только U2 (y=2)
        List<Unit> rightTargets = finder.getSuitableUnits(unitsByRow, false);
        assertEquals(1, rightTargets.size());
        assertEquals("U2", rightTargets.get(0).getName());

        // Граничный случай: все ряды пустые или юниты мертвы
        u1.setAlive(false);
        u2.setAlive(false);
        assertTrue(finder.getSuitableUnits(unitsByRow, true).isEmpty(),
                "Если живых целей нет, должен возвращаться пустой список");
    }

    // --- 3. ТЕСТЫ ПОИСКА ПУТИ (UnitTargetPathFinderImpl) ---

    @Test
    void testPathFinderWithObstacleAndBlockedTarget() {
        UnitTargetPathFinderImpl pathFinder = new UnitTargetPathFinderImpl();

        Unit attacker = createUnit("Attacker", "Knight", 100, 20, 100, 1, 1);
        Unit target = createUnit("Target", "Archer", 50, 15, 100, 3, 1);
        Unit obstacle = createUnit("Obstacle", "Pikeman", 100, 10, 50, 2, 1);

        List<Edge> path = pathFinder.getTargetPath(attacker, target, List.of(attacker, target, obstacle));

        assertEquals(3, path.size(), "Ожидается обход препятствия по диагонали за 3 точки");
        assertEquals(1, path.get(0).getX());
        assertEquals(3, path.get(path.size() - 1).getX());

        // Граничный случай: цель полностью окружена препятствиями -> путь невозможен
        List<Unit> walledList = new ArrayList<>(List.of(attacker, target));
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx != 0 || dy != 0) {
                    walledList.add(createUnit("Wall", "Pikeman", 100, 10, 50, 3 + dx, 1 + dy));
                }
            }
        }
        List<Edge> noPath = pathFinder.getTargetPath(attacker, target, walledList);
        assertTrue(noPath.isEmpty(), "Если цель полностью заблокирована, должен возвращаться пустой список");
    }

    // --- 4. ТЕСТЫ СИМУЛЯЦИИ БОЯ И НАГРУЗКИ (SimulateBattleImpl) ---

    @Test
    void testSimulateBattleTurnOrderAndDeathRemoval() throws Exception {
        SimulateBattleImpl simulator = new SimulateBattleImpl();
        List<String> battleLogs = new ArrayList<>();

        Field logField = SimulateBattleImpl.class.getDeclaredField("printBattleLog");
        logField.setAccessible(true);
        logField.set(simulator, (PrintBattleLog) (attacker, target) ->
                battleLogs.add(attacker.getName() + " -> " + (target != null ? target.getName() : "none"))
        );

        Unit playerUnit = createUnit("PlayerKnight", "Knight", 100, 50, 100, 25, 10);
        Unit compUnit = createUnit("CompArcher", "Archer", 40, 30, 100, 1, 10);

        Army playerArmy = new Army(List.of(playerUnit));
        Army computerArmy = new Army(List.of(compUnit));

        playerUnit.setProgram(new Program(playerUnit, playerArmy, computerArmy, null) {
            @Override
            public Unit attack() {
                compUnit.setAlive(false);
                return compUnit;
            }
        });
        compUnit.setProgram(new Program(compUnit, computerArmy, playerArmy, null) {
            @Override
            public Unit attack() {
                return playerUnit;
            }
        });

        simulator.simulate(playerArmy, computerArmy);

        assertFalse(compUnit.isAlive());
        assertEquals(1, battleLogs.size(), "Погибший юнит не должен делать ход");
    }

    @Test
    void testSimulateBattleHighLoadPerformance() throws Exception {
        SimulateBattleImpl simulator = new SimulateBattleImpl();
        List<Unit> playerUnits = new ArrayList<>();
        List<Unit> compUnits = new ArrayList<>();

        Army playerArmy = new Army(playerUnits);
        Army computerArmy = new Army(compUnits);

        // Создаём 1000 юнитов (по 500 в каждой армии)
        for (int i = 0; i < 500; i++) {
            Unit pUnit = createUnit("P" + i, "Knight", 100, 10 + (i % 20), 100, 25, i % 21);
            Unit cUnit = createUnit("C" + i, "Archer", 100, 10 + (i % 20), 100, 1, i % 21);

            pUnit.setProgram(new Program(pUnit, playerArmy, computerArmy, null) {
                @Override
                public Unit attack() {
                    for (Unit enemy : compUnits) {
                        if (enemy.isAlive()) {
                            enemy.setAlive(false);
                            return enemy;
                        }
                    }
                    return null;
                }
            });
            cUnit.setProgram(new Program(cUnit, computerArmy, playerArmy, null) {
                @Override
                public Unit attack() {
                    return null; // Проверка случая, когда цель не найдена (null)
                }
            });

            playerUnits.add(pUnit);
            compUnits.add(cUnit);
        }

        // Проверяем, что бой на 1000 юнитов выполняется быстрее 1 секунды
        assertTimeoutPreemptively(Duration.ofSeconds(1), () -> simulator.simulate(playerArmy, computerArmy));
    }
}
