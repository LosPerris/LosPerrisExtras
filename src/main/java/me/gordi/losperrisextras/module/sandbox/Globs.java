package me.gordi.losperrisextras.module.sandbox;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.regex.Pattern;

/** Patrones simples con {@code *} (sin distinguir mayúsculas): {@code *BACKPACK*}, {@code create:*}. */
final class Globs {

    private Globs() {
    }

    static List<Pattern> compile(Collection<String> globs) {
        List<Pattern> out = new ArrayList<>();
        for (String g : globs) {
            if (g == null || g.isBlank()) continue;
            StringBuilder regex = new StringBuilder();
            String[] parts = g.trim().split("\\*", -1);
            for (int i = 0; i < parts.length; i++) {
                if (i > 0) regex.append(".*");
                if (!parts[i].isEmpty()) regex.append(Pattern.quote(parts[i]));
            }
            out.add(Pattern.compile(regex.toString(), Pattern.CASE_INSENSITIVE));
        }
        return out;
    }

    /** true si algún patrón encaja con alguno de los textos. */
    static boolean any(List<Pattern> patterns, String... candidates) {
        for (Pattern p : patterns) {
            for (String c : candidates) {
                if (c != null && p.matcher(c).matches()) return true;
            }
        }
        return false;
    }
}
