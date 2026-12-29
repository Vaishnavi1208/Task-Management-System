-- Brings databases that Hibernate created from older entities up to V1, and adds the indexes.
ALTER TABLE public.users ADD COLUMN IF NOT EXISTS active boolean NOT NULL DEFAULT true;
ALTER TABLE public.users ALTER COLUMN active DROP DEFAULT;
ALTER TABLE public.users ALTER COLUMN username SET NOT NULL;
ALTER TABLE public.users ALTER COLUMN password SET NOT NULL;
ALTER TABLE public.comments ALTER COLUMN content TYPE varchar(10000);
ALTER TABLE public.comments ALTER COLUMN content SET NOT NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uk_users_username ON public.users (username);
CREATE INDEX IF NOT EXISTS idx_boards_tasks_task ON public.boards_tasks (tasks_taskid);
CREATE INDEX IF NOT EXISTS idx_task_assignees_user ON public.task_assignees (user_id);
CREATE INDEX IF NOT EXISTS idx_comments_task ON public.comments (task_id);
CREATE INDEX IF NOT EXISTS idx_comments_parent ON public.comments (parent_comment_id);
