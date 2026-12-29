package dev.timezone.widget;

import android.icu.text.TimeZoneNames;
import android.icu.util.TimeZone;

import java.text.Collator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Города и часовые пояса: русские названия берутся из данных самого Android. */
final class Zones {
    static final String BUENOS_AIRES = "America/Argentina/Buenos_Aires";
    static final String MOSCOW = "Europe/Moscow";
    private static final Locale RU = new Locale("ru");

    static final class Item {
        final String zone;
        final String city;
        final String label;

        Item(String zone) {
            this.zone = zone;
            this.city = city(zone);
            this.label = label(zone);
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private Zones() {}

    /** Рисунок для фона или 0, если для города его нет. */
    static int picture(String zone) {
        // У Буэнос-Айреса два имени: в базе поясов и в списке Android.
        if (BUENOS_AIRES.equals(zone) || "America/Buenos_Aires".equals(zone)) return R.drawable.bg_buenos_aires;
        if (MOSCOW.equals(zone)) return R.drawable.bg_moscow;
        return 0;
    }

    static String city(String zone) {
        String canonical = TimeZone.getCanonicalID(zone);
        String name = TimeZoneNames.getInstance(RU).getExemplarLocationName(canonical == null ? zone : canonical);
        return name != null ? name : zone.substring(zone.lastIndexOf('/') + 1).replace('_', ' ');
    }

    /** «Москва, UTC+3» — смещение на сегодня, с учётом летнего времени. */
    static String label(String zone) {
        int min = java.util.TimeZone.getTimeZone(zone).getOffset(System.currentTimeMillis()) / 60_000;
        int abs = Math.abs(min);
        String offset = min == 0 ? "UTC" : "UTC" + (min < 0 ? "−" : "+") + abs / 60
                + (abs % 60 == 0 ? "" : String.format(Locale.ROOT, ":%02d", abs % 60));
        return city(zone) + ", " + offset;
    }

    static List<Item> all() {
        List<Item> out = new ArrayList<>();
        for (String id : TimeZone.getAvailableIDs(TimeZone.SystemTimeZoneType.CANONICAL_LOCATION, null, null)) {
            out.add(new Item(id));
        }
        Collator order = Collator.getInstance(RU);
        out.sort((a, b) -> order.compare(a.city, b.city));
        return out;
    }

    static List<Item> filter(List<Item> items, String query) {
        String q = normalize(query);
        List<Item> out = new ArrayList<>();
        for (Item i : items) {
            if (normalize(i.city).contains(q) || normalize(i.zone).contains(q)) out.add(i);
        }
        return out;
    }

    /** Поиск не различает регистр, ё/е, дефис, пробел и подчёркивание. */
    private static String normalize(String s) {
        return s.trim().toLowerCase(RU).replace('ё', 'е').replace('-', ' ').replace('_', ' ');
    }
}
