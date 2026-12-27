package com.sharekori.repository;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class FeedRepository {

	private static final String VISIBLE_ROWS = """
			FROM (
				SELECT id AS item_id, 0 AS item_kind, created_at, uploader_id AS author_id
				FROM resources WHERE status = 'ACTIVE'
				UNION ALL
				SELECT id AS item_id, 1 AS item_kind, created_at, requester_id AS author_id
				FROM note_requests WHERE status = 'OPEN'
			) feed
			WHERE :connectionsOnly = false OR author_id = :viewerId OR EXISTS (
				SELECT 1 FROM connections c
				WHERE c.status = 'ACCEPTED' AND (
					(c.requester_id = :viewerId AND c.addressee_id = author_id)
					OR (c.addressee_id = :viewerId AND c.requester_id = author_id)
				)
			)
			""";

	private final JdbcClient jdbc;

	public FeedRepository(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	public List<ItemKey> findPage(long viewerId, boolean connectionsOnly, int size, long offset) {
		return jdbc.sql("SELECT item_id, item_kind " + VISIBLE_ROWS + """
						ORDER BY created_at DESC, item_kind ASC, item_id DESC
						LIMIT :size OFFSET :offset
						""")
				.param("viewerId", viewerId)
				.param("connectionsOnly", connectionsOnly)
				.param("size", size)
				.param("offset", offset)
				.query((row, index) -> new ItemKey(row.getLong("item_id"), row.getInt("item_kind") == 0))
				.list();
	}

	public long count(long viewerId, boolean connectionsOnly) {
		return jdbc.sql("SELECT COUNT(*) " + VISIBLE_ROWS)
				.param("viewerId", viewerId)
				.param("connectionsOnly", connectionsOnly)
				.query(Long.class)
				.single();
	}

	public record ItemKey(long id, boolean resource) {}
}
