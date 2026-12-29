-- Accept only the complete migration chain from before the V1 consolidation.
DO $$
BEGIN
    IF to_regclass('flyway_schema_history') IS NULL THEN
        RAISE EXCEPTION 'Cannot baseline an unknown non-empty database';
    END IF;

    IF (SELECT array_agg(checksum ORDER BY installed_rank) FROM flyway_schema_history)
            IS DISTINCT FROM ARRAY[2054919462, 548859122, 1933250466, 1256140475, 548246695, -1879216487, 1786022332, 101561409]
        OR EXISTS (SELECT 1 FROM flyway_schema_history WHERE NOT success OR version <> installed_rank::text)
    THEN
        RAISE EXCEPTION 'Unexpected migration history. Apply the previous release before upgrading.';
    END IF;
END;
$$;
