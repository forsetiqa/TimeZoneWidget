package dev.timezone.widget;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Что показать в виджете и когда обновиться. Чистая логика без Android. */
final class Agenda {
    /** За сколько до начала появляется строка о созвоне. */
    static final long LEAD_MS = 2L * 60 * 60 * 1000;

    static final class Call {
        final long begin;
        final String title;

        Call(long begin, String title) {
            this.begin = begin;
            this.title = title == null ? "" : title.trim();
        }
    }

    /** Ближайший созвон в пределах двух часов или null. */
    final Call next;
    /** Сколько ещё других созвонов начинается в ту же минуту. */
    final int more;
    /** Когда содержимое изменится само (строка появится или созвон начнётся), -1 — не изменится. */
    final long changeAt;

    private Agenda(Call next, int more, long changeAt) {
        this.next = next;
        this.more = more;
        this.changeAt = changeAt;
    }

    static Agenda of(List<Call> calls, long now) {
        Call next = null;
        long changeAt = Long.MAX_VALUE;
        for (Call c : calls) {
            if (c.begin <= now) continue;
            long appears = c.begin - LEAD_MS;
            changeAt = Math.min(changeAt, appears > now ? appears : c.begin);
            if (appears <= now && (next == null || c.begin < next.begin)) next = c;
        }
        int more = 0;
        if (next != null) {
            // Одна встреча может прийти на обе почты — одинаковые названия считаем одним созвоном.
            Set<String> titles = new HashSet<>();
            for (Call c : calls) if (c.begin == next.begin) titles.add(c.title);
            more = titles.size() - 1;
        }
        return new Agenda(next, more, changeAt == Long.MAX_VALUE ? -1 : changeAt);
    }

    static Agenda empty() {
        return of(new ArrayList<>(), 0);
    }
}
