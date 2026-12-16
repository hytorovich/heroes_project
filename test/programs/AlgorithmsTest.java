package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.Program;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

public class AlgorithmsTest {
    public static void main(String[] args) throws InterruptedException {
        checkPreset();
        checkTargets();
        checkPath();
        checkTurns();
        checkDeaths();
        checkLoad();
        System.out.println("All tests passed");
    }

    private static void checkPreset() {
        GeneratePresetImpl generator = new GeneratePresetImpl();
        List<Unit> catalog = List.of(unit("Knight", 30, 5, 50), unit("Swordsman", 20, 4, 40),
                unit("Pikeman", 15, 3, 30), unit("Archer", 10, 2, 20));
        for (int budget = 0; budget <= 1600; budget++) {
            Army army = generator.generate(catalog, budget);
            int total = 0;
            Map<String, Integer> counts = new HashMap<>();
            Set<String> cells = new HashSet<>();
            Set<String> names = new HashSet<>();
            for (Unit u : army.getUnits()) {
                int x = u.getxCoordinate();
                int y = u.getyCoordinate();
                check(x >= 0 && x < 3 && y >= 0 && y < 21, "position");
                check(cells.add(x + "," + y) && names.add(u.getName()), "duplicate");
                check(counts.merge(u.getUnitType(), 1, Integer::sum) <= 11, "type limit");
                total += u.getCost();
            }
            check(total <= budget && total == army.getPoints(), "budget");
            if (budget == 1500) {
                check(total == 1500 && counts.equals(Map.of("Knight", 11, "Archer", 11,
                        "Pikeman", 11, "Swordsman", 10)), "standard preset");
            }
        }
        Unit strong = unit("A", 10, 6, 10);
        Unit sturdy = unit("B", 50, 5, 10);
        Army first = generator.generate(List.of(sturdy, strong), 10);
        check(first.getUnits().get(0).getUnitType().equals("A"), "attack priority");
        check(generator.generate(List.of(), 10).getUnits().isEmpty(), "empty catalog");
    }

    private static void checkTargets() {
        SuitableForAttackUnitsFinderImpl finder = new SuitableForAttackUnitsFinderImpl();
        for (boolean left : List.of(true, false)) {
            int x = left ? 0 : 26;
            int direction = left ? 1 : -1;
            Unit back = at(x, 2);
            Unit cover = at(x + direction, 2);
            Unit front = at(x + 2 * direction, 2);
            Unit other = at(x, 3);
            var rows = List.of(List.of(back, other), List.of(cover), List.of(front));
            check(finder.getSuitableUnits(rows, left).equals(List.of(other, front)), "cover");
            cover.setAlive(false);
            check(finder.getSuitableUnits(rows, left).equals(List.of(back, other, front)), "gap");
        }
        check(finder.getSuitableUnits(List.of(), false).isEmpty(), "no enemies");
    }

    private static void checkPath() {
        UnitTargetPathFinderImpl finder = new UnitTargetPathFinderImpl();
        Unit a = at(0, 0);
        Unit b = at(4, 0);
        check(finder.getTargetPath(a, a, List.of(a)).size() == 1, "same cell");
        check(finder.getTargetPath(a, at(3, 3), List.of()).size() == 4, "diagonal");
        List<Unit> units = new ArrayList<>(List.of(a, b));
        for (int y = 0; y < 21; y++) {
            units.add(at(2, y));
        }
        check(finder.getTargetPath(a, b, units).isEmpty(), "closed wall");
        units.get(units.size() - 1).setAlive(false);
        List<Edge> path = finder.getTargetPath(a, b, units);
        check(path.size() == 41 && path.get(20).getY() == 20, "shortest detour");
        check(path.get(0).getX() == 0 && path.get(40).getX() == 4, "endpoints");
        for (int i = 1; i < path.size(); i++) {
            int dx = Math.abs(path.get(i).getX() - path.get(i - 1).getX());
            int dy = Math.abs(path.get(i).getY() - path.get(i - 1).getY());
            check(Math.max(dx, dy) == 1, "invalid step");
        }
    }

    private static void checkTurns() throws InterruptedException {
        Unit slow = unit("slow", 10, 1, 1);
        Unit fast = unit("fast", 10, 5, 1);
        Unit enemy = unit("enemy", 10, 2, 1);
        action(slow, () -> null);
        action(fast, () -> {
            enemy.setHealth(enemy.getHealth() - fast.getBaseAttack());
            enemy.setAlive(enemy.getHealth() > 0);
            return enemy;
        });
        action(enemy, () -> null);
        List<String> log = new ArrayList<>();
        SimulateBattleImpl game = new SimulateBattleImpl((u, t) -> {
            check(t == (u == fast ? enemy : null), "logged target");
            log.add(u.getName());
        });
        game.simulate(new Army(List.of(slow, fast)), new Army(List.of(enemy)));
        check(log.equals(List.of("fast", "enemy", "slow", "fast")), "two rounds");

        log.clear();

        enemy.setAlive(true);
        enemy.setHealth(10);
        game.simulate(new Army(List.of(slow)), new Army(List.of(enemy)));
        check(log.equals(List.of("slow", "enemy")), "no targets");
        log.clear();
        game.simulate(new Army(), new Army(List.of(enemy)));
        check(log.isEmpty(), "empty army");
    }

    private static void checkDeaths() throws InterruptedException {
        Unit a = unit("A", 10, 3, 1);
        Unit b = unit("B", 10, 4, 1);
        Unit c = unit("C", 10, 2, 1);
        action(a, () -> {
            b.setAlive(false);
            return b;
        });
        action(b, () -> { throw new AssertionError("dead unit took a turn"); });
        action(c, () -> {
            c.setAlive(false);
            a.setAlive(false);
            return a;
        });
        List<String> log = new ArrayList<>();
        SimulateBattleImpl game = new SimulateBattleImpl((u, t) -> log.add(u.getName()));
        game.simulate(new Army(List.of(a)), new Army(List.of(b, c)));
        check(log.equals(List.of("A", "C")) && !a.isAlive() && !c.isAlive(), "simultaneous deaths");
    }

    private static void checkLoad() throws InterruptedException {
        Army player = new Army();
        Army computer = new Army();
        for (int i = 0; i < 10_000; i++) {
            Unit a = unit("A" + i, 10, 1, 1);
            Unit b = unit("B" + i, 10, 1, 1);
            action(a, () -> {
                b.setAlive(false);
                return b;
            });
            action(b, () -> null);
            player.getUnits().add(a);
            computer.getUnits().add(b);
        }
        int[] turns = {0};
        new SimulateBattleImpl((u, t) -> turns[0]++).simulate(player, computer);
        check(turns[0] == 19_999, "large battle");
    }

    private static Unit unit(String name, int health, int attack, int cost) {
        String mode = name.equals("Archer") ? "Ranged combat" : "Close combat";
        return new Unit(name, name, health, attack, cost, mode, Map.of(), Map.of(), 0, 0);
    }

    private static Unit at(int x, int y) {
        Unit u = unit("Knight", 30, 5, 50);
        u.setxCoordinate(x);
        u.setyCoordinate(y);
        return u;
    }

    private static void action(Unit attacker, Supplier<Unit> attack) {
        attacker.setProgram(new Program(attacker, null, null, null) {
            @Override
            public Unit attack() {
                return attack.get();
            }
        });
    }

    private static void check(boolean condition, String reason) {
        if (!condition) {
            throw new AssertionError(reason);
        }
    }
}
