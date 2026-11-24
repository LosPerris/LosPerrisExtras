package me.gordi.losperrisextras;

/** Enlaces del addon. Las plantillas usan {@code {{DOCS_URL}}}. Addon links. */
public final class ExtrasLinks {

    public static final String DOCS = "https://github.com/LosPerris/LosPerrisExtras/blob/main/docs";
    public static final String DOCS_TOKEN = "{{DOCS_URL}}";

    private ExtrasLinks() {
    }

    public static String guide(String lang) {
        return DOCS + ("es".equals(lang) ? "/es/GUIA.md" : "/en/GUIDE.md");
    }

    public static String fill(String template) {
        return template == null ? null : template.replace(DOCS_TOKEN, DOCS);
    }
}
