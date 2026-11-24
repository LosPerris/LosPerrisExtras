package me.gordi.losperrisextras.module.evolution;

import me.gordi.losperrisextras.module.quests.Objective;
import me.gordi.losperrisextras.module.quests.QuestDef;
import me.gordi.losperrisextras.module.quests.QuestMath;

import java.util.List;
import java.util.function.ToDoubleFunction;

/** Cálculos puros de la evolución (JUnit). Pure rank and progress math. */
public final class EvolutionMath {

    private EvolutionMath() {
    }

    /** Valor de cada requisito del rango (el de la estadística o el contador del evento). */
    public static double[] values(RankDef rank, ToDoubleFunction<Objective> value) {
        List<QuestDef.Goal> goals = rank.goals();
        double[] out = new double[goals.size()];
        for (int i = 0; i < out.length; i++) out[i] = Math.max(0, value.applyAsDouble(goals.get(i).objective()));
        return out;
    }

    /** true si cumple todos los requisitos del rango. */
    public static boolean met(RankDef rank, ToDoubleFunction<Objective> value) {
        return QuestMath.met(rank.goals(), values(rank, value));
    }

    /**
     * Hasta qué rango llega subiendo de uno en uno desde {@code current}: el siguiente cuenta solo si cumple todos
     * sus requisitos, así que nunca se salta uno. @return la posición final (igual a current si no sube)
     */
    public static int reachable(List<RankDef> ranks, int current, ToDoubleFunction<Objective> value) {
        int at = Math.max(0, current);
        while (at + 1 < ranks.size() && met(ranks.get(at + 1), value)) at++;
        return at;
    }

    /** Avance hacia el rango, 0..1: la media de sus requisitos (cada uno topado en 1). */
    public static double ratio(RankDef rank, double[] values) {
        return QuestMath.ratio(rank.goals(), values);
    }

    /** El rango siguiente o null si ya está en el último. */
    public static RankDef next(List<RankDef> ranks, int current) {
        return current + 1 < ranks.size() ? ranks.get(current + 1) : null;
    }
}
