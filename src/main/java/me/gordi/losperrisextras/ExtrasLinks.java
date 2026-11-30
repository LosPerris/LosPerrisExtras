package me.gordi.losperrisextras;

/**
 * Enlaces canónicos del addon. Misma org/repos que el núcleo:
 * {@code LosPerris/LosPerrisExtras} y {@code LosPerris/LosPerrisStatsAPI}.
 */
public final class ExtrasLinks {

    public static final String SITE = "https://losperris.site";

    public static final String REPO = "https://github.com/LosPerris/LosPerrisExtras";
    public static final String DOCS = REPO + "/blob/main/docs";
    public static final String RELEASES = REPO + "/releases/latest";

    public static final String CORE_REPO = "https://github.com/LosPerris/LosPerrisStatsAPI";
    public static final String CORE_DOCS = CORE_REPO + "/blob/main/docs";
    public static final String CORE_RELEASES = CORE_REPO + "/releases/latest";

    public static final String DOCS_TOKEN = "{{DOCS_URL}}";

    private ExtrasLinks() {
    }

    public static String guide(String lang) {
        return guide(lang, null);
    }

    public static String guide(String lang, String anchor) {
        String base = DOCS + ("es".equals(lang) ? "/es/GUIA.md" : "/en/GUIDE.md");
        return anchor == null || anchor.isEmpty() ? base : base + "#" + anchor;
    }

    public static String coreGuide(String lang, String anchor) {
        String base = CORE_DOCS + ("es".equals(lang) ? "/es/GUIA.md" : "/en/GUIDE.md");
        return anchor == null || anchor.isEmpty() ? base : base + "#" + anchor;
    }

    public static String fill(String template) {
        return template == null ? null : template.replace(DOCS_TOKEN, DOCS);
    }
}
