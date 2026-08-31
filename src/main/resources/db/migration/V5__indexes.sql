-- class_arms was missing a school_id index — findBySchoolIdAndSchoolClassNameAndName
-- (bulk student import) was filtering on it with no index to use.
create index idx_arms_school on class_arms (school_id);

-- The students directory (GET /api/students/search) filters by school_id and sorts by
-- full_name on every page — without this composite index, Postgres must scan and sort
-- the whole school's rows for every single page request.
create index idx_students_school_name on students (school_id, full_name);

-- Invoice generation looks up fee structures by (school_class_id, term_id) together;
-- previously only school_id was indexed, so this fell back to a sequential scan.
create index idx_fee_structures_class_term on fee_structures (school_class_id, term_id);
