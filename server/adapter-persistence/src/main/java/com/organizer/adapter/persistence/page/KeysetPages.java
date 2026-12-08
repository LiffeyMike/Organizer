package com.organizer.adapter.persistence.page;

import com.organizer.coreconfig.page.Page;
import com.organizer.coreconfig.page.PageQuery;
import java.util.List;
import java.util.function.Function;

public final class KeysetPages {

  private KeysetPages() {}

  public static boolean hasCursor(PageQuery query) {
    return query.afterSortKey() != null;
  }

  public static int fetchLimit(PageQuery query) {
    return query.limit() + 1;
  }

  public static <E, D> Page<D> toPage(List<E> rows, PageQuery query, Function<E, D> toDomain) {
    boolean hasMore = rows.size() > query.limit();
    List<D> items =
        (hasMore ? rows.subList(0, query.limit()) : rows).stream().map(toDomain).toList();

    if (query.backward()) {
      return new Page<>(items.reversed(), hasCursor(query), hasMore);
    } else {
      return new Page<>(items, hasMore, hasCursor(query));
    }
  }
}
