package ro.infotelserv.website.quote;

/** What the customer needs. The website sends these names (infotel-serv-website/src/data/site.ts). */
public enum ServiceType {
    AUTOMATIC_GATE("Poartă automată"),
    GARAGE_DOOR("Ușă de garaj"),
    BARRIER_PARKING("Parcare cu barieră"),
    VIDEO_SURVEILLANCE("Supraveghere video"),
    INTERCOM_ACCESS("Interfon și acces"),
    NETWORK("Rețea");

    private final String label;

    ServiceType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
