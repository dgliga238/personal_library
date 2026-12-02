-- =====================================================================
-- PLS schema constraint tests. Runs in one transaction and ROLLS BACK,
-- so the database is left empty. Each check prints PASS or raises.
-- Run:  psql -d pls_db -v ON_ERROR_STOP=1 -f schema-tests.sql
-- =====================================================================
BEGIN;

-- Helper: run a statement that MUST fail with the given constraint name.
CREATE FUNCTION pg_temp.expect_fail(test_name TEXT, stmt TEXT, expected_constraint TEXT)
RETURNS VOID LANGUAGE plpgsql AS $$
DECLARE c TEXT;
BEGIN
    BEGIN
        EXECUTE stmt;
    EXCEPTION WHEN integrity_constraint_violation OR check_violation
                 OR unique_violation OR foreign_key_violation OR not_null_violation THEN
        GET STACKED DIAGNOSTICS c = CONSTRAINT_NAME;
        IF expected_constraint IS NULL OR c = expected_constraint THEN
            RAISE NOTICE 'PASS  %  (rejected by %)', test_name, coalesce(c, 'NOT NULL');
            RETURN;
        END IF;
        RAISE EXCEPTION 'FAIL  %: rejected by % but expected %', test_name, c, expected_constraint;
    END;
    RAISE EXCEPTION 'FAIL  %: statement was accepted but should be rejected', test_name;
END $$;

-- ---------- valid data (must all succeed) ----------
INSERT INTO users (id, username, email, password_hash) VALUES
  (1, 'alice', 'alice@example.com', '$2a$10$abcdefghijklmnopqrstuvabcdefghijklmnopqrstuvabcdefghi'),
  (2, 'bob',   'bob@example.com',   '$2a$10$abcdefghijklmnopqrstuvabcdefghijklmnopqrstuvabcdefghi');
INSERT INTO books (id, isbn, title, authors) VALUES
  (1, '9780132350884', 'Clean Code', 'Robert C. Martin'),
  (2, NULL, 'Notes Without ISBN', 'Someone'),
  (3, NULL, 'Another Without ISBN', 'Someone Else');      -- 2 NULL ISBNs allowed
INSERT INTO book_copies (id, book_id, owner_id, copy_condition) VALUES
  (1, 1, 1, 'GOOD'), (2, 1, 1, 'NEW'),                   -- BR-COPY-04: 2 copies of same Book
  (3, 2, 1, 'FAIR');
INSERT INTO loans (id, copy_id, book_id, lender_id, borrower_id, loan_date, due_date)
  VALUES (1, 1, 1, 1, 2, '2026-11-01', '2026-11-20');                 -- to registered user
INSERT INTO loans (id, copy_id, book_id, lender_id, external_borrower_name, external_borrower_description, loan_date, due_date)
  VALUES (2, 2, 1, 1, 'Ion', 'colleague from work', '2026-11-01', '2026-11-20');  -- to external person
INSERT INTO reading_entries (id, user_id, book_id, status) VALUES (1, 2, 1, 'TO_READ');
INSERT INTO reading_entries (id, user_id, book_id, status, rating, review) VALUES (2, 1, 1, 'READ', 5, 'Great');
INSERT INTO reading_entries (id, user_id, book_id) VALUES (3, 1, 2);  -- no status yet (only notes)
INSERT INTO reading_notes (reading_entry_id, content) VALUES (3, 'Chapter 2 is key');
INSERT INTO reading_status_changes (reading_entry_id, previous_status, new_status) VALUES (1, NULL, 'TO_READ');
-- Explicit ids do not move the identity sequences, so move them by hand
SELECT setval(pg_get_serial_sequence(t, 'id'), 100)
  FROM unnest(ARRAY['users','books','book_copies','loans','reading_entries']) AS t;
DO $$ BEGIN RAISE NOTICE 'PASS  valid sample data accepted'; END $$;

-- ---------- users ----------
SELECT pg_temp.expect_fail('AC-01 username unique ignoring case',
  $q$INSERT INTO users (username, email, password_hash) VALUES ('ALICE','x@example.com','h')$q$, 'ux_users_username_lower');
SELECT pg_temp.expect_fail('email unique ignoring case',
  $q$INSERT INTO users (username, email, password_hash) VALUES ('carol','ALICE@example.com','h')$q$, 'ux_users_email_lower');
SELECT pg_temp.expect_fail('BR-ACC-01 username too short',
  $q$INSERT INTO users (username, email, password_hash) VALUES ('ab','ab@example.com','h')$q$, 'ck_users_username_format');
SELECT pg_temp.expect_fail('BR-ACC-01 username bad characters',
  $q$INSERT INTO users (username, email, password_hash) VALUES ('bad name!','bn@example.com','h')$q$, 'ck_users_username_format');
SELECT pg_temp.expect_fail('library visibility enum',
  $q$UPDATE users SET library_visibility = 'FRIENDS' WHERE id = 1$q$, 'ck_users_library_visibility');

-- ---------- books / copies ----------
SELECT pg_temp.expect_fail('AC-04 duplicate ISBN',
  $q$INSERT INTO books (isbn, title, authors) VALUES ('9780132350884','Dup','X')$q$, 'uq_books_isbn');
SELECT pg_temp.expect_fail('ISBN not normalised (hyphens)',
  $q$INSERT INTO books (isbn, title, authors) VALUES ('978-01323','T','A')$q$, 'ck_books_isbn_format');
SELECT pg_temp.expect_fail('blank title',
  $q$INSERT INTO books (title, authors) VALUES ('   ','A')$q$, 'ck_books_title_not_blank');
SELECT pg_temp.expect_fail('copy condition enum',
  $q$INSERT INTO book_copies (book_id, owner_id, copy_condition) VALUES (1,1,'BROKEN')$q$, 'ck_book_copies_condition');
SELECT pg_temp.expect_fail('copy owner must exist',
  $q$INSERT INTO book_copies (book_id, owner_id, copy_condition) VALUES (1,999,'GOOD')$q$, 'fk_book_copies_owner');

-- ---------- loans ----------
SELECT pg_temp.expect_fail('AC-08 / BR-LOAN-02 second open loan on same copy',
  $q$INSERT INTO loans (copy_id, book_id, lender_id, borrower_id, loan_date, due_date)
     VALUES (1,1,1,2,'2026-11-02','2026-11-30')$q$, 'ux_loans_one_open_per_copy');
SELECT pg_temp.expect_fail('AC-12a / BR-LOAN-10 both borrower kinds',
  $q$INSERT INTO loans (copy_id, book_id, lender_id, borrower_id, external_borrower_name, external_borrower_description, loan_date, due_date)
     VALUES (3,2,1,2,'Ion','work','2026-11-02','2026-11-30')$q$, 'ck_loans_exactly_one_borrower');
SELECT pg_temp.expect_fail('BR-LOAN-10 no borrower at all',
  $q$INSERT INTO loans (copy_id, book_id, lender_id, loan_date, due_date)
     VALUES (3,2,1,'2026-11-02','2026-11-30')$q$, 'ck_loans_exactly_one_borrower');
SELECT pg_temp.expect_fail('AC-12a / BR-LOAN-11 external without description',
  $q$INSERT INTO loans (copy_id, book_id, lender_id, external_borrower_name, loan_date, due_date)
     VALUES (3,2,1,'Ion','2026-11-02','2026-11-30')$q$, 'ck_loans_exactly_one_borrower');
SELECT pg_temp.expect_fail('BR-LOAN-11 external name too short',
  $q$INSERT INTO loans (copy_id, book_id, lender_id, external_borrower_name, external_borrower_description, loan_date, due_date)
     VALUES (3,2,1,' I ','work','2026-11-02','2026-11-30')$q$, 'ck_loans_external_name_length');
SELECT pg_temp.expect_fail('BR-LOAN-04 lend to yourself',
  $q$INSERT INTO loans (copy_id, book_id, lender_id, borrower_id, loan_date, due_date)
     VALUES (3,2,1,1,'2026-11-02','2026-11-30')$q$, 'ck_loans_not_self');
SELECT pg_temp.expect_fail('AC-09 / BR-LOAN-05 due date before loan date',
  $q$INSERT INTO loans (copy_id, book_id, lender_id, borrower_id, loan_date, due_date)
     VALUES (3,2,1,2,'2026-11-10','2026-11-01')$q$, 'ck_loans_due_after_loan');
SELECT pg_temp.expect_fail('BR-LOAN-06 return before loan date',
  $q$UPDATE loans SET return_date = '2026-10-01' WHERE id = 1$q$, 'ck_loans_return_after_loan');

-- AC-11: returning frees the copy for a new loan
UPDATE loans SET return_date = '2026-11-25' WHERE id = 1;
INSERT INTO loans (copy_id, book_id, lender_id, borrower_id, loan_date, due_date)
  VALUES (1, 1, 1, 2, '2026-11-26', '2026-12-10');
DO $$ BEGIN RAISE NOTICE 'PASS  AC-11 after return, the same copy can be lent again'; END $$;

-- DQ-02: removing a copy with only CLOSED loans keeps the history
UPDATE loans SET return_date = '2026-11-27' WHERE copy_id = 1 AND return_date IS NULL;
DELETE FROM book_copies WHERE id = 1;
DO $$
BEGIN
  IF (SELECT count(*) FROM loans WHERE copy_id IS NULL AND book_id = 1) = 2 THEN
    RAISE NOTICE 'PASS  DQ-02 copy removed, 2 closed loans kept with book_id (copy_id set to NULL)';
  ELSE RAISE EXCEPTION 'FAIL  DQ-02 history not kept'; END IF;
END $$;
-- BR-COPY-03 / AC-06: a copy with an OPEN loan cannot be removed
SELECT pg_temp.expect_fail('AC-06 / BR-COPY-03 delete copy with open loan',
  $q$DELETE FROM book_copies WHERE id = 2$q$, 'ck_loans_open_loan_has_copy');

-- ---------- reading ----------
SELECT pg_temp.expect_fail('BR-READ-01 second entry for same user+book',
  $q$INSERT INTO reading_entries (user_id, book_id, status) VALUES (2,1,'READ')$q$, 'uq_reading_entries_user_book');
SELECT pg_temp.expect_fail('AC-16 / BR-READ-03 rating 0',
  $q$UPDATE reading_entries SET rating = 0 WHERE id = 2$q$, 'ck_reading_entries_rating');
SELECT pg_temp.expect_fail('AC-16 / BR-READ-03 rating 6',
  $q$UPDATE reading_entries SET rating = 6 WHERE id = 2$q$, 'ck_reading_entries_rating');
SELECT pg_temp.expect_fail('BR-READ-04 rating while TO_READ',
  $q$UPDATE reading_entries SET rating = 3 WHERE id = 1$q$, 'ck_reading_entries_no_rating_when_to_read');
SELECT pg_temp.expect_fail('status enum',
  $q$UPDATE reading_entries SET status = 'SKIMMED' WHERE id = 1$q$, 'ck_reading_entries_status');
SELECT pg_temp.expect_fail('blank note',
  $q$INSERT INTO reading_notes (reading_entry_id, content) VALUES (3, '  ')$q$, 'ck_reading_notes_content_not_blank');
SELECT pg_temp.expect_fail('history: status to itself',
  $q$INSERT INTO reading_status_changes (reading_entry_id, previous_status, new_status) VALUES (1,'READ','READ')$q$,
  'ck_reading_status_changes_real_change');

DO $$ BEGIN RAISE NOTICE 'ALL TESTS PASSED'; END $$;
ROLLBACK;
