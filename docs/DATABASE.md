# Database & Offline Persistence

`AniBasicDatabase` (Room v5, schema exported to `app/schemas/`) provides offline-first persistence across 19 tables:

- `anime` - Unified anime metadata with AniList, MAL, Kitsu, and resolved IMDb (`imdb_id`, `MIGRATION_2_3`) external IDs; `extras_json` (`MIGRATION_3_4`, default `'{}'`) caches provider extras for the details screen (relations, characters + voice actors, staff, studios, trailer, source, external links).
- `library_entries` - Personal tracking state, progress, rating, dates, notes, and `dirtyProviders`.
- `episode_progress` - Per-episode watch timestamps.
- `favourites` - Favourite anime IDs.
- `user_preferences` - Default providers, conflict policy, theme mode, artwork quality toggle, `show_trailers` (`MIGRATION_3_4`, default 1 = on).
- `connected_accounts` - Non-secret account metadata (tokens are stored separately in `EncryptedTokenVault`).
- `sync_history` - Audit log of sync runs and counts.
- `cached_artwork` - Resolved poster, banner, and alternative artwork selections.
- `sync_baselines` - Three-way sync fingerprints per provider & anime.
- `sync_conflicts` - Unresolved and resolved sync conflicts (`MIGRATION_1_2`).
- `library_tombstones` - Local deletion markers pending remote sync.

## Phase 3 additions (v4 -> v5, `MIGRATION_4_5`)

`MIGRATION_4_5` only creates the eight tables below; it does not alter or drop existing tables or rows.

- `collections` - Custom collections: `id`, `name`, `description`, optional `cover_image_url`, `accent_color`, `is_public` (local flag only), `created_at`, `updated_at`, `sort_order`.
- `collection_items` - Ordered membership: `collection_id`, `anime_id`, `position`, `added_at`, `snapshot_json`. Composite primary key on `(collection_id, anime_id)` prevents duplicates; foreign key to `collections(id)` with `ON DELETE CASCADE`; index on `anime_id`. Deleting a collection never touches `anime`, `library_entries`, `episode_progress` or `favourites`.
- `recommendation_feedback` - Per-title Like / Dislike / Hide feedback (`anime_id` key, `anime_key`, `action`, `updated_at`).
- `recommendation_cache` - Serialized pick list per provider key (`cache_key`, `payload_json`, `updated_at`). Used only as an offline/fallback pick source; cached picks are re-filtered against the current library and feedback.
- `schedule_cache` - Last verified airing schedule per anime (`anime_id`, `payload_json`, `fetched_at`, `status` = `OK` / `EMPTY` / `UNAVAILABLE`).
- `profile_customization` - Single-row local profile (`id` = 1): display name, bio, avatar/banner URLs, favourite anime ids and genres, favourite character/studio, accent colour, theme preference, `is_public`, `show_stats`, `show_collections`, `updated_at`.
- `notification_preferences` - Single-row notification settings (`id` = 1): master switch, six category switches, reminder lead minutes, frequency hours, quiet-hours fields, selected-only flag and selected anime ids, `updated_at`.
- `notification_log` - Delivery/dedupe audit (`dedupe_key` primary key, `anime_id`, `type`, `scheduled_for`, `created_at`). Repeated worker runs skip keys already present; entries older than 21 days are pruned.

Schema snapshots `3.json`, `4.json` and `5.json` are exported under `app/schemas/app.anibasic.android.data.local.AniBasicDatabase/`; v5 contains all 19 tables. Migration path: `MIGRATION_1_2`, `MIGRATION_2_3`, `MIGRATION_3_4`, `MIGRATION_4_5`.
