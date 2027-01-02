package io.github.shivambarot.bikewidget;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The bike share systems people can choose from. To add one, add an entry to ALL: any system that
 * publishes GBFS (https://gbfs.org) without an API key should work.
 */
final class City {
    static final City TORONTO = new City("Toronto", "Bike Share Toronto · about 13 KB per update",
            "https://tor.publicbikesystem.net/ube/gbfs/v1/",
            "https://tor.publicbikesystem.net/ube/gbfs/v1/en/station_status",
            new Gbfs.Station("7033", "Union Station"),
            new Gbfs.Station("7202", "City Hall"),
            new Gbfs.Station("8026", "Ferry Terminal"));

    private static final City MONTREAL = new City("Montréal", "BIXI · about 70 KB per update, more in summer",
            "https://gbfs.velobixi.com/gbfs/gbfs.json",
            "https://gbfs.velobixi.com/gbfs/en/station_status.json",
            new Gbfs.Station("25", "Place Jacques-Cartier"),
            new Gbfs.Station("306", "Marché Atwater"),
            new Gbfs.Station("1149", "Parc du Mont-Royal"));

    private static final City NEW_YORK = new City("New York", "Citi Bike · about 1 MB per update",
            "https://gbfs.lyft.com/gbfs/2.3/bkn/gbfs.json",
            "https://gbfs.lyft.com/gbfs/2.3/bkn/en/station_status.json",
            new Gbfs.Station("66dc9068-0aca-11e7-82f6-3863bb44ef7c", "Central Park South"),
            new Gbfs.Station("2c366f4b-8319-41bf-ab8e-2fba3a952feb", "Bryant Park"),
            new Gbfs.Station("66dd5960-0aca-11e7-82f6-3863bb44ef7c", "City Hall"));

    static final List<City> ALL = Arrays.asList(TORONTO, MONTREAL, NEW_YORK);

    final String name;
    final String details;
    /** Address of the system's main GBFS file. */
    final String system;
    /** Address of its live counts. */
    final String status;
    /** Well-known stations to start with. */
    final List<Gbfs.Station> examples;

    private City(String name, String details, String system, String status, Gbfs.Station... examples) {
        this.name = name;
        this.details = details;
        this.system = system;
        this.status = status;
        this.examples = new ArrayList<>(Arrays.asList(examples));
    }

    /** The choices for a widget. Version 1.1 allowed any address, so one saved then is kept as an extra choice. */
    static List<City> choicesFor(WidgetConfig config, String otherName) {
        List<City> choices = new ArrayList<>(ALL);
        for (City city : ALL) if (city.system.equals(config.system)) return choices;
        choices.add(new City(otherName, config.system, config.system, config.status));
        return choices;
    }
}
