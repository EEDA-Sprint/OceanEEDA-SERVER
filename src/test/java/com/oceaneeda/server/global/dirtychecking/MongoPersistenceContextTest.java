package com.oceaneeda.server.global.dirtychecking;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class MongoPersistenceContextTest {

    static class Item {
        public String name;
        Item() {}
        Item(String name) { this.name = name; }
    }

    private final MongoPersistenceContext context = new MongoPersistenceContext(new ObjectMapper());

    @Test
    void 스냅샷은_스레드마다_분리된다() throws InterruptedException {
        context.persist(new Item("main"));

        AtomicReference<List<Object>> seenByOtherThread = new AtomicReference<>();
        Thread other = new Thread(() -> {
            List<Object> seen = new ArrayList<>();
            context.getAllEntities().forEach(seen::add);
            seenByOtherThread.set(seen);
        });
        other.start();
        other.join();

        assertThat(seenByOtherThread.get()).isEmpty();
        assertThat(context.getAllEntities()).hasSize(1);
    }

    @Test
    void 변경된_엔티티만_dirty로_판단하고_clear하면_비워진다() {
        Item changed = new Item("before");
        Item untouched = new Item("same");
        context.persist(changed);
        context.persist(untouched);

        changed.name = "after";

        assertThat(context.isDirty(changed)).isTrue();
        assertThat(context.isDirty(untouched)).isFalse();

        context.clear();
        assertThat(context.getAllEntities()).isEmpty();
    }
}
