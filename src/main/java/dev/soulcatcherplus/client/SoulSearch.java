// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.client;

import dev.soulcatcherplus.data.SoulBalance;
import dev.soulcatcherplus.data.SummonRules;
import dev.soulcatcherplus.item.ForgottenSoulScroll;
import dev.soulcatcherplus.network.SoulNetwork.Row;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraftforge.fml.ModList;

/** Parsed once per edit. Evaluate every form against the same set of filters. */
final class SoulSearch {
    private static final Pattern TOKEN = Pattern.compile("@\"([^\"]*)\"?|\\S+");
    private final Map<String, String> modNames = new HashMap<>();
    private final List<Predicate<Row>> filters = new ArrayList<>();
    private final List<String> mods = new ArrayList<>();
    private boolean variants;
    private String phrase = "";

    void parse(String query) {
        filters.clear();
        mods.clear();
        variants = false;
        List<String> words = new ArrayList<>();
        Matcher matcher = TOKEN.matcher(query);
        while (matcher.find()) {
            String token = matcher.group();
            if (token.startsWith("@")) {
                mods.add(matcher.group(1) == null ? token.substring(1) : matcher.group(1));
            } else if (token.equals("#variants")) {
                variants = true;
            } else if (token.startsWith("#")) {
                filters.add(tag(token));
            } else {
                words.add(token);
            }
        }
        phrase = String.join(" ", words);
    }

    private static Predicate<Row> tag(String token) {
        switch (token) {
            case "#boss": return row -> SoulBalance.isBossSoul(row.maxHealth());
            case "#forgotten": return row -> ForgottenSoulScroll.contains(row.entityType());
            case "#favorite": return Row::favorite;
            case "#active": return Row::active;
            case "#ready": return row -> row.status() == SummonRules.Status.READY;
            case "#cooldown":
                return row -> row.status() == SummonRules.Status.RECOVERING;
            case "#aggressive": return row -> "AGGRESSIVE".equals(row.command());
            case "#guard": return row -> "GUARD".equals(row.command());
            case "#follow": return row -> "FOLLOW".equals(row.command());
            case "#wait": return row -> "WAIT".equals(row.command());
            default: return row -> false;
        }
    }

    private static String modName(String id) {
        return ModList.get().getModContainerById(id)
            .map(mod -> mod.getModInfo().getDisplayName().toLowerCase(Locale.ROOT)).orElse(id);
    }

    boolean matchesGroup(String type, int forms) {
        if (variants && forms < 2) return false;
        if (mods.isEmpty()) return true;
        int colon = type.indexOf(':');
        String id = colon < 0 ? "minecraft" : type.substring(0, colon);
        for (String mod : mods) {
            if (!id.contains(mod) && !modNames.computeIfAbsent(id, SoulSearch::modName).contains(mod)) return false;
        }
        return true;
    }

    Predicate<Row> matchingForms(String type, String species) {
        boolean speciesMatch = phrase.isEmpty() || type.contains(phrase) || species.toLowerCase(Locale.ROOT).contains(phrase);
        return row -> {
            for (Predicate<Row> filter : filters) if (!filter.test(row)) return false;
            return speciesMatch || row.displayName().toLowerCase(Locale.ROOT).contains(phrase);
        };
    }
}
