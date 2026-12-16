package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.SimulateBattle;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;

public class SimulateBattleImpl implements SimulateBattle {
    // Игра находит это поле по имени и устанавливает свой журнал.
    private PrintBattleLog printBattleLog = (attacker, target) -> {};

    public SimulateBattleImpl() {
    }

    SimulateBattleImpl(PrintBattleLog log) {
        this.printBattleLog = log;
    }

    @Override
    public void simulate(Army playerArmy, Army computerArmy) throws InterruptedException {
        Set<Unit> player = livingUnits(playerArmy);
        Set<Unit> computer = livingUnits(computerArmy);

        while (!player.isEmpty() && !computer.isEmpty()) {
            Queue<Unit> playerTurns = turnOrder(player);
            Queue<Unit> computerTurns = turnOrder(computer);
            int count = player.size() + computer.size();
            long before = health(player) + health(computer);

            while (!playerTurns.isEmpty() || !computerTurns.isEmpty()) {
                takeTurn(playerTurns, player, computer);
                if (player.isEmpty() || computer.isEmpty()) {
                    return;
                }
                takeTurn(computerTurns, computer, player);
                if (player.isEmpty() || computer.isEmpty()) {
                    return;
                }
            }
            // При взаимной блокировке дальнейшие раунды будут повторяться.
            if (player.size() + computer.size() == count && health(player) + health(computer) == before) {
                return;
            }
        }
    }

    private Set<Unit> livingUnits(Army army) {
        Set<Unit> living = new LinkedHashSet<>();
        for (Unit unit : army.getUnits()) {
            if (unit.isAlive()) {
                living.add(unit);
            }
        }
        return living;
    }

    private Queue<Unit> turnOrder(Set<Unit> living) {
        List<Unit> order = new ArrayList<>(living);
        order.sort(Comparator.comparingInt(Unit::getBaseAttack).reversed());
        return new ArrayDeque<>(order);
    }

    private void takeTurn(Queue<Unit> turns, Set<Unit> allies, Set<Unit> enemies)
            throws InterruptedException {
        while (!turns.isEmpty()) {
            Unit attacker = turns.remove();
            if (!attacker.isAlive()) {
                continue;
            }

            Unit target = attacker.getProgram().attack();
            printBattleLog.printBattleLog(attacker, target);
            if (target != null && !target.isAlive()) {
                enemies.remove(target);
            }
            if (!attacker.isAlive()) {
                allies.remove(attacker);
            }
            return;
        }
    }

    private long health(Set<Unit> living) {
        return living.stream().mapToLong(Unit::getHealth).sum();
    }
}
