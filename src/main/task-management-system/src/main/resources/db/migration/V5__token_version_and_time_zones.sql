-- Goes up when the password changes, which ends the sessions from before.
ALTER TABLE public.users ADD COLUMN tokenversion integer NOT NULL DEFAULT 0;

-- Times had no zone. They were written in the zone of the server, which is also the zone of this
-- connection, and therefore the one that PostgreSQL assumes here.
ALTER TABLE public.tasks ALTER COLUMN createdat TYPE timestamp(6) with time zone;
ALTER TABLE public.tasks ALTER COLUMN updatedat TYPE timestamp(6) with time zone;
ALTER TABLE public.comments ALTER COLUMN createdat TYPE timestamp(6) with time zone;

-- A due date is a day, wherever the reader is.
ALTER TABLE public.tasks ALTER COLUMN duedate TYPE date;
