package dev.omatheusmesmo.maven.notifications;

import java.util.List;

final class Lists {

    private Lists() {
    }

    static <T> T last(List<T> list) {
        return list.get(list.size() - 1);
    }
}
