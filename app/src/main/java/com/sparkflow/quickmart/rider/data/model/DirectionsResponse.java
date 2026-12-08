package com.sparkflow.quickmart.rider.data.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class DirectionsResponse {
    @SerializedName("routes") private List<Route> routes;
    @SerializedName("status") private String status;

    public List<Route> getRoutes() { return routes; }
    public String      getStatus() { return status; }

    public static class Route {
        @SerializedName("legs")              private List<Leg> legs;
        @SerializedName("overview_polyline") private OverviewPolyline overviewPolyline;

        public List<Leg>        getLeg()              { return legs; }
        public OverviewPolyline getOverviewPolyline() { return overviewPolyline; }
    }

    public static class Leg {
        @SerializedName("distance") private TextValue distance;
        @SerializedName("duration") private TextValue duration;

        public TextValue getDistance() { return distance; }
        public TextValue getDuration() { return duration; }
    }

    public static class TextValue {
        @SerializedName("text")  private String text;
        @SerializedName("value") private long value;

        public String getText()  { return text; }
        public long   getValue() { return value; }
    }

    public static class OverviewPolyline {
        @SerializedName("points") private String points;
        public String getPoints() { return points; }
    }

    // Helper method
    public String getPolylinePoints() {
        if (routes != null && !routes.isEmpty() && routes.get(0).getOverviewPolyline() != null) {
            return routes.get(0).getOverviewPolyline().getPoints();
        }
        return null;
    }

    public String getDurationText() {
        try {
            return routes.get(0).getLeg().get(0).getDuration().getText();
        } catch (Exception e) { return ""; }
    }

    public String getDistanceText() {
        try {
            return routes.get(0).getLeg().get(0).getDistance().getText();
        } catch (Exception e) { return ""; }
    }
}
