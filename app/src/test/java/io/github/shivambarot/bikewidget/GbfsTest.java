package io.github.shivambarot.bikewidget;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import org.json.JSONException;
import org.junit.Test;

import java.util.List;
import java.util.Map;

public class GbfsTest {
    @Test
    public void findsFeedInVersion1And2ByLanguage() throws Exception {
        String french = "{'data':{'fr':{'feeds':[{'name':'station_status','url':'https://x/fr'}]}}}";
        assertEquals("https://x/fr", Gbfs.feedUrl(french, "station_status"));
        String both = "{'data':{'fr':{'feeds':[]},'en':{'feeds':[{'name':'station_status','url':'https://x/en'}]}}}";
        assertEquals("https://x/en", Gbfs.feedUrl(both, "station_status"));
    }

    @Test
    public void findsFeedInVersion3() throws Exception {
        assertEquals("https://x", Gbfs.feedUrl("{'data':{'feeds':[{'name':'station_status','url':'https://x'}]}}", "station_status"));
    }

    @Test
    public void missingFeedIsAnError() {
        assertThrows(JSONException.class, () -> Gbfs.feedUrl("{'data':{'en':{'feeds':[]}}}", "station_status"));
    }

    @Test
    public void readsNamesFromAllVersionsAndSorts() throws Exception {
        List<Gbfs.Station> s = Gbfs.stations("{'data':{'stations':["
                + "{'station_id':'2','name':'Union  Station '},"
                + "{'station_id':'1','name':[{'language':'fr','text':'Mairie'},{'language':'en','text':'City Hall'}]}]}}");
        assertEquals("City Hall", s.get(0).name);
        assertEquals("Union Station", s.get(1).name);
    }

    @Test
    public void readsCountsFromAllVersions() throws Exception {
        Map<String, Gbfs.Count> c = Gbfs.counts("{'data':{'stations':["
                + "{'station_id':'v1','num_bikes_available':6,'num_docks_available':7,'is_renting':1,'is_returning':1},"
                + "{'station_id':'v3','num_vehicles_available':3,'num_docks_available':4,'is_renting':true,'is_returning':true},"
                + "{'station_id':'closed1','num_bikes_available':6,'num_docks_available':7,'is_renting':0,'is_returning':0},"
                + "{'station_id':'closed2','num_bikes_available':6,'num_docks_available':7,'is_renting':false,'is_returning':false},"
                + "{'station_id':'nodocks','num_bikes_available':6}]}}");
        check(c.get("v1"), 6, 7);
        check(c.get("v3"), 3, 4);
        check(c.get("closed1"), 0, 0);
        check(c.get("closed2"), 0, 0);
        check(c.get("nodocks"), 6, Gbfs.Count.UNKNOWN);
    }

    @Test
    public void searchIgnoresCaseAndAccents() {
        assertEquals("metro cote-des-neiges", Gbfs.searchKey(" Métro Côte-des-Neiges "));
    }

    private static void check(Gbfs.Count count, int bikes, int docks) {
        assertEquals(bikes, count.bikes);
        assertEquals(docks, count.docks);
    }
}
