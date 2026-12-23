package ro.infotelserv.website.quote;

/** When the work should start. The website sends these names (infotel-serv-website/src/data/site.ts). */
public enum Timeline {
    ASAP("Cât mai repede"),
    WITHIN_3_MONTHS("În următoarele 3 luni"),
    LATER("Mai târziu"),
    EXPLORING("Doar se informează");

    private final String label;

    Timeline(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
